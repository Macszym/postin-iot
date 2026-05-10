/**
 * @file network_manager.h
 * @brief Moduł zarządzania siecią dla Inteligentnej Skrzynki na Listy
 *
 * Odpowiedzialność:
 * - Zarządzanie połączeniem WiFi (STA mode)
 * - WiFi Provisioning przez BLE (pierwszy setup)
 * - Połączenie z brokerem MQTT
 * - Wysyłka danych z czujników (JSON)
 * - Odbieranie komend (LED control, Sleep Interval)
 * - Obsługa NVS (WiFi credentials, konfiguracja)
 *
 * @author Maciej
 * @date 2026-01-14
 */

#ifndef NETWORK_MANAGER_H
#define NETWORK_MANAGER_H

#include <stdint.h>
#include <stdbool.h>
#include "esp_err.h"
#include "sensor_manager.h"

/*===========================================================================*/
/*                              KONFIGURACJA                                 */
/*===========================================================================*/

/* Konfiguracja WiFi */
#define NETWORK_WIFI_SSID_MAX_LEN       32
#define NETWORK_WIFI_PASSWORD_MAX_LEN   64
#define NETWORK_WIFI_CONNECT_TIMEOUT_MS 20000  // 20 sekund na połączenie

/* Konfiguracja WiFi Provisioning */
#define NETWORK_PROV_POP                "abcd1234"  // Proof of Possession
#define NETWORK_PROV_SERVICE_PREFIX     "MAILBOX_"
#define NETWORK_PROV_SECURITY           WIFI_PROV_SECURITY_1

/* Konfiguracja MQTT */
#define NETWORK_MQTT_BROKER_URI         "mqtt://35.158.118.93"      // Własny broker MQTT
#define NETWORK_MQTT_BROKER_PORT        1883
#define NETWORK_MQTT_QOS                1
#define NETWORK_MQTT_KEEPALIVE_SEC      120
#define NETWORK_MQTT_CONNECT_TIMEOUT_MS 10000

/* Topiki MQTT - uproszczone (tylko device_id = pełny MAC) */
#define NETWORK_MQTT_TOPIC_STATUS_TEMP  "mailbox/%s/status/stan/temperature"
#define NETWORK_MQTT_TOPIC_STATUS_HUM   "mailbox/%s/status/stan/humidity"
#define NETWORK_MQTT_TOPIC_STATUS_BATT  "mailbox/%s/status/stan/low_battery_flag"
#define NETWORK_MQTT_TOPIC_STATUS_BOX   "mailbox/%s/status/stan/is_box_in"
#define NETWORK_MQTT_TOPIC_CMD_LED      "mailbox/%s/cmd/led"
#define NETWORK_MQTT_TOPIC_CMD_INTERVAL "mailbox/%s/cmd/interval"

/* Timeout'y */
#define NETWORK_MQTT_PUBLISH_TIMEOUT_MS 5000
#define NETWORK_CMD_WAIT_TIMEOUT_MS     3000

/*===========================================================================*/
/*                           STRUKTURY I TYPY                                */
/*===========================================================================*/

/**
 * @brief Struktura konfiguracji sieci (zapisywana w NVS)
 */
typedef struct {
    char wifi_ssid[NETWORK_WIFI_SSID_MAX_LEN];
    char wifi_password[NETWORK_WIFI_PASSWORD_MAX_LEN];
    char mqtt_broker_uri[128];
    char device_id[32];         /**< Unikalny ID urządzenia (MAC-based) */
    char user_hash[64];         /**< Hash użytkownika (opcjonalnie) */
    uint16_t mqtt_port;
    bool provisioned;           /**< Czy WiFi został skonfigurowany */
} network_config_t;

/**
 * @brief Typy komend odbieranych z MQTT
 */
typedef enum {
    NETWORK_CMD_NONE,           /**< Brak komendy */
    NETWORK_CMD_LED_ON,         /**< Włącz LED */
    NETWORK_CMD_LED_OFF,        /**< Wyłącz LED */
    NETWORK_CMD_LED_BLINK,      /**< Migaj LED */
    NETWORK_CMD_SET_INTERVAL,   /**< Ustaw interwał usypiania */
    NETWORK_CMD_REBOOT          /**< Restart urządzenia */
} network_cmd_type_t;

/**
 * @brief Struktura komendy
 */
typedef struct {
    network_cmd_type_t type;
    int32_t param;              /**< Parametr komendy (np. interwał w sekundach) */
    char payload[256];          /**< Surowy payload (dla debugowania) */
} network_cmd_t;

/**
 * @brief Stan połączenia sieciowego
 */
typedef enum {
    NETWORK_STATE_DISCONNECTED, /**< Brak połączenia */
    NETWORK_STATE_WIFI_CONNECTED, /**< WiFi połączony, MQTT rozłączony */
    NETWORK_STATE_MQTT_CONNECTED, /**< WiFi i MQTT połączone */
    NETWORK_STATE_PROVISIONING, /**< Trwa provisioning */
    NETWORK_STATE_ERROR         /**< Stan błędu */
} network_state_t;

/*===========================================================================*/
/*                           FUNKCJE PUBLICZNE API                           */
/*===========================================================================*/

/**
 * @brief Inicjalizacja modułu sieciowego
 *
 * Wykonuje:
 * - Inicjalizację NVS
 * - Inicjalizację stack'a TCP/IP
 * - Inicjalizację WiFi
 * - Wczytanie konfiguracji z NVS
 *
 * UWAGA: Nie łączy się automatycznie! Użyj network_connect()
 *
 * @return
 *     - ESP_OK: Inicjalizacja zakończona sukcesem
 *     - ESP_FAIL: Błąd inicjalizacji
 */
esp_err_t network_init(void);

/**
 * @brief Deinicjalizacja modułu sieciowego
 *
 * @return
 *     - ESP_OK: Deinicjalizacja zakończona sukcesem
 */
esp_err_t network_deinit(void);

/**
 * @brief Połączenie z WiFi i MQTT (lub uruchomienie provisioningu)
 *
 * Sekwencja:
 * 1. Sprawdzenie czy WiFi jest skonfigurowane (w NVS)
 * 2a. Jeśli TAK: Połączenie z WiFi -> Połączenie z MQTT -> Return
 * 2b. Jeśli NIE: Uruchomienie WiFi Provisioning przez BLE
 * 3. Po provisioning: Zapis do NVS -> Połączenie z MQTT
 *
 * @return
 *     - ESP_OK: Połączono z WiFi i MQTT
 *     - ESP_ERR_TIMEOUT: Przekroczono czas połączenia
 *     - ESP_FAIL: Błąd połączenia
 */
esp_err_t network_connect(void);

/**
 * @brief Rozłączenie WiFi i MQTT
 *
 * Funkcja używana przed wejściem w Deep Sleep
 *
 * @return
 *     - ESP_OK: Rozłączono pomyślnie
 */
esp_err_t network_disconnect(void);

/**
 * @brief Wysłanie danych z czujników przez MQTT
 *
 * Format JSON:
 * {
 *   "device_id": "MAILBOX_A1B2C3",
 *   "user_hash": "abc123...",
 *   "timestamp": 1234567890,
 *   "temperature": 23.5,
 *   "humidity": 65.2,
 *   "distance": 120,
 *   "battery": 3.85,
 *   "is_box_in": true
 * }
 *
 * @param[in] data Wskaźnik na strukturę danych z czujników
 * @param[in] user_hash Hash użytkownika (może być NULL)
 * @param[in] device_id ID urządzenia (może być NULL - użyje domyślnego)
 *
 * @return
 *     - ESP_OK: Dane wysłane pomyślnie
 *     - ESP_ERR_INVALID_STATE: MQTT nie połączony
 *     - ESP_FAIL: Błąd wysyłania
 */
esp_err_t network_send_data(const mailbox_data_t *data,
                            const char *user_hash,
                            const char *device_id);

/**
 * @brief Oczekiwanie na komendy z MQTT (z timeout'em)
 *
 * Funkcja blokująca - czeka na komendy przez określony czas.
 * Używana w głównej pętli programu po wysłaniu danych.
 *
 * @param[in] timeout_ms Maksymalny czas oczekiwania [ms]
 * @param[out] cmd Wskaźnik na strukturę komendy (wypełniana jeśli odebrano)
 *
 * @return
 *     - ESP_OK: Odebrano komendę (cmd wypełnione)
 *     - ESP_ERR_TIMEOUT: Timeout, brak komend
 *     - ESP_FAIL: Błąd odbioru
 */
esp_err_t network_wait_for_commands(int timeout_ms, network_cmd_t *cmd);

/**
 * @brief Wyczyszczenie retained message dla komendy (po wykonaniu)
 *
 * Wysyła pustą wiadomość z flagą retained=true aby usunąć zapamiętaną komendę
 * z brokera MQTT. Zapobiega to wielokrotnemu wykonywaniu tej samej komendy.
 *
 * @param cmd_type Typ komendy do wyczyszczenia
 *
 * @return
 *     - ESP_OK: Wyczyszczono pomyślnie
 *     - ESP_FAIL: Błąd czyszczenia
 */
esp_err_t network_clear_retained_command(network_cmd_type_t cmd_type);

/**
 * @brief Sprawdzenie stanu połączenia
 *
 * @return Stan połączenia (enum network_state_t)
 */
network_state_t network_get_state(void);

/**
 * @brief Sprawdzenie czy WiFi jest skonfigurowane (w NVS)
 *
 * @return
 *     - true: WiFi skonfigurowane
 *     - false: Wymagany provisioning
 */
bool network_is_provisioned(void);

/**
 * @brief Uruchomienie WiFi Provisioning (wymuszony)
 *
 * Funkcja pomocnicza do ręcznego uruchomienia provisioningu,
 * np. po naciśnięciu przycisku przez użytkownika.
 *
 * UWAGA: Usuwa zapisane credentials z NVS!
 *
 * @return
 *     - ESP_OK: Provisioning zakończony sukcesem
 *     - ESP_FAIL: Błąd provisioningu
 */
esp_err_t network_start_provisioning(void);

/* UWAGA: network_factory_reset() usunięta z publicznego API
 * Factory Reset dostępny tylko przez fizyczny przycisk BOOT (GPIO9)
 * Zobacz main.c: check_factory_reset_button()
 */

/**
 * @brief Pobranie konfiguracji sieciowej
 *
 * @param[out] config Wskaźnik na strukturę konfiguracji
 *
 * @return
 *     - ESP_OK: Konfiguracja pobrana
 *     - ESP_FAIL: Błąd odczytu
 */
esp_err_t network_get_config(network_config_t *config);

/**
 * @brief Zapis konfiguracji sieciowej do NVS
 *
 * @param[in] config Wskaźnik na strukturę konfiguracji
 *
 * @return
 *     - ESP_OK: Konfiguracja zapisana
 *     - ESP_FAIL: Błąd zapisu
 */
esp_err_t network_save_config(const network_config_t *config);

/**
 * @brief Pobranie siły sygnału WiFi (RSSI)
 *
 * @param[out] rssi Wskaźnik na wartość RSSI [dBm]
 *
 * @return
 *     - ESP_OK: RSSI pobrane
 *     - ESP_FAIL: WiFi nie połączony
 */
esp_err_t network_get_rssi(int8_t *rssi);

#endif /* NETWORK_MANAGER_H */
