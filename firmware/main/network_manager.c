/**
 * @file network_manager.c
 * @brief Implementacja modułu zarządzania siecią
 *
 * @author Maciej
 * @date 2026-01-14
 */

#include "network_manager.h"
#include "esp_log.h"
#include "esp_wifi.h"
#include "esp_event.h"
#include "esp_netif.h"
#include "esp_mac.h"
#include "nvs_flash.h"
#include "nvs.h"
#include "mqtt_client.h"
#include "wifi_provisioning/manager.h"
#include "wifi_provisioning/scheme_ble.h"
#include "cJSON.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "freertos/event_groups.h"
#include "esp_task_wdt.h"
#include <string.h>
#include <time.h>

static const char *TAG = "NETWORK_MGR";

/*===========================================================================*/
/*                         ZMIENNE PRYWATNE                                  */
/*===========================================================================*/

/* Uchwyty */
static esp_mqtt_client_handle_t s_mqtt_client = NULL;
static esp_netif_t *s_sta_netif = NULL;

/* Event Group dla synchronizacji */
static EventGroupHandle_t s_network_event_group = NULL;
#define WIFI_CONNECTED_BIT    BIT0
#define MQTT_CONNECTED_BIT    BIT1
#define PROV_DONE_BIT         BIT2
#define CMD_RECEIVED_BIT      BIT3

/* Konfiguracja i stan */
static network_config_t s_network_config;
static network_state_t s_network_state = NETWORK_STATE_DISCONNECTED;
static network_cmd_t s_last_cmd;
static bool s_network_initialized = false;
static bool s_intentional_disconnect = false;  /* Flaga zapobiegająca auto-reconnect */

/* NVS */
#define NVS_NAMESPACE "network"
#define NVS_KEY_PROVISIONED "provisioned"
#define NVS_KEY_SSID "wifi_ssid"
#define NVS_KEY_PASSWORD "wifi_pass"
#define NVS_KEY_DEVICE_ID "device_id"
#define NVS_KEY_USER_HASH "user_hash"

/*===========================================================================*/
/*                         FUNKCJE PRYWATNE - NVS                            */
/*===========================================================================*/

/**
 * @brief Inicjalizacja NVS
 */
static esp_err_t priv_init_nvs(void)
{
    esp_err_t ret = nvs_flash_init();

    if (ret == ESP_ERR_NVS_NO_FREE_PAGES || ret == ESP_ERR_NVS_NEW_VERSION_FOUND) {
        ESP_LOGW(TAG, "NVS wymaga wyczyszczenia, wykonuję erase...");
        ESP_ERROR_CHECK(nvs_flash_erase());
        ret = nvs_flash_init();
    }

    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd inicjalizacji NVS: %s", esp_err_to_name(ret));
        return ret;
    }

    ESP_LOGI(TAG, "NVS zainicjalizowany");
    return ESP_OK;
}

/**
 * @brief Wczytanie konfiguracji z NVS
 */
static esp_err_t priv_load_config_from_nvs(void)
{
    nvs_handle_t nvs_handle;
    esp_err_t ret;

    ret = nvs_open(NVS_NAMESPACE, NVS_READONLY, &nvs_handle);
    if (ret != ESP_OK) {
        ESP_LOGW(TAG, "Nie można otworzyć NVS, używam domyślnej konfiguracji");
        memset(&s_network_config, 0, sizeof(s_network_config));
        s_network_config.provisioned = false;

        /* Generowanie device_id na podstawie pełnego MAC (12 znaków hex) */
        uint8_t mac[6];
        esp_efuse_mac_get_default(mac);
        snprintf(s_network_config.device_id, sizeof(s_network_config.device_id),
                 "%02X%02X%02X%02X%02X%02X", mac[0], mac[1], mac[2], mac[3], mac[4], mac[5]);

        return ESP_OK;
    }

    /* Wczytanie provisioned */
    uint8_t provisioned = 0;
    ret = nvs_get_u8(nvs_handle, NVS_KEY_PROVISIONED, &provisioned);
    s_network_config.provisioned = (ret == ESP_OK && provisioned == 1);

    /* Wczytanie SSID */
    size_t len = sizeof(s_network_config.wifi_ssid);
    nvs_get_str(nvs_handle, NVS_KEY_SSID, s_network_config.wifi_ssid, &len);

    /* Wczytanie hasła */
    len = sizeof(s_network_config.wifi_password);
    nvs_get_str(nvs_handle, NVS_KEY_PASSWORD, s_network_config.wifi_password, &len);

    /* Wczytanie device_id */
    len = sizeof(s_network_config.device_id);
    ret = nvs_get_str(nvs_handle, NVS_KEY_DEVICE_ID, s_network_config.device_id, &len);
    if (ret != ESP_OK || strncmp(s_network_config.device_id, "MAILBOX_", 8) == 0) {
        /* Generowanie device_id jeśli nie istnieje LUB ma stary format "MAILBOX_XXX" (pełny MAC) */
        uint8_t mac[6];
        esp_efuse_mac_get_default(mac);
        snprintf(s_network_config.device_id, sizeof(s_network_config.device_id),
                 "%02X%02X%02X%02X%02X%02X", mac[0], mac[1], mac[2], mac[3], mac[4], mac[5]);

        /* Zapisz nowy format do NVS */
        ESP_LOGI(TAG, "Migracja device_id ze starego formatu do nowego: %s", s_network_config.device_id);
        nvs_handle_t nvs_handle_write;
        if (nvs_open(NVS_NAMESPACE, NVS_READWRITE, &nvs_handle_write) == ESP_OK) {
            nvs_set_str(nvs_handle_write, NVS_KEY_DEVICE_ID, s_network_config.device_id);
            nvs_commit(nvs_handle_write);
            nvs_close(nvs_handle_write);
        }
    }

    /* Wczytanie user_hash */
    len = sizeof(s_network_config.user_hash);
    nvs_get_str(nvs_handle, NVS_KEY_USER_HASH, s_network_config.user_hash, &len);

    /* Domyślny broker MQTT */
    strncpy(s_network_config.mqtt_broker_uri, NETWORK_MQTT_BROKER_URI,
            sizeof(s_network_config.mqtt_broker_uri));
    s_network_config.mqtt_port = NETWORK_MQTT_BROKER_PORT;

    nvs_close(nvs_handle);

    ESP_LOGI(TAG, "Konfiguracja wczytana z NVS:");
    ESP_LOGI(TAG, "  - Provisioned: %s", s_network_config.provisioned ? "TAK" : "NIE");
    ESP_LOGI(TAG, "  - Device ID: %s", s_network_config.device_id);
    if (s_network_config.provisioned) {
        ESP_LOGI(TAG, "  - WiFi SSID: %s", s_network_config.wifi_ssid);
    }

    return ESP_OK;
}

/**
 * @brief Zapis konfiguracji do NVS
 */
static esp_err_t priv_save_config_to_nvs(const network_config_t *config)
{
    nvs_handle_t nvs_handle;
    esp_err_t ret;

    ret = nvs_open(NVS_NAMESPACE, NVS_READWRITE, &nvs_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można otworzyć NVS do zapisu: %s", esp_err_to_name(ret));
        return ret;
    }

    /* Zapis provisioned */
    nvs_set_u8(nvs_handle, NVS_KEY_PROVISIONED, config->provisioned ? 1 : 0);

    /* Zapis SSID i hasła */
    if (config->provisioned) {
        nvs_set_str(nvs_handle, NVS_KEY_SSID, config->wifi_ssid);
        nvs_set_str(nvs_handle, NVS_KEY_PASSWORD, config->wifi_password);
    }

    /* Zapis device_id */
    nvs_set_str(nvs_handle, NVS_KEY_DEVICE_ID, config->device_id);

    /* Zapis user_hash */
    if (strlen(config->user_hash) > 0) {
        nvs_set_str(nvs_handle, NVS_KEY_USER_HASH, config->user_hash);
    }

    /* Commit */
    ret = nvs_commit(nvs_handle);
    nvs_close(nvs_handle);

    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd zapisu do NVS: %s", esp_err_to_name(ret));
        return ret;
    }

    ESP_LOGI(TAG, "Konfiguracja zapisana do NVS");
    return ESP_OK;
}

/*===========================================================================*/
/*                    FUNKCJE PRYWATNE - EVENT HANDLERS                      */
/*===========================================================================*/

/**
 * @brief Handler zdarzeń WiFi
 */
static void priv_wifi_event_handler(void *arg, esp_event_base_t event_base,
                                   int32_t event_id, void *event_data)
{
    if (event_base == WIFI_EVENT) {
        switch (event_id) {
            case WIFI_EVENT_STA_START:
                ESP_LOGI(TAG, "WiFi STA uruchomione");
                break;

            case WIFI_EVENT_STA_CONNECTED:
                ESP_LOGI(TAG, "WiFi połączone");
                break;

            case WIFI_EVENT_STA_DISCONNECTED:
                ESP_LOGW(TAG, "WiFi rozłączone");
                xEventGroupClearBits(s_network_event_group, WIFI_CONNECTED_BIT);
                xEventGroupClearBits(s_network_event_group, MQTT_CONNECTED_BIT);
                s_network_state = NETWORK_STATE_DISCONNECTED;

                /* Próba ponownego połączenia tylko jeśli to nie zamierzone rozłączenie */
                if (!s_intentional_disconnect && s_network_state != NETWORK_STATE_PROVISIONING) {
                    ESP_LOGI(TAG, "Próba ponownego połączenia WiFi...");
                    esp_wifi_connect();
                } else if (s_intentional_disconnect) {
                    ESP_LOGI(TAG, "Zamierzone rozłączenie WiFi - pomijam reconnect");
                }
                break;

            default:
                break;
        }
    } else if (event_base == IP_EVENT && event_id == IP_EVENT_STA_GOT_IP) {
        ip_event_got_ip_t *event = (ip_event_got_ip_t *)event_data;
        ESP_LOGI(TAG, "Uzyskano IP: " IPSTR, IP2STR(&event->ip_info.ip));
        xEventGroupSetBits(s_network_event_group, WIFI_CONNECTED_BIT);
        s_network_state = NETWORK_STATE_WIFI_CONNECTED;
    }
}

/**
 * @brief Handler zdarzeń WiFi Provisioning
 */
static void priv_prov_event_handler(void *arg, esp_event_base_t event_base,
                                   int32_t event_id, void *event_data)
{
    if (event_base == WIFI_PROV_EVENT) {
        switch (event_id) {
            case WIFI_PROV_START:
                ESP_LOGI(TAG, "Provisioning rozpoczęty");
                s_network_state = NETWORK_STATE_PROVISIONING;
                break;

            case WIFI_PROV_CRED_RECV: {
                wifi_sta_config_t *cfg = (wifi_sta_config_t *)event_data;
                ESP_LOGI(TAG, "Otrzymano credentials: SSID=%s", cfg->ssid);

                /* Zapisz credentials do konfiguracji */
                strncpy(s_network_config.wifi_ssid, (char *)cfg->ssid,
                        sizeof(s_network_config.wifi_ssid));
                strncpy(s_network_config.wifi_password, (char *)cfg->password,
                        sizeof(s_network_config.wifi_password));
                s_network_config.provisioned = true;
                break;
            }

            case WIFI_PROV_CRED_SUCCESS:
                ESP_LOGI(TAG, "Provisioning: połączenie WiFi udane");
                /* Zapisz do NVS */
                priv_save_config_to_nvs(&s_network_config);
                break;

            case WIFI_PROV_CRED_FAIL:
                ESP_LOGE(TAG, "Provisioning: błąd połączenia WiFi");
                break;

            case WIFI_PROV_END:
                ESP_LOGI(TAG, "Provisioning zakończony");
                wifi_prov_mgr_deinit();
                xEventGroupSetBits(s_network_event_group, PROV_DONE_BIT);
                break;

            default:
                break;
        }
    }
}

/**
 * @brief Handler zdarzeń MQTT
 */
static void priv_mqtt_event_handler(void *handler_args, esp_event_base_t base,
                                   int32_t event_id, void *event_data)
{
    esp_mqtt_event_handle_t event = (esp_mqtt_event_handle_t)event_data;

    switch ((esp_mqtt_event_id_t)event_id) {
        case MQTT_EVENT_CONNECTED:
            ESP_LOGI(TAG, "MQTT połączony");
            xEventGroupSetBits(s_network_event_group, MQTT_CONNECTED_BIT);
            s_network_state = NETWORK_STATE_MQTT_CONNECTED;

            /* Subskrypcja topików komend */
            char topic[256];
            snprintf(topic, sizeof(topic), NETWORK_MQTT_TOPIC_CMD_LED,
                     s_network_config.device_id);
            esp_mqtt_client_subscribe(s_mqtt_client, topic, NETWORK_MQTT_QOS);
            ESP_LOGI(TAG, "Subskrybowano: %s", topic);

            snprintf(topic, sizeof(topic), NETWORK_MQTT_TOPIC_CMD_INTERVAL,
                     s_network_config.device_id);
            esp_mqtt_client_subscribe(s_mqtt_client, topic, NETWORK_MQTT_QOS);
            ESP_LOGI(TAG, "Subskrybowano: %s", topic);

            break;

        case MQTT_EVENT_DISCONNECTED:
            ESP_LOGW(TAG, "MQTT rozłączony");
            xEventGroupClearBits(s_network_event_group, MQTT_CONNECTED_BIT);
            if (s_network_state == NETWORK_STATE_MQTT_CONNECTED) {
                s_network_state = NETWORK_STATE_WIFI_CONNECTED;
            }
            break;

        case MQTT_EVENT_DATA:
            ESP_LOGI(TAG, "MQTT: Odebrano wiadomość");
            ESP_LOGI(TAG, "  Topic: %.*s", event->topic_len, event->topic);
            ESP_LOGI(TAG, "  Data: %.*s", event->data_len, event->data);

            /* Ignoruj puste wiadomości (retained message clearing) */
            if (event->data_len == 0) {
                ESP_LOGI(TAG, "Ignoruję pustą wiadomość (retained clearing)");
                break;
            }

            /* Parsowanie komendy */
            memset(&s_last_cmd, 0, sizeof(s_last_cmd));
            s_last_cmd.type = NETWORK_CMD_NONE;

            /* Zapisz payload */
            int payload_len = (event->data_len < sizeof(s_last_cmd.payload) - 1) ?
                              event->data_len : sizeof(s_last_cmd.payload) - 1;
            memcpy(s_last_cmd.payload, event->data, payload_len);
            s_last_cmd.payload[payload_len] = '\0';

            /* Sprawdź topik i parsuj komendę */
            char topic_led[256];
            char topic_interval[256];
            snprintf(topic_led, sizeof(topic_led), NETWORK_MQTT_TOPIC_CMD_LED,
                     s_network_config.device_id);
            snprintf(topic_interval, sizeof(topic_interval), NETWORK_MQTT_TOPIC_CMD_INTERVAL,
                     s_network_config.device_id);

            if (strncmp(event->topic, topic_led, event->topic_len) == 0) {
                /* Komenda LED */
                if (strncmp(event->data, "on", event->data_len) == 0 ||
                    strncmp(event->data, "true", event->data_len) == 0) {
                    s_last_cmd.type = NETWORK_CMD_LED_ON;
                } else if (strncmp(event->data, "off", event->data_len) == 0 ||
                           strncmp(event->data, "false", event->data_len) == 0) {
                    s_last_cmd.type = NETWORK_CMD_LED_OFF;
                } else if (strncmp(event->data, "blink", event->data_len) == 0) {
                    s_last_cmd.type = NETWORK_CMD_LED_BLINK;
                }
            } else if (strncmp(event->topic, topic_interval, event->topic_len) == 0) {
                /* Komenda interwału */
                s_last_cmd.type = NETWORK_CMD_SET_INTERVAL;
                s_last_cmd.param = atoi(event->data);
            }

            if (s_last_cmd.type != NETWORK_CMD_NONE) {
                xEventGroupSetBits(s_network_event_group, CMD_RECEIVED_BIT);
            }
            break;

        case MQTT_EVENT_ERROR:
            ESP_LOGE(TAG, "MQTT błąd: type=%d", event->error_handle->error_type);
            break;

        default:
            break;
    }
}

/*===========================================================================*/
/*                    FUNKCJE PRYWATNE - WiFi / MQTT                         */
/*===========================================================================*/

/**
 * @brief Inicjalizacja WiFi (STA mode)
 */
static esp_err_t priv_init_wifi(void)
{
    /* Inicjalizacja netif */
    ESP_ERROR_CHECK(esp_netif_init());
    ESP_ERROR_CHECK(esp_event_loop_create_default());

    s_sta_netif = esp_netif_create_default_wifi_sta();
    if (s_sta_netif == NULL) {
        ESP_LOGE(TAG, "Nie można utworzyć netif STA");
        return ESP_FAIL;
    }

    /* Konfiguracja WiFi */
    wifi_init_config_t cfg = WIFI_INIT_CONFIG_DEFAULT();
    ESP_ERROR_CHECK(esp_wifi_init(&cfg));

    /* Rejestracja handlerów */
    ESP_ERROR_CHECK(esp_event_handler_register(WIFI_EVENT, ESP_EVENT_ANY_ID,
                                               &priv_wifi_event_handler, NULL));
    ESP_ERROR_CHECK(esp_event_handler_register(IP_EVENT, IP_EVENT_STA_GOT_IP,
                                               &priv_wifi_event_handler, NULL));

    ESP_ERROR_CHECK(esp_wifi_set_mode(WIFI_MODE_STA));
    ESP_ERROR_CHECK(esp_wifi_start());

    ESP_LOGI(TAG, "WiFi zainicjalizowany (STA mode)");
    return ESP_OK;
}

/**
 * @brief Połączenie z WiFi (używając zapisanych credentials)
 */
static esp_err_t priv_connect_wifi(void)
{
    if (!s_network_config.provisioned) {
        ESP_LOGE(TAG, "WiFi nie skonfigurowane, wymagany provisioning");
        return ESP_ERR_INVALID_STATE;
    }

    wifi_config_t wifi_config = {0};
    strncpy((char *)wifi_config.sta.ssid, s_network_config.wifi_ssid,
            sizeof(wifi_config.sta.ssid));
    strncpy((char *)wifi_config.sta.password, s_network_config.wifi_password,
            sizeof(wifi_config.sta.password));

    ESP_ERROR_CHECK(esp_wifi_set_config(WIFI_IF_STA, &wifi_config));
    ESP_ERROR_CHECK(esp_wifi_connect());

    ESP_LOGI(TAG, "Łączenie z WiFi: %s", s_network_config.wifi_ssid);

    /* Oczekiwanie na połączenie */
    EventBits_t bits = xEventGroupWaitBits(s_network_event_group,
                                           WIFI_CONNECTED_BIT,
                                           pdFALSE, pdTRUE,
                                           pdMS_TO_TICKS(NETWORK_WIFI_CONNECT_TIMEOUT_MS));

    if (bits & WIFI_CONNECTED_BIT) {
        ESP_LOGI(TAG, "WiFi połączone pomyślnie");
        return ESP_OK;
    } else {
        ESP_LOGE(TAG, "Timeout połączenia WiFi");
        return ESP_ERR_TIMEOUT;
    }
}

/**
 * @brief Inicjalizacja i połączenie MQTT
 */
static esp_err_t priv_connect_mqtt(void)
{
    if (s_mqtt_client != NULL) {
        ESP_LOGW(TAG, "MQTT już zainicjalizowany");
        return ESP_OK;
    }

    esp_mqtt_client_config_t mqtt_cfg = {
        .broker.address.uri = s_network_config.mqtt_broker_uri,
        .session.keepalive = NETWORK_MQTT_KEEPALIVE_SEC,
        .network.timeout_ms = NETWORK_MQTT_CONNECT_TIMEOUT_MS,
    };

    /* Ustawienie client_id na device_id */
    mqtt_cfg.credentials.client_id = s_network_config.device_id;

    s_mqtt_client = esp_mqtt_client_init(&mqtt_cfg);
    if (s_mqtt_client == NULL) {
        ESP_LOGE(TAG, "Nie można zainicjalizować klienta MQTT");
        return ESP_FAIL;
    }

    ESP_ERROR_CHECK(esp_mqtt_client_register_event(s_mqtt_client, ESP_EVENT_ANY_ID,
                                                   priv_mqtt_event_handler, NULL));

    ESP_ERROR_CHECK(esp_mqtt_client_start(s_mqtt_client));

    ESP_LOGI(TAG, "Łączenie z MQTT: %s", s_network_config.mqtt_broker_uri);

    /* Oczekiwanie na połączenie z resetowaniem watchdog */
    const int check_interval_ms = 500;
    int elapsed_ms = 0;

    while (elapsed_ms < NETWORK_MQTT_CONNECT_TIMEOUT_MS) {
        esp_task_wdt_reset();

        int wait_ms = (NETWORK_MQTT_CONNECT_TIMEOUT_MS - elapsed_ms) < check_interval_ms ?
                      (NETWORK_MQTT_CONNECT_TIMEOUT_MS - elapsed_ms) : check_interval_ms;

        EventBits_t bits = xEventGroupWaitBits(s_network_event_group,
                                               MQTT_CONNECTED_BIT,
                                               pdFALSE, pdTRUE,
                                               pdMS_TO_TICKS(wait_ms));

        if (bits & MQTT_CONNECTED_BIT) {
            ESP_LOGI(TAG, "MQTT połączone pomyślnie");
            return ESP_OK;
        }

        elapsed_ms += wait_ms;
    }

    ESP_LOGE(TAG, "Timeout połączenia MQTT");
    return ESP_ERR_TIMEOUT;
}

/*===========================================================================*/
/*                      IMPLEMENTACJA FUNKCJI PUBLICZNYCH                    */
/*===========================================================================*/

esp_err_t network_init(void)
{
    if (s_network_initialized) {
        ESP_LOGW(TAG, "Moduł sieciowy już zainicjalizowany");
        return ESP_ERR_INVALID_STATE;
    }

    ESP_LOGI(TAG, "=== Inicjalizacja modułu sieciowego ===");

    /* Inicjalizacja NVS */
    esp_err_t ret = priv_init_nvs();
    if (ret != ESP_OK) {
        return ret;
    }

    /* Wczytanie konfiguracji */
    priv_load_config_from_nvs();

    /* Utworzenie event group */
    s_network_event_group = xEventGroupCreate();
    if (s_network_event_group == NULL) {
        ESP_LOGE(TAG, "Nie można utworzyć event group");
        return ESP_FAIL;
    }

    /* Inicjalizacja WiFi */
    ret = priv_init_wifi();
    if (ret != ESP_OK) {
        return ret;
    }

    s_network_initialized = true;
    s_network_state = NETWORK_STATE_DISCONNECTED;

    ESP_LOGI(TAG, "=== Moduł sieciowy zainicjalizowany ===");
    return ESP_OK;
}

esp_err_t network_deinit(void)
{
    if (!s_network_initialized) {
        return ESP_OK;
    }

    network_disconnect();

    if (s_mqtt_client != NULL) {
        esp_mqtt_client_destroy(s_mqtt_client);
        s_mqtt_client = NULL;
    }

    esp_wifi_stop();
    esp_wifi_deinit();

    if (s_network_event_group != NULL) {
        vEventGroupDelete(s_network_event_group);
        s_network_event_group = NULL;
    }

    s_network_initialized = false;
    ESP_LOGI(TAG, "Moduł sieciowy zdeinicjalizowany");
    return ESP_OK;
}

esp_err_t network_connect(void)
{
    if (!s_network_initialized) {
        ESP_LOGE(TAG, "Moduł sieciowy nie zainicjalizowany");
        return ESP_ERR_INVALID_STATE;
    }

    /* Resetowanie flagi zamierzonego rozłączenia */
    s_intentional_disconnect = false;

    /* Sprawdzenie czy provisioning jest potrzebny */
    if (!s_network_config.provisioned) {
        ESP_LOGI(TAG, "WiFi nie skonfigurowane, uruchamiam provisioning...");
        return network_start_provisioning();
    }

    /* Połączenie WiFi */
    esp_err_t ret = priv_connect_wifi();
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd połączenia WiFi");
        return ret;
    }

    /* Połączenie MQTT */
    ret = priv_connect_mqtt();
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd połączenia MQTT");
        return ret;
    }

    ESP_LOGI(TAG, "Sieć w pełni połączona (WiFi + MQTT)");
    return ESP_OK;
}

esp_err_t network_disconnect(void)
{
    ESP_LOGI(TAG, "Rozłączanie sieci...");

    /* Ustawienie flagi zamierzonego rozłączenia */
    s_intentional_disconnect = true;

    /* Rozłączenie MQTT */
    if (s_mqtt_client != NULL) {
        esp_mqtt_client_stop(s_mqtt_client);
    }

    xEventGroupClearBits(s_network_event_group, MQTT_CONNECTED_BIT);

    /* Rozłączenie WiFi */
    esp_wifi_disconnect();
    xEventGroupClearBits(s_network_event_group, WIFI_CONNECTED_BIT);

    s_network_state = NETWORK_STATE_DISCONNECTED;

    /* Opóźnienie aby WiFi event handler mógł się zakończyć */
    vTaskDelay(pdMS_TO_TICKS(100));

    ESP_LOGI(TAG, "Sieć rozłączona");
    return ESP_OK;
}

esp_err_t network_send_data(const mailbox_data_t *data,
                           const char *user_hash,
                           const char *device_id)
{
    if (s_network_state != NETWORK_STATE_MQTT_CONNECTED) {
        ESP_LOGE(TAG, "MQTT nie połączony");
        return ESP_ERR_INVALID_STATE;
    }

    const char *dev_id = device_id ? device_id : s_network_config.device_id;
    char topic[256];
    char payload[64];
    int msg_id;
    int success_count = 0;

    /* Publikacja temperatury */
    snprintf(topic, sizeof(topic), NETWORK_MQTT_TOPIC_STATUS_TEMP, dev_id);
    snprintf(payload, sizeof(payload), "%.2f", data->temperature_celsius);
    msg_id = esp_mqtt_client_publish(s_mqtt_client, topic, payload, 0, NETWORK_MQTT_QOS, 1);
    if (msg_id >= 0) success_count++;
    ESP_LOGI(TAG, "Temperature: %s -> %s", payload, topic);

    /* Publikacja wilgotności */
    snprintf(topic, sizeof(topic), NETWORK_MQTT_TOPIC_STATUS_HUM, dev_id);
    snprintf(payload, sizeof(payload), "%.2f", data->humidity_percent);
    msg_id = esp_mqtt_client_publish(s_mqtt_client, topic, payload, 0, NETWORK_MQTT_QOS, 1);
    if (msg_id >= 0) success_count++;
    ESP_LOGI(TAG, "Humidity: %s -> %s", payload, topic);

    /* Publikacja low_battery_flag (true jeśli napięcie < 3.3V) */
    snprintf(topic, sizeof(topic), NETWORK_MQTT_TOPIC_STATUS_BATT, dev_id);
    snprintf(payload, sizeof(payload), "%s", data->battery_voltage < 3.3f ? "true" : "false");
    msg_id = esp_mqtt_client_publish(s_mqtt_client, topic, payload, 0, NETWORK_MQTT_QOS, 1);
    if (msg_id >= 0) success_count++;
    ESP_LOGI(TAG, "Low battery: %s -> %s", payload, topic);

    /* Publikacja is_box_in */
    snprintf(topic, sizeof(topic), NETWORK_MQTT_TOPIC_STATUS_BOX, dev_id);
    snprintf(payload, sizeof(payload), "%s", data->is_box_in ? "true" : "false");
    msg_id = esp_mqtt_client_publish(s_mqtt_client, topic, payload, 0, NETWORK_MQTT_QOS, 1);
    if (msg_id >= 0) success_count++;
    ESP_LOGI(TAG, "Is box in: %s -> %s", payload, topic);

    /* UWAGA: last_seen NIE jest wysyłany przez ESP32.
     * Backend automatycznie aktualizuje last_seen na podstawie czasu
     * otrzymania DOWOLNEJ wiadomości od urządzenia (używa czasu serwera).
     */

    ESP_LOGI(TAG, "Wysłano %d/4 wiadomości MQTT pomyślnie", success_count);

    return (success_count >= 3) ? ESP_OK : ESP_FAIL;  // Sukces jeśli co najmniej 3/4 się udało
}

esp_err_t network_clear_retained_command(network_cmd_type_t cmd_type)
{
    if (s_network_state != NETWORK_STATE_MQTT_CONNECTED) {
        ESP_LOGW(TAG, "MQTT nie połączony - nie można wyczyścić retained");
        return ESP_ERR_INVALID_STATE;
    }

    char topic[256];
    const char *dev_id = s_network_config.device_id;

    /* Określ topik na podstawie typu komendy */
    switch (cmd_type) {
        case NETWORK_CMD_LED_ON:
        case NETWORK_CMD_LED_OFF:
        case NETWORK_CMD_LED_BLINK:
            snprintf(topic, sizeof(topic), NETWORK_MQTT_TOPIC_CMD_LED, dev_id);
            break;

        case NETWORK_CMD_SET_INTERVAL:
            snprintf(topic, sizeof(topic), NETWORK_MQTT_TOPIC_CMD_INTERVAL, dev_id);
            break;

        default:
            ESP_LOGW(TAG, "Nieznany typ komendy: %d", cmd_type);
            return ESP_FAIL;
    }

    /* Wyślij pustą wiadomość z retained=true aby wyczyścić */
    int msg_id = esp_mqtt_client_publish(s_mqtt_client, topic, "",
                                        0, NETWORK_MQTT_QOS, 1);  // retained=1

    if (msg_id >= 0) {
        ESP_LOGI(TAG, "Wyczyszczono retained message: %s", topic);
        return ESP_OK;
    } else {
        ESP_LOGE(TAG, "Błąd czyszczenia retained message");
        return ESP_FAIL;
    }
}

esp_err_t network_wait_for_commands(int timeout_ms, network_cmd_t *cmd)
{
    if (s_network_state != NETWORK_STATE_MQTT_CONNECTED) {
        return ESP_ERR_INVALID_STATE;
    }

    /* Sprawdź czy komenda już czeka (przyszła przed wywołaniem tej funkcji) */
    EventBits_t current_bits = xEventGroupGetBits(s_network_event_group);
    if (current_bits & CMD_RECEIVED_BIT) {
        xEventGroupClearBits(s_network_event_group, CMD_RECEIVED_BIT);
        memcpy(cmd, &s_last_cmd, sizeof(network_cmd_t));
        ESP_LOGI(TAG, "Odebrano komendę (już oczekiwała): type=%d, param=%ld",
                 cmd->type, cmd->param);
        return ESP_OK;
    }

    /* Pętla z krótkimi timeoutami i resetowaniem watchdog */
    const int check_interval_ms = 500;  // Sprawdzaj co 500ms
    int elapsed_ms = 0;

    while (elapsed_ms < timeout_ms) {
        /* Reset watchdog co iterację */
        esp_task_wdt_reset();

        int wait_ms = (timeout_ms - elapsed_ms) < check_interval_ms ?
                      (timeout_ms - elapsed_ms) : check_interval_ms;

        EventBits_t bits = xEventGroupWaitBits(s_network_event_group,
                                               CMD_RECEIVED_BIT,
                                               pdTRUE, pdFALSE,
                                               pdMS_TO_TICKS(wait_ms));

        if (bits & CMD_RECEIVED_BIT) {
            memcpy(cmd, &s_last_cmd, sizeof(network_cmd_t));
            ESP_LOGI(TAG, "Odebrano komendę: type=%d, param=%ld",
                     cmd->type, cmd->param);
            return ESP_OK;
        }

        elapsed_ms += wait_ms;
    }

    return ESP_ERR_TIMEOUT;
}

network_state_t network_get_state(void)
{
    return s_network_state;
}

bool network_is_provisioned(void)
{
    return s_network_config.provisioned;
}

esp_err_t network_start_provisioning(void)
{
    ESP_LOGI(TAG, "=== Uruchamianie WiFi Provisioning ===");

    /* Rejestracja handlera provisioningu */
    ESP_ERROR_CHECK(esp_event_handler_register(WIFI_PROV_EVENT, ESP_EVENT_ANY_ID,
                                               &priv_prov_event_handler, NULL));

    /* Konfiguracja provisioningu */
    wifi_prov_mgr_config_t prov_config = {
        .scheme = wifi_prov_scheme_ble,
        .scheme_event_handler = WIFI_PROV_EVENT_HANDLER_NONE
    };

    ESP_ERROR_CHECK(wifi_prov_mgr_init(prov_config));

    /* Nazwa usługi BLE */
    char service_name[128];
    snprintf(service_name, sizeof(service_name), "%s%s",
             NETWORK_PROV_SERVICE_PREFIX, s_network_config.device_id + 8);  // Ostatnie 6 znaków

    ESP_LOGI(TAG, "Nazwa usługi BLE: %s", service_name);
    ESP_LOGI(TAG, "PoP (hasło): %s", NETWORK_PROV_POP);

    /* Start provisioningu */
    ESP_ERROR_CHECK(wifi_prov_mgr_start_provisioning(NETWORK_PROV_SECURITY,
                                                     NETWORK_PROV_POP,
                                                     service_name, NULL));

    /* Oczekiwanie na zakończenie (5 minut timeout) z resetowaniem watchdoga */
    ESP_LOGI(TAG, "Oczekiwanie na provisioning (timeout: 5 min)...");
    const TickType_t prov_timeout = pdMS_TO_TICKS(5 * 60 * 1000);  // 5 minut
    const TickType_t check_interval = pdMS_TO_TICKS(5000);         // Co 5 sekund
    TickType_t elapsed = 0;
    EventBits_t bits = 0;

    /* Oczekiwanie z resetowaniem watchdoga co 5s */
    while (elapsed < prov_timeout) {
        esp_task_wdt_reset();  // Reset watchdoga PRZED oczekiwaniem

        bits = xEventGroupWaitBits(s_network_event_group, PROV_DONE_BIT,
                                   pdTRUE, pdFALSE, check_interval);

        if (bits & PROV_DONE_BIT) {
            break;  // Provisioning zakończony
        }

        elapsed += check_interval;
        ESP_LOGD(TAG, "Provisioning w toku... (%lu/%lu s)",
                 (unsigned long)(elapsed / 1000),
                 (unsigned long)(prov_timeout / 1000));
    }

    if (!(bits & PROV_DONE_BIT)) {
        ESP_LOGW(TAG, "Provisioning timeout - brak konfiguracji w ciągu 5 minut");
        wifi_prov_mgr_stop_provisioning();
        wifi_prov_mgr_deinit();
        return ESP_ERR_TIMEOUT;
    }

    ESP_LOGI(TAG, "Provisioning zakończony");

    /* Połączenie z MQTT */
    return priv_connect_mqtt();
}


esp_err_t network_get_config(network_config_t *config)
{
    if (config == NULL) {
        return ESP_ERR_INVALID_ARG;
    }

    memcpy(config, &s_network_config, sizeof(network_config_t));
    return ESP_OK;
}

esp_err_t network_save_config(const network_config_t *config)
{
    if (config == NULL) {
        return ESP_ERR_INVALID_ARG;
    }

    memcpy(&s_network_config, config, sizeof(network_config_t));
    return priv_save_config_to_nvs(config);
}

esp_err_t network_get_rssi(int8_t *rssi)
{
    if (s_network_state == NETWORK_STATE_DISCONNECTED) {
        return ESP_ERR_INVALID_STATE;
    }

    wifi_ap_record_t ap_info;
    esp_err_t ret = esp_wifi_sta_get_ap_info(&ap_info);
    if (ret == ESP_OK) {
        *rssi = ap_info.rssi;
    }

    return ret;
}

