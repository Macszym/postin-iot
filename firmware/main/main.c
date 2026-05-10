/**
 * @file main.c
 * @brief Główny program dla Inteligentnej Skrzynki na Listy
 *
 * Architektura:
 * - Maszyna stanów (State Machine)
 * - Deep Sleep z okresowym wybudzaniem
 * - Watchdog Timer (zabezpieczenie przed zawieszeniem)
 * - Obsługa GPIO Wakeup (krańcówka)
 * - Zapis interwału usypiania w NVS
 *
 * Cykl pracy:
 * 1. Wakeup (Timer lub GPIO)
 * 2. Inicjalizacja czujników
 * 3. Pomiar danych (AHT20, VL53L7CX, Bateria)
 * 4. Połączenie WiFi + MQTT
 * 5. Wysłanie danych
 * 6. Oczekiwanie na komendy (timeout)
 * 7. Deep Sleep (oszczędność energii)
 *
 * @author Maciej - Lead Embedded Architect
 * @date 2026-01-14
 */

#include <stdio.h>
#include <string.h>
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "esp_log.h"
#include "esp_system.h"
#include "esp_sleep.h"
#include "esp_task_wdt.h"
#include "nvs_flash.h"
#include "nvs.h"
#include "driver/gpio.h"
#include "sensor_manager.h"
#include "network_manager.h"
#include <time.h>

static const char *TAG = "MAIN";

/*===========================================================================*/
/*                              KONFIGURACJA                                 */
/*===========================================================================*/

/* Interwał Deep Sleep (domyślny: 5 minut) */
#define DEFAULT_SLEEP_INTERVAL_SEC      (5 * 60)
#define MIN_SLEEP_INTERVAL_SEC          30
#define MAX_SLEEP_INTERVAL_SEC          (24 * 3600)  // 24 godziny

/* Timeout watchdog (15 sekund) */
#define WATCHDOG_TIMEOUT_SEC            15

/* Timeout oczekiwania na komendy MQTT */
#define MQTT_CMD_WAIT_TIMEOUT_MS        5000

/* LED do sygnalizacji (opcjonalnie) */
#define LED_GPIO                        GPIO_NUM_15
#define LED_ENABLE                      1  // 1 = włączone, 0 = wyłączone

/* Przycisk Factory Reset (BOOT button na ESP32-C6 Seeed XIAO) */
#define FACTORY_RESET_BUTTON_GPIO       GPIO_NUM_9
#define FACTORY_RESET_HOLD_TIME_MS      5000  // 5 sekund przytrzymania

/* NVS */
#define NVS_NAMESPACE                   "app"
#define NVS_KEY_SLEEP_INTERVAL          "sleep_sec"
#define NVS_KEY_BOOT_COUNT              "boot_count"
#define NVS_KEY_LED_STATE               "led_state"

/*===========================================================================*/
/*                         MASZYNA STANÓW                                    */
/*===========================================================================*/

typedef enum {
    STATE_INIT,                 /**< Inicjalizacja systemu */
    STATE_SENSORS_INIT,         /**< Inicjalizacja czujników */
    STATE_SENSORS_READ,         /**< Odczyt danych z czujników */
    STATE_NETWORK_CONNECT,      /**< Połączenie z siecią */
    STATE_DATA_SEND,            /**< Wysłanie danych */
    STATE_WAIT_COMMANDS,        /**< Oczekiwanie na komendy */
    STATE_SLEEP_PREPARE,        /**< Przygotowanie do Deep Sleep */
    STATE_DEEP_SLEEP,           /**< Wejście w Deep Sleep */
    STATE_ERROR                 /**< Stan błędu */
} app_state_t;

static app_state_t s_current_state = STATE_INIT;

/*===========================================================================*/
/*                         ZMIENNE GLOBALNE                                  */
/*===========================================================================*/

static uint32_t s_sleep_interval_sec = DEFAULT_SLEEP_INTERVAL_SEC;
static uint32_t s_boot_count = 0;
static mailbox_data_t s_sensor_data;
static uint8_t s_led_state = 0;  // 0=OFF, 1=ON

/*===========================================================================*/
/*                         FUNKCJE POMOCNICZE                                */
/*===========================================================================*/

/**
 * @brief Inicjalizacja LED (opcjonalna sygnalizacja)
 */
static void init_led(void)
{
#if LED_ENABLE
    gpio_config_t io_conf = {
        .pin_bit_mask = (1ULL << LED_GPIO),
        .mode = GPIO_MODE_OUTPUT,
        .pull_up_en = GPIO_PULLUP_DISABLE,
        .pull_down_en = GPIO_PULLDOWN_DISABLE,
        .intr_type = GPIO_INTR_DISABLE
    };
    gpio_config(&io_conf);
    gpio_set_level(LED_GPIO, 1);  // Active-low: 1=OFF
#endif
}

/**
 * @brief Miganie LED (sygnalizacja aktywności)
 */
static void blink_led(int times, int delay_ms)
{
#if LED_ENABLE
    for (int i = 0; i < times; i++) {
        gpio_set_level(LED_GPIO, 0);  // Active-low: 0=ON
        vTaskDelay(pdMS_TO_TICKS(delay_ms));
        gpio_set_level(LED_GPIO, 1);  // Active-low: 1=OFF
        vTaskDelay(pdMS_TO_TICKS(delay_ms));
    }
#endif
}

/**
 * @brief Inicjalizacja przycisku Factory Reset
 */
static void init_factory_reset_button(void)
{
    gpio_config_t io_conf = {
        .pin_bit_mask = (1ULL << FACTORY_RESET_BUTTON_GPIO),
        .mode = GPIO_MODE_INPUT,
        .pull_up_en = GPIO_PULLUP_ENABLE,  // Pull-up (BOOT button: LOW gdy wciśnięty)
        .pull_down_en = GPIO_PULLDOWN_DISABLE,
        .intr_type = GPIO_INTR_DISABLE
    };
    gpio_config(&io_conf);

    ESP_LOGI(TAG, "Przycisk Factory Reset: GPIO%d (przytrzymaj 5s aby zresetować)",
             FACTORY_RESET_BUTTON_GPIO);
}

/**
 * @brief Sprawdzenie czy przycisk Factory Reset jest przytrzymany
 *
 * Jeśli przycisk jest przytrzymany przez 5 sekund:
 * - Wyczyść wszystkie namespaces NVS (network, app)
 * - Zrestartuj urządzenie
 *
 * @return true jeśli wykonano reset, false w przeciwnym razie
 */
static bool check_factory_reset_button(void)
{
    /* Sprawdź czy przycisk jest wciśnięty (LOW = wciśnięty, bo pull-up) */
    if (gpio_get_level(FACTORY_RESET_BUTTON_GPIO) == 0) {
        ESP_LOGW(TAG, "");
        ESP_LOGW(TAG, "╔════════════════════════════════════════════╗");
        ESP_LOGW(TAG, "║  PRZYCISK FACTORY RESET WCIŚNIĘTY!        ║");
        ESP_LOGW(TAG, "║  Przytrzymaj 5 sekund aby zresetować...   ║");
        ESP_LOGW(TAG, "╚════════════════════════════════════════════╝");
        ESP_LOGW(TAG, "");

        /* Migaj LED podczas przytrzymywania */
        uint32_t hold_time = 0;
        while (gpio_get_level(FACTORY_RESET_BUTTON_GPIO) == 0 &&
               hold_time < FACTORY_RESET_HOLD_TIME_MS) {

            /* Migaj LED co 200ms */
#if LED_ENABLE
            gpio_set_level(LED_GPIO, hold_time % 400 < 200 ? 0 : 1);
#endif
            vTaskDelay(pdMS_TO_TICKS(100));
            hold_time += 100;

            /* Reset watchdog */
            esp_task_wdt_reset();
        }

        /* Sprawdź czy przycisk był przytrzymany wystarczająco długo */
        if (hold_time >= FACTORY_RESET_HOLD_TIME_MS) {
            ESP_LOGW(TAG, "");
            ESP_LOGW(TAG, "╔════════════════════════════════════════════╗");
            ESP_LOGW(TAG, "║  WYKONYWANIE FACTORY RESET...              ║");
            ESP_LOGW(TAG, "╚════════════════════════════════════════════╝");
            ESP_LOGW(TAG, "");

            /* Wyczyść CAŁE NVS (wszystkie namespaces + klucz szyfrowania) */
            nvs_flash_erase();
            nvs_flash_init();

            ESP_LOGW(TAG, "OK NVS wyczyszczony");
            ESP_LOGW(TAG, "OK WiFi credentials usunięte (były zaszyfrowane)");
            ESP_LOGW(TAG, "OK Klucz szyfrowania NVS wygenerowany na nowo");
            ESP_LOGW(TAG, "OK Interwał zresetowany do domyślnego");
            ESP_LOGW(TAG, "OK Stan LED zresetowany");
            ESP_LOGW(TAG, "");
            ESP_LOGW(TAG, "Restart za 3 sekundy...");

            vTaskDelay(pdMS_TO_TICKS(3000));
            esp_restart();

            return true;  // Ta linia się nie wykona (restart)
        } else {
            ESP_LOGI(TAG, "Przycisk puszczony zbyt wcześnie - reset anulowany");
            /* Przywróć LED do poprzedniego stanu */
#if LED_ENABLE
            gpio_set_level(LED_GPIO, !s_led_state);
#endif
        }
    }

    return false;
}

/**
 * @brief Wczytanie interwału usypiania z NVS
 */
static esp_err_t load_sleep_interval(void)
{
    nvs_handle_t nvs_handle;
    esp_err_t ret = nvs_open(NVS_NAMESPACE, NVS_READONLY, &nvs_handle);

    if (ret == ESP_OK) {
        ret = nvs_get_u32(nvs_handle, NVS_KEY_SLEEP_INTERVAL, &s_sleep_interval_sec);
        if (ret == ESP_OK) {
            ESP_LOGI(TAG, "Wczytano interwał z NVS: %lu s", (unsigned long)s_sleep_interval_sec);
        } else {
            ESP_LOGW(TAG, "Brak interwału w NVS (%s), użyto domyślnego: %lu s",
                     esp_err_to_name(ret), (unsigned long)DEFAULT_SLEEP_INTERVAL_SEC);
            s_sleep_interval_sec = DEFAULT_SLEEP_INTERVAL_SEC;
        }
        nvs_close(nvs_handle);
    } else {
        ESP_LOGE(TAG, "Nie można otworzyć NVS do odczytu: %s", esp_err_to_name(ret));
        s_sleep_interval_sec = DEFAULT_SLEEP_INTERVAL_SEC;
    }

    return ESP_OK;
}

/**
 * @brief Zapisanie interwału usypiania do NVS
 */
static esp_err_t save_sleep_interval(uint32_t interval_sec)
{
    /* Walidacja */
    if (interval_sec < MIN_SLEEP_INTERVAL_SEC || interval_sec > MAX_SLEEP_INTERVAL_SEC) {
        ESP_LOGE(TAG, "Nieprawidłowy interwał: %lu s (dozwolone: %d-%ld s)",
                 (unsigned long)interval_sec, MIN_SLEEP_INTERVAL_SEC,
                 (unsigned long)MAX_SLEEP_INTERVAL_SEC);
        return ESP_ERR_INVALID_ARG;
    }

    ESP_LOGI(TAG, "Zapisywanie interwału do NVS: %lu s", (unsigned long)interval_sec);

    nvs_handle_t nvs_handle;
    esp_err_t ret = nvs_open(NVS_NAMESPACE, NVS_READWRITE, &nvs_handle);

    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można otworzyć NVS do zapisu: %s", esp_err_to_name(ret));
        return ret;
    }

    ret = nvs_set_u32(nvs_handle, NVS_KEY_SLEEP_INTERVAL, interval_sec);
    if (ret == ESP_OK) {
        ESP_LOGI(TAG, "nvs_set_u32() OK, wykonuję commit...");
        ret = nvs_commit(nvs_handle);
        if (ret == ESP_OK) {
            ESP_LOGI(TAG, "nvs_commit() OK");
        } else {
            ESP_LOGE(TAG, "nvs_commit() FAILED: %s", esp_err_to_name(ret));
        }
    } else {
        ESP_LOGE(TAG, "nvs_set_u32() FAILED: %s", esp_err_to_name(ret));
    }

    nvs_close(nvs_handle);

    if (ret == ESP_OK) {
        s_sleep_interval_sec = interval_sec;
        ESP_LOGI(TAG, "OK Nowy interwał zapisany pomyślnie: %lu s", (unsigned long)interval_sec);
    } else {
        ESP_LOGE(TAG, "BŁĄD Błąd zapisu interwału do NVS: %s", esp_err_to_name(ret));
    }

    return ret;
}

/**
 * @brief Wczytanie stanu LED z NVS
 */
static void load_led_state(void)
{
    nvs_handle_t nvs_handle;
    esp_err_t ret = nvs_open(NVS_NAMESPACE, NVS_READONLY, &nvs_handle);

    if (ret == ESP_OK) {
        ret = nvs_get_u8(nvs_handle, NVS_KEY_LED_STATE, &s_led_state);
        if (ret == ESP_OK) {
            ESP_LOGI(TAG, "Stan LED wczytany z NVS: %s", s_led_state ? "ON" : "OFF");
        } else if (ret == ESP_ERR_NVS_NOT_FOUND) {
            s_led_state = 0;  // Domyślnie OFF
            ESP_LOGI(TAG, "Brak stanu LED w NVS, używam OFF");
        } else {
            ESP_LOGW(TAG, "Błąd odczytu stanu LED: %s", esp_err_to_name(ret));
        }
        nvs_close(nvs_handle);
    } else {
        ESP_LOGW(TAG, "Nie można otworzyć NVS do odczytu stanu LED");
    }
}

/**
 * @brief Zapis stanu LED do NVS
 */
static esp_err_t save_led_state(uint8_t state)
{
    nvs_handle_t nvs_handle;
    esp_err_t ret = nvs_open(NVS_NAMESPACE, NVS_READWRITE, &nvs_handle);

    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można otworzyć NVS do zapisu stanu LED: %s", esp_err_to_name(ret));
        return ret;
    }

    ret = nvs_set_u8(nvs_handle, NVS_KEY_LED_STATE, state);
    if (ret == ESP_OK) {
        ret = nvs_commit(nvs_handle);
        if (ret == ESP_OK) {
            s_led_state = state;
            ESP_LOGI(TAG, "OK Stan LED zapisany: %s", state ? "ON" : "OFF");
        } else {
            ESP_LOGE(TAG, "nvs_commit() FAILED dla LED: %s", esp_err_to_name(ret));
        }
    } else {
        ESP_LOGE(TAG, "nvs_set_u8() FAILED dla LED: %s", esp_err_to_name(ret));
    }

    nvs_close(nvs_handle);
    return ret;
}

/**
 * @brief Inkrementacja licznika bootów
 */
static void increment_boot_count(void)
{
    nvs_handle_t nvs_handle;
    esp_err_t ret = nvs_open(NVS_NAMESPACE, NVS_READWRITE, &nvs_handle);

    if (ret == ESP_OK) {
        ret = nvs_get_u32(nvs_handle, NVS_KEY_BOOT_COUNT, &s_boot_count);
        if (ret != ESP_OK) {
            s_boot_count = 0;
        }

        s_boot_count++;
        nvs_set_u32(nvs_handle, NVS_KEY_BOOT_COUNT, s_boot_count);
        nvs_commit(nvs_handle);
        nvs_close(nvs_handle);
    }

    ESP_LOGI(TAG, "=== Boot #%lu ===", (unsigned long)s_boot_count);
}

/**
 * @brief Wyświetlenie przyczyny wybudzenia
 */
static void print_wakeup_reason(void)
{
    esp_sleep_wakeup_cause_t wakeup_reason = esp_sleep_get_wakeup_cause();

    switch (wakeup_reason) {
        case ESP_SLEEP_WAKEUP_TIMER:
            ESP_LOGI(TAG, "Wakeup: Timer (okresowe wybudzenie)");
            break;

        case ESP_SLEEP_WAKEUP_EXT0:
        case ESP_SLEEP_WAKEUP_EXT1:
            {
                /* Software debounce: sprawdź czy GPIO jest stabilnie HIGH przez 100ms
                 * UWAGA: Logika odwrócona - wakeup na HIGH (switch → 3.3V)
                 */
                ESP_LOGI(TAG, "Wakeup: GPIO - sprawdzam stabilność sygnału...");

                bool valid_trigger = true;
                for (int i = 0; i < 10; i++) {
                    vTaskDelay(pdMS_TO_TICKS(10));  // Czekaj 10ms
                    int gpio_level = gpio_get_level(SENSORS_WAKEUP_PIN);

                    if (gpio_level == 0) {
                        ESP_LOGW(TAG, "  UWAGA  GPIO wrócił do LOW - fałszywe wykrycie (bounce)!");
                        valid_trigger = false;
                        break;
                    }
                }

                if (valid_trigger) {
                    ESP_LOGI(TAG, "Wakeup: GPIO (krańcówka wyzwolona!) - sygnał stabilny");
                    blink_led(5, 100);  // Sygnalizacja zdarzenia
                } else {
                    ESP_LOGW(TAG, "Wakeup: GPIO - ZIGNOROWANO (bounce/drgania switcha)");
                    // Nie rób nic specjalnego, normalnie przejdź przez cykl
                }
            }
            break;

        case ESP_SLEEP_WAKEUP_UNDEFINED:
        default:
            ESP_LOGI(TAG, "Wakeup: Power-on reset lub inne");
            break;
    }
}

/**
 * @brief Konfiguracja źródeł wybudzenia z Deep Sleep
 */
static void configure_wakeup_sources(void)
{
    /* 1. Wakeup timerowy (okresowy) */
    ESP_LOGI(TAG, "Konfiguracja Deep Sleep: %lu sekund", (unsigned long)s_sleep_interval_sec);
    esp_sleep_enable_timer_wakeup(s_sleep_interval_sec * 1000000ULL);  // us

    /* 2. Wakeup z GPIO (krańcówka)
     * UWAGA: GPIO0 wakeup działa TYLKO przy zasilaniu z baterii (bez USB)
     * Logika odwrócona: wakeup na HIGH
     * Switch: GPIO0 ──── [Switch] ──── 3.3V
     * Pull-down internal: normalnie LOW, switch zamknięty → HIGH → wakeup
     */
    const uint64_t wakeup_pin_mask = (1ULL << SENSORS_WAKEUP_PIN);

    /* Konfiguracja pull-down dla GPIO0 */
    gpio_pullup_dis(SENSORS_WAKEUP_PIN);
    gpio_pulldown_en(SENSORS_WAKEUP_PIN);  // Pull-down: normalnie LOW

    /* GPIO wakeup na poziom HIGH (switch zamknięty = 3.3V = HIGH) */
    esp_sleep_enable_ext1_wakeup(wakeup_pin_mask, ESP_EXT1_WAKEUP_ANY_HIGH);

    ESP_LOGI(TAG, "Wakeup źródła: Timer (%lu s) + GPIO%d na HIGH (switch → 3.3V)",
             (unsigned long)s_sleep_interval_sec, SENSORS_WAKEUP_PIN);
}

/**
 * @brief Obsługa komendy z MQTT
 */
static void handle_mqtt_command(const network_cmd_t *cmd)
{
    ESP_LOGI(TAG, "Przetwarzanie komendy: type=%d, param=%ld", cmd->type, cmd->param);

    switch (cmd->type) {
        case NETWORK_CMD_LED_ON:
            ESP_LOGI(TAG, "Komenda: LED ON");
            gpio_set_level(LED_GPIO, 0);  // Active-low: 0=ON
            save_led_state(1);  // Zapisz logiczny stan ON w NVS
            network_clear_retained_command(cmd->type);  // Wyczyść retained message
            break;

        case NETWORK_CMD_LED_OFF:
            ESP_LOGI(TAG, "Komenda: LED OFF");
            gpio_set_level(LED_GPIO, 1);  // Active-low: 1=OFF
            save_led_state(0);  // Zapisz logiczny stan OFF w NVS
            network_clear_retained_command(cmd->type);  // Wyczyść retained message
            break;

        case NETWORK_CMD_LED_BLINK:
            ESP_LOGI(TAG, "Komenda: LED BLINK");
            blink_led(5, 200);
            // Przywróć poprzedni stan LED po miganiu (odwrócona logika)
            gpio_set_level(LED_GPIO, !s_led_state);
            network_clear_retained_command(cmd->type);  // Wyczyść retained message
            break;

        case NETWORK_CMD_SET_INTERVAL:
            ESP_LOGI(TAG, "Komenda: SET INTERVAL = %ld s", cmd->param);
            if (cmd->param >= MIN_SLEEP_INTERVAL_SEC && cmd->param <= MAX_SLEEP_INTERVAL_SEC) {
                save_sleep_interval(cmd->param);
                network_clear_retained_command(cmd->type);  // Wyczyść retained message
            } else {
                ESP_LOGW(TAG, "Interwał poza zakresem: %ld s", cmd->param);
            }
            break;

        case NETWORK_CMD_REBOOT:
            ESP_LOGW(TAG, "Komenda: REBOOT");
            vTaskDelay(pdMS_TO_TICKS(1000));
            esp_restart();
            break;

        default:
            ESP_LOGW(TAG, "Nieznana komenda: %d", cmd->type);
            break;
    }
}

/*===========================================================================*/
/*                         MASZYNA STANÓW                                    */
/*===========================================================================*/

/**
 * @brief STATE_INIT - Inicjalizacja systemu
 */
static app_state_t state_init(void)
{
    ESP_LOGI(TAG, "");
    ESP_LOGI(TAG, "=== STATE_INIT: Inicjalizacja systemu ===");

    /* LED */
    init_led();

    /* NVS - inicjalizacja */
    ESP_LOGI(TAG, "Inicjalizacja NVS...");
    esp_err_t ret = nvs_flash_init();
    if (ret == ESP_ERR_NVS_NO_FREE_PAGES || ret == ESP_ERR_NVS_NEW_VERSION_FOUND) {
        /* NVS partition was truncated and needs to be erased */
        ESP_LOGW(TAG, "NVS wymaga wymazania, wykonuję nvs_flash_erase()...");
        ESP_ERROR_CHECK(nvs_flash_erase());
        ret = nvs_flash_init();
    }
    ESP_ERROR_CHECK(ret);
    ESP_LOGI(TAG, "OK NVS zainicjalizowany");

    /* NVS - wczytanie danych */
    increment_boot_count();
    load_sleep_interval();
    load_led_state();  // Wczytaj stan LED z NVS

    /* Przywróć stan LED po wakeup (logika odwrócona - active-low) */
    gpio_set_level(LED_GPIO, !s_led_state);  // 0=ON, 1=OFF (odwrócona logika)
    ESP_LOGI(TAG, "LED ustawiony na: %s", s_led_state ? "ON" : "OFF");

    /* Wakeup reason */
    print_wakeup_reason();

    /* Resetowanie Watchdog */
    esp_task_wdt_reset();

    return STATE_SENSORS_INIT;
}

/**
 * @brief STATE_SENSORS_INIT - Inicjalizacja czujników
 */
static app_state_t state_sensors_init(void)
{
    ESP_LOGI(TAG, "\n[STAN] Inicjalizacja czujników...");

    esp_err_t ret = sensors_init();
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd inicjalizacji czujników!");
        return STATE_ERROR;
    }

    /* Włączenie VL53L7CX (ToF) */
    ESP_LOGI(TAG, "Włączanie czujnika VL53L7CX...");
    ret = sensors_wake_up_tof();
    if (ret != ESP_OK) {
        ESP_LOGW(TAG, "VL53L7CX niedostępny, kontynuuję bez ToF");
        /* Nie przerywamy - system może działać bez ToF */
    }

    esp_task_wdt_reset();
    return STATE_SENSORS_READ;
}

/**
 * @brief STATE_SENSORS_READ - Odczyt danych
 */
static app_state_t state_sensors_read(void)
{
    ESP_LOGI(TAG, "\n[STAN] Odczyt danych z czujników...");

    /* Oczekiwanie na ustabilizowanie się VL53L7CX (pierwsze pomiary mogą być nieprecyzyjne) */
    vTaskDelay(pdMS_TO_TICKS(500));

    /* Odczyt wszystkich danych */
    s_sensor_data = sensors_read_all();

    /* Wyświetlenie podsumowania */
    ESP_LOGI(TAG, "");
    ESP_LOGI(TAG, "===== DANE Z CZUJNIKÓW =====");
    ESP_LOGI(TAG, "Temperatura:  %.1f °C  [%s]",
             s_sensor_data.temperature_celsius,
             s_sensor_data.aht20_valid ? "OK" : "BŁĄD");
    ESP_LOGI(TAG, "Wilgotność:   %.1f %%   [%s]",
             s_sensor_data.humidity_percent,
             s_sensor_data.aht20_valid ? "OK" : "BŁĄD");

    /* Odległość - jeśli 65535 to brak obiektu */
    if (s_sensor_data.distance_mm == 0xFFFF) {
        ESP_LOGI(TAG, "Odległość:    BRAK        [%s]",
                 s_sensor_data.vl53l7cx_valid ? "OK" : "BŁĄD");
    } else {
        ESP_LOGI(TAG, "Odległość:    %d mm    [%s]",
                 s_sensor_data.distance_mm,
                 s_sensor_data.vl53l7cx_valid ? "OK" : "BŁĄD");
    }

    ESP_LOGI(TAG, "Bateria:      %.2f V   [%s]",
             s_sensor_data.battery_voltage,
             s_sensor_data.battery_valid ? "OK" : "BŁĄD");
    ESP_LOGI(TAG, "List:         %s",
             s_sensor_data.is_box_in ? "WYKRYTO OK" : "BRAK BŁĄD");
    ESP_LOGI(TAG, "============================");

    /* Alarm: niskie napięcie baterii */
    if (s_sensor_data.battery_valid && s_sensor_data.battery_voltage < 3.3f) {
        ESP_LOGW(TAG, "UWAGA: Niskie napięcie baterii! Rozważ wymianę.");
        blink_led(10, 100);
    }

    esp_task_wdt_reset();
    return STATE_NETWORK_CONNECT;
}

/**
 * @brief STATE_NETWORK_CONNECT - Połączenie z siecią
 */
static app_state_t state_network_connect(void)
{
    ESP_LOGI(TAG, "\n[STAN] Łączenie z siecią...");

    /* Inicjalizacja modułu sieciowego */
    esp_task_wdt_reset();
    esp_err_t ret = network_init();
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd inicjalizacji sieci!");
        return STATE_ERROR;
    }

    /* Połączenie (WiFi + MQTT) - może trwać długo przez provisioning */
    esp_task_wdt_reset();
    ret = network_connect();
    esp_task_wdt_reset();

    if (ret == ESP_ERR_TIMEOUT) {
        ESP_LOGW(TAG, "Timeout provisioning - przechodź do Deep Sleep");
        return STATE_SLEEP_PREPARE;
    } else if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd połączenia sieciowego!");
        /* W przypadku błędu: próbujemy dalej, ale bez wysyłki */
        return STATE_SLEEP_PREPARE;
    }

    ESP_LOGI(TAG, "Sieć połączona pomyślnie");

    esp_task_wdt_reset();
    return STATE_DATA_SEND;
}

/**
 * @brief STATE_DATA_SEND - Wysłanie danych
 */
static app_state_t state_data_send(void)
{
    ESP_LOGI(TAG, "\n[STAN] Wysyłanie danych...");

    /* Pobranie konfiguracji */
    network_config_t config;
    network_get_config(&config);

    /* Wysłanie danych pomiarowych */
    esp_err_t ret = network_send_data(&s_sensor_data, config.user_hash, config.device_id);
    if (ret != ESP_OK) {
        ESP_LOGW(TAG, "Błąd wysyłania danych MQTT");
    } else {
        ESP_LOGI(TAG, "Dane wysłane pomyślnie");
        blink_led(2, 100);
    }

    esp_task_wdt_reset();
    return STATE_WAIT_COMMANDS;
}

/**
 * @brief STATE_WAIT_COMMANDS - Oczekiwanie na komendy
 */
static app_state_t state_wait_commands(void)
{
    ESP_LOGI(TAG, "\n[STAN] Oczekiwanie na komendy (%d ms)...", MQTT_CMD_WAIT_TIMEOUT_MS);

    /* Reset watchdog przed długą operacją oczekiwania */
    esp_task_wdt_reset();

    network_cmd_t cmd;
    esp_err_t ret = network_wait_for_commands(MQTT_CMD_WAIT_TIMEOUT_MS, &cmd);

    if (ret == ESP_OK) {
        ESP_LOGI(TAG, "Odebrano komendę!");
        handle_mqtt_command(&cmd);

        /* Dodatkowe oczekiwanie na kolejne komendy */
        esp_task_wdt_reset();
        vTaskDelay(pdMS_TO_TICKS(1000));
    } else {
        ESP_LOGI(TAG, "Brak komend (timeout)");
    }

    esp_task_wdt_reset();
    return STATE_SLEEP_PREPARE;
}

/**
 * @brief STATE_SLEEP_PREPARE - Przygotowanie do Deep Sleep
 */
static app_state_t state_sleep_prepare(void)
{
    ESP_LOGI(TAG, "\n[STAN] Przygotowanie do Deep Sleep...");

    /* Wyłączenie czujników */
    sensors_shutdown();

    /* Rozłączenie sieci */
    network_disconnect();
    network_deinit();

    /* Ustaw LED zgodnie z zapisanym stanem (będzie przywrócony po wakeup) */
    gpio_set_level(LED_GPIO, !s_led_state);  // Active-low: zapisany stan

    /* Diagnostyka: sprawdź stan GPIO0 przed Deep Sleep
     * UWAGA: Używamy logiki odwróconej (wakeup on HIGH)
     * Prawidłowo: GPIO0 = LOW (pull-down, switch otwarty)
     * Problem: GPIO0 = HIGH (switch zamknięty)
     */
    int gpio0_level = gpio_get_level(SENSORS_WAKEUP_PIN);
    ESP_LOGI(TAG, "GPIO%d przed Deep Sleep: %s", SENSORS_WAKEUP_PIN, gpio0_level ? "HIGH (PROBLEM!)" : "LOW (OK)");

    if (gpio0_level == 1) {
        ESP_LOGW(TAG, "UWAGA  GPIO%d jest HIGH przed Deep Sleep - ESP obudzi się natychmiast!", SENSORS_WAKEUP_PIN);
        ESP_LOGW(TAG, "    Sprawdź czy switch nie jest zamknięty lub zwarte do 3.3V");
    }

    /* Konfiguracja źródeł wybudzenia */
    configure_wakeup_sources();

    ESP_LOGI(TAG, "System przygotowany do uśpienia");

    return STATE_DEEP_SLEEP;
}

/**
 * @brief STATE_DEEP_SLEEP - Wejście w Deep Sleep
 */
static app_state_t state_deep_sleep(void)
{
    ESP_LOGI(TAG, "\n[STAN] Wchodzę w Deep Sleep na %lu sekund...", (unsigned long)s_sleep_interval_sec);
    ESP_LOGI(TAG, "========================================\n");

    /* Usunięcie watchdog przed Deep Sleep */
    esp_task_wdt_delete(NULL);

    /* Krótkie opóźnienie na flush logów */
    vTaskDelay(pdMS_TO_TICKS(500));

    /* Deep Sleep */
    esp_deep_sleep_start();

    /* Ta linia nigdy nie zostanie wykonana (urządzenie się zrestartuje po wakeup) */
    return STATE_INIT;
}

/**
 * @brief STATE_ERROR - Obsługa błędu
 */
static app_state_t state_error(void)
{
    ESP_LOGE(TAG, "\n[STAN] BŁĄD KRYTYCZNY!");

    /* Sygnalizacja LED - szybkie miganie (active-low) */
    for (int i = 0; i < 20; i++) {
        gpio_set_level(LED_GPIO, (i % 2) ? 1 : 0);  // Active-low: 0=ON, 1=OFF
        vTaskDelay(pdMS_TO_TICKS(100));
    }

    /* Próba odzyskania: Deep Sleep */
    ESP_LOGW(TAG, "Próba odzyskania: wchodzę w Deep Sleep...");

    return STATE_SLEEP_PREPARE;
}

/*===========================================================================*/
/*                         GŁÓWNA FUNKCJA                                    */
/*===========================================================================*/

void app_main(void)
{
    ESP_LOGI(TAG, "");
    ESP_LOGI(TAG, "");
    ESP_LOGI(TAG, " ##############################");
    ESP_LOGI(TAG, " #                            #");
    ESP_LOGI(TAG, " #        P O S T I N        #");
    ESP_LOGI(TAG, " #                            #");
    ESP_LOGI(TAG, " ##############################");
    ESP_LOGI(TAG, "");

    /* Watchdog - dodajemy tylko bieżący task */
    ESP_LOGI(TAG, "Dodawanie main task do Watchdog (%d s)...", WATCHDOG_TIMEOUT_SEC);
    esp_task_wdt_add(NULL);  // Dodanie bieżącego task'a
    esp_task_wdt_reset();

    /* Przycisk Factory Reset - sprawdzamy NA POCZĄTKU, przy każdym wakeup */
    init_factory_reset_button();

    ESP_LOGI(TAG, "Sprawdzanie przycisku Factory Reset (GPIO%d)...", FACTORY_RESET_BUTTON_GPIO);
    if (check_factory_reset_button()) {
        /* Funkcja nie powróci (restart po factory reset) */
    }
    ESP_LOGI(TAG, "Factory Reset NIE wykryty - kontynuacja normalnej pracy");

    /* Główna pętla maszyny stanów */
    while (1) {
        switch (s_current_state) {
            case STATE_INIT:
                s_current_state = state_init();
                break;

            case STATE_SENSORS_INIT:
                s_current_state = state_sensors_init();
                break;

            case STATE_SENSORS_READ:
                s_current_state = state_sensors_read();
                break;

            case STATE_NETWORK_CONNECT:
                s_current_state = state_network_connect();
                break;

            case STATE_DATA_SEND:
                s_current_state = state_data_send();
                break;

            case STATE_WAIT_COMMANDS:
                s_current_state = state_wait_commands();
                break;

            case STATE_SLEEP_PREPARE:
                s_current_state = state_sleep_prepare();
                break;

            case STATE_DEEP_SLEEP:
                s_current_state = state_deep_sleep();
                break;

            case STATE_ERROR:
                s_current_state = state_error();
                break;

            default:
                ESP_LOGE(TAG, "Nieznany stan: %d", s_current_state);
                s_current_state = STATE_ERROR;
                break;
        }

        /* Reset Watchdog w każdej iteracji */
        esp_task_wdt_reset();

        /* Krótka przerwa między stanami */
        vTaskDelay(pdMS_TO_TICKS(100));
    }
}
