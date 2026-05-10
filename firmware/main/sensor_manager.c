/**
 * @file sensor_manager.c
 * @brief Implementacja modułu zarządzania czujnikami
 *
 * @author Maciej
 * @date 2026-01-14
 */

#include "sensor_manager.h"
#include "aht20.h"
#include "esp_log.h"
#include "esp_adc/adc_oneshot.h"
#include "esp_adc/adc_cali.h"
#include "esp_adc/adc_cali_scheme.h"
#include "driver/gpio.h"
#include "driver/i2c_master.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "esp_task_wdt.h"
#include <string.h>

/* Includy dla VL53L7CX - TO DO: Sprawdzić ścieżki po utworzeniu komponentu */
#include "vl53l7cx_api.h"
#include "platform.h"

/* Deklaracja forward funkcji pomocniczej z platform.c */
extern uint8_t vl53l7cx_set_i2c_bus(void *bus_handle, uint16_t device_address);

static const char *TAG = "SENSOR_MGR";

/*===========================================================================*/
/*                         ZMIENNE PRYWATNE                                  */
/*===========================================================================*/

/* Uchwyty czujników i peryferiów */
static aht20_handle_t s_aht20_handle;
static VL53L7CX_Configuration s_vl53l7cx_dev;
static VL53L7CX_ResultsData s_vl53l7cx_results;

/* Uchwyty I2C i ADC */
static i2c_master_bus_handle_t s_i2c_bus_handle = NULL;
static adc_oneshot_unit_handle_t s_adc_handle = NULL;
static adc_cali_handle_t s_adc_cali_handle = NULL;

/* Flagi stanu */
static bool s_sensors_initialized = false;
static vl53l7cx_state_t s_vl53l7cx_state = VL53L7CX_STATE_UNINITIALIZED;

/*===========================================================================*/
/*                         FUNKCJE PRYWATNE                                  */
/*===========================================================================*/

/*
 * UWAGA: Funkcja priv_init_i2c_bus() została usunięta.
 * Magistrala I2C jest teraz tworzona przez bibliotekę AHT20 (aht20_init)
 * i współdzielona z VL53L7CX przez s_i2c_bus_handle = s_aht20_handle.bus_handle.
 */

/**
 * @brief Inicjalizacja magistrali I2C
 */
static esp_err_t priv_init_i2c_bus(void)
{
    if (s_i2c_bus_handle != NULL) {
        ESP_LOGW(TAG, "Magistrala I2C już zainicjalizowana");
        return ESP_OK;
    }

    i2c_master_bus_config_t bus_config = {
        .i2c_port = -1,  // Auto-select
        .sda_io_num = SENSORS_I2C_SDA_PIN,
        .scl_io_num = SENSORS_I2C_SCL_PIN,
        .clk_source = I2C_CLK_SRC_DEFAULT,
        .glitch_ignore_cnt = 7,
        .flags.enable_internal_pullup = true
    };

    esp_err_t ret = i2c_new_master_bus(&bus_config, &s_i2c_bus_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można utworzyć magistrali I2C: %s", esp_err_to_name(ret));
        return ret;
    }

    ESP_LOGI(TAG, "Magistrala I2C zainicjalizowana (SDA: GPIO%d, SCL: GPIO%d)",
             SENSORS_I2C_SDA_PIN, SENSORS_I2C_SCL_PIN);

#ifdef SENSOR_I2C_SCAN_ENABLE
    /* Skanowanie magistrali I2C (diagnostyka) - zakomentowane domyślnie dla szybszego bootu */
    ESP_LOGI(TAG, "Skanowanie magistrali I2C...");
    int devices_found = 0;
    for (uint8_t addr = 0x03; addr < 0x78; addr++) {
        i2c_device_config_t test_config = {
            .dev_addr_length = I2C_ADDR_BIT_LEN_7,
            .device_address = addr,
            .scl_speed_hz = 100000
        };
        i2c_master_dev_handle_t test_handle;
        if (i2c_master_bus_add_device(s_i2c_bus_handle, &test_config, &test_handle) == ESP_OK) {
            uint8_t dummy;
            if (i2c_master_receive(test_handle, &dummy, 1, 100) == ESP_OK) {
                ESP_LOGI(TAG, "  -> Znaleziono urządzenie I2C: 0x%02X", addr);
                devices_found++;
            }
            i2c_master_bus_rm_device(test_handle);
        }
    }
    ESP_LOGI(TAG, "Skanowanie zakończone. Znaleziono %d urządzeń", devices_found);
#endif

    return ESP_OK;
}

/**
 * @brief Inicjalizacja czujnika AHT20 (dodanie do współdzielonej magistrali)
 */
static esp_err_t priv_init_aht20(void)
{
    /* Dodanie urządzenia AHT20 do współdzielonej magistrali I2C */
    i2c_device_config_t dev_config = {
        .dev_addr_length = I2C_ADDR_BIT_LEN_7,
        .device_address = AHT20_I2C_ADDRESS,
        .scl_speed_hz = 100000  // 100 kHz dla AHT20
    };

    i2c_master_dev_handle_t aht20_dev_handle = NULL;
    esp_err_t ret = i2c_master_bus_add_device(s_i2c_bus_handle, &dev_config, &aht20_dev_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można dodać AHT20 do magistrali I2C: %s", esp_err_to_name(ret));
        ESP_LOGW(TAG, "Sprawdź połączenia I2C (adres 0x38)");
        return ret;
    }

    /* Zapisanie uchwytu do struktury (dla kompatybilności) */
    s_aht20_handle.dev_handle = aht20_dev_handle;
    s_aht20_handle.bus_handle = s_i2c_bus_handle;

    /* Odczekanie po włączeniu zasilania (zgodnie z datasheet) - zwiększone dla pewności */
    vTaskDelay(pdMS_TO_TICKS(100));  // 100ms zamiast 40ms

    /* Test komunikacji - odczyt statusu z retry */
    uint8_t status_cmd = AHT20_CMD_GET_STATUS;
    uint8_t status_data;
    const int max_retries = 5;
    int retry_count = 0;

    for (retry_count = 0; retry_count < max_retries; retry_count++) {
        ret = i2c_master_transmit_receive(aht20_dev_handle, &status_cmd, 1, &status_data, 1, 1000);
        if (ret == ESP_OK) {
            break;  // Sukces!
        }

        ESP_LOGW(TAG, "AHT20 retry %d/%d...", retry_count + 1, max_retries);
        vTaskDelay(pdMS_TO_TICKS(50));  // Czekaj przed kolejną próbą
    }

    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "AHT20 nie odpowiada po %d próbach: %s", max_retries, esp_err_to_name(ret));
        ESP_LOGW(TAG, "Sprawdź połączenia I2C (adres 0x38)");
        i2c_master_bus_rm_device(aht20_dev_handle);
        return ret;
    }

    ESP_LOGI(TAG, "AHT20 dodany do magistrali I2C (adres 0x38), status: 0x%02X", status_data);

    /* Sprawdzenie czy czujnik wymaga kalibracji */
    if (!(status_data & AHT20_STATUS_CAL_MASK)) {
        ESP_LOGW(TAG, "AHT20 nie jest skalibrowany - wysyłanie komendy inicjalizacji");

        /* Wysłanie komendy inicjalizacji (0xBE, 0x08, 0x00) */
        uint8_t init_cmd[3] = {
            AHT20_CMD_INITIALIZE,
            AHT20_INIT_PARAM1,
            AHT20_INIT_PARAM2
        };
        ret = i2c_master_transmit(aht20_dev_handle, init_cmd, sizeof(init_cmd), 1000);
        if (ret != ESP_OK) {
            ESP_LOGE(TAG, "Błąd wysyłania komendy inicjalizacji AHT20: %s", esp_err_to_name(ret));
            i2c_master_bus_rm_device(aht20_dev_handle);
            return ret;
        }

        /* Odczekanie po inicjalizacji */
        vTaskDelay(pdMS_TO_TICKS(AHT20_INIT_DELAY_MS));

        /* Ponowne sprawdzenie statusu */
        ret = i2c_master_transmit_receive(aht20_dev_handle, &status_cmd, 1, &status_data, 1, 1000);
        if (ret != ESP_OK || !(status_data & AHT20_STATUS_CAL_MASK)) {
            ESP_LOGE(TAG, "Inicjalizacja AHT20 nie powiodła się (status: 0x%02X)", status_data);
            i2c_master_bus_rm_device(aht20_dev_handle);
            return ESP_FAIL;
        }

        ESP_LOGI(TAG, "AHT20 zainicjalizowany i skalibrowany pomyślnie");
    }

    s_aht20_handle.is_initialized = true;
    return ESP_OK;
}

/**
 * @brief Konfiguracja pinu LPn dla VL53L7CX
 */
static esp_err_t priv_init_vl53l7cx_power_pin(void)
{
    gpio_config_t io_conf = {
        .pin_bit_mask = (1ULL << SENSORS_VL53L7CX_LPN_PIN),
        .mode = GPIO_MODE_OUTPUT,
        .pull_up_en = GPIO_PULLUP_DISABLE,
        .pull_down_en = GPIO_PULLDOWN_DISABLE,
        .intr_type = GPIO_INTR_DISABLE
    };

    esp_err_t ret = gpio_config(&io_conf);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd konfiguracji pinu LPn: %s", esp_err_to_name(ret));
        return ret;
    }

    /* Domyślnie wyłączamy zasilanie (oszczędność energii) */
    gpio_set_level(SENSORS_VL53L7CX_LPN_PIN, 0);
    s_vl53l7cx_state = VL53L7CX_STATE_POWERED_DOWN;

    ESP_LOGI(TAG, "Pin LPn (GPIO%d) skonfigurowany, VL53L7CX wyłączony",
             SENSORS_VL53L7CX_LPN_PIN);
    return ESP_OK;
}

/**
 * @brief Inicjalizacja ADC dla pomiaru baterii
 */
static esp_err_t priv_init_adc(void)
{
    /* Konfiguracja jednostki ADC */
    adc_oneshot_unit_init_cfg_t init_config = {
        .unit_id = ADC_UNIT_1,
        .ulp_mode = ADC_ULP_MODE_DISABLE,
    };

    esp_err_t ret = adc_oneshot_new_unit(&init_config, &s_adc_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd inicjalizacji ADC: %s", esp_err_to_name(ret));
        return ret;
    }

    /* Konfiguracja kanału ADC */
    adc_oneshot_chan_cfg_t chan_config = {
        .atten = SENSORS_BATTERY_ATTEN,
        .bitwidth = ADC_BITWIDTH_12
    };

    ret = adc_oneshot_config_channel(s_adc_handle, ADC_CHANNEL_2, &chan_config);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd konfiguracji kanału ADC: %s", esp_err_to_name(ret));
        adc_oneshot_del_unit(s_adc_handle);
        s_adc_handle = NULL;
        return ret;
    }

    /* Konfiguracja kalibracji ADC */
#if ADC_CALI_SCHEME_CURVE_FITTING_SUPPORTED
    adc_cali_curve_fitting_config_t cali_config = {
        .unit_id = ADC_UNIT_1,
        .atten = SENSORS_BATTERY_ATTEN,
        .bitwidth = ADC_BITWIDTH_12,
    };
    ret = adc_cali_create_scheme_curve_fitting(&cali_config, &s_adc_cali_handle);
    if (ret == ESP_OK) {
        ESP_LOGI(TAG, "Kalibracja ADC (Curve Fitting) włączona");
    }
#elif ADC_CALI_SCHEME_LINE_FITTING_SUPPORTED
    adc_cali_line_fitting_config_t cali_config = {
        .unit_id = ADC_UNIT_1,
        .atten = SENSORS_BATTERY_ATTEN,
        .bitwidth = ADC_BITWIDTH_12,
    };
    ret = adc_cali_create_scheme_line_fitting(&cali_config, &s_adc_cali_handle);
    if (ret == ESP_OK) {
        ESP_LOGI(TAG, "Kalibracja ADC (Line Fitting) włączona");
    }
#endif

    if (ret != ESP_OK) {
        ESP_LOGW(TAG, "Kalibracja ADC niedostępna, używamy surowych wartości");
        s_adc_cali_handle = NULL;
    }

    ESP_LOGI(TAG, "ADC zainicjalizowany (GPIO%d, kanał 2)", SENSORS_BATTERY_ADC_PIN);
    return ESP_OK;
}

/**
 * @brief Odczyt napięcia baterii przez ADC
 */
static esp_err_t priv_read_battery_voltage(float *voltage)
{
    if (s_adc_handle == NULL) {
        ESP_LOGE(TAG, "ADC nie zainicjalizowany");
        *voltage = 0.0f;
        return ESP_ERR_INVALID_STATE;
    }

    int adc_raw;
    int voltage_mv = 0;
    uint32_t sum = 0;

    /* Uśrednianie wielu próbek dla lepszej stabilności */
    for (int i = 0; i < SENSORS_BATTERY_SAMPLES; i++) {
        esp_err_t ret = adc_oneshot_read(s_adc_handle, ADC_CHANNEL_2, &adc_raw);
        if (ret != ESP_OK) {
            ESP_LOGE(TAG, "Błąd odczytu ADC: %s", esp_err_to_name(ret));
            *voltage = 0.0f;
            return ret;
        }
        sum += adc_raw;
        vTaskDelay(pdMS_TO_TICKS(10));
    }

    adc_raw = sum / SENSORS_BATTERY_SAMPLES;

    /* Konwersja do mV z użyciem kalibracji (jeśli dostępna) */
    if (s_adc_cali_handle != NULL) {
        adc_cali_raw_to_voltage(s_adc_cali_handle, adc_raw, &voltage_mv);
    } else {
        /* Bez kalibracji: liniowa aproksymacja dla 12-bit ADC i atten 12dB */
        voltage_mv = (adc_raw * 3300) / 4095;
    }

    /* Uwzględnienie dzielnika napięcia i korekcji kalibracji */
    *voltage = (voltage_mv / 1000.0f) * SENSORS_BATTERY_DIVIDER * SENSORS_BATTERY_CORRECTION;

    ESP_LOGI(TAG, "ADC Debug: raw=%d, mV=%d, po_dziel=%.2fV (x%.1f x%.3f)",
             adc_raw, voltage_mv, *voltage, SENSORS_BATTERY_DIVIDER, SENSORS_BATTERY_CORRECTION);
    return ESP_OK;
}

/**
 * @brief Inicjalizacja czujnika VL53L7CX (wywoływana po włączeniu zasilania)
 */
static esp_err_t priv_init_vl53l7cx_sensor(void)
{
    uint8_t status;
    uint8_t isAlive = 0;

    /* Konfiguracja struktury platformy */
    s_vl53l7cx_dev.platform.address = SENSORS_VL53L7CX_I2C_ADDR;

    /* Sprawdzenie czy czujnik odpowiada */
    status = vl53l7cx_is_alive(&s_vl53l7cx_dev, &isAlive);
    if (status != VL53L7CX_STATUS_OK || !isAlive) {
        ESP_LOGE(TAG, "VL53L7CX nie odpowiada (status: %d, isAlive: %d)", status, isAlive);
        s_vl53l7cx_state = VL53L7CX_STATE_ERROR;
        return ESP_FAIL;
    }

    ESP_LOGI(TAG, "VL53L7CX wykryty, rozpoczynam inicjalizację...");

    /* Reset watchdog przed długą operacją (ładowanie firmware ~2.5s) */
    esp_task_wdt_reset();

    /* Inicjalizacja czujnika (ładowanie firmware'u - może trwać kilka sekund) */
    status = vl53l7cx_init(&s_vl53l7cx_dev);
    if (status != VL53L7CX_STATUS_OK) {
        ESP_LOGE(TAG, "Błąd inicjalizacji VL53L7CX: %d", status);
        s_vl53l7cx_state = VL53L7CX_STATE_ERROR;
        return ESP_FAIL;
    }

    /* Reset watchdog po długiej operacji */
    esp_task_wdt_reset();

    /* Konfiguracja rozdzielczości: 8x8 stref (64 pomiary) */
    status = vl53l7cx_set_resolution(&s_vl53l7cx_dev, VL53L7CX_RESOLUTION_8X8);
    if (status != VL53L7CX_STATUS_OK) {
        ESP_LOGW(TAG, "Nie udało się ustawić rozdzielczości 8x8, używam domyślnej");
    }

    /* Konfiguracja częstotliwości pomiarów: 1 Hz (oszczędność energii) */
    status = vl53l7cx_set_ranging_frequency_hz(&s_vl53l7cx_dev, 1);
    if (status != VL53L7CX_STATUS_OK) {
        ESP_LOGW(TAG, "Nie udało się ustawić częstotliwości 1 Hz");
    }

    /* WAŻNE: Ustawienie trybu ciągłego pomiaru (CONTINUOUS) */
    status = vl53l7cx_set_ranging_mode(&s_vl53l7cx_dev, VL53L7CX_RANGING_MODE_CONTINUOUS);
    if (status != VL53L7CX_STATUS_OK) {
        ESP_LOGE(TAG, "Nie udało się ustawić trybu CONTINUOUS: %d", status);
        s_vl53l7cx_state = VL53L7CX_STATE_ERROR;
        return ESP_FAIL;
    }

    /* Start ciągłego pomiaru */
    status = vl53l7cx_start_ranging(&s_vl53l7cx_dev);
    if (status != VL53L7CX_STATUS_OK) {
        ESP_LOGE(TAG, "Nie udało się uruchomić pomiaru VL53L7CX: %d", status);
        s_vl53l7cx_state = VL53L7CX_STATE_ERROR;
        return ESP_FAIL;
    }

    s_vl53l7cx_state = VL53L7CX_STATE_READY;
    ESP_LOGI(TAG, "VL53L7CX gotowy do pomiaru (8x8, 1Hz)");
    return ESP_OK;
}

/**
 * @brief Odczyt danych z VL53L7CX
 */
static esp_err_t priv_read_vl53l7cx(uint16_t *min_distance_mm, bool *is_mail_detected)
{
    if (s_vl53l7cx_state != VL53L7CX_STATE_READY) {
        ESP_LOGE(TAG, "VL53L7CX nie jest gotowy (stan: %d)", s_vl53l7cx_state);
        *min_distance_mm = 0xFFFF;
        *is_mail_detected = false;
        return ESP_ERR_INVALID_STATE;
    }

    uint8_t status;
    uint8_t isReady = 0;
    int timeout_count = 0;
    const int MAX_TIMEOUT_ITERATIONS = 200;  // 2 sekundy (10ms * 200)

    /* Oczekiwanie na gotowość danych */
    while (!isReady && timeout_count < MAX_TIMEOUT_ITERATIONS) {
        status = vl53l7cx_check_data_ready(&s_vl53l7cx_dev, &isReady);
        if (status != VL53L7CX_STATUS_OK) {
            ESP_LOGE(TAG, "Błąd sprawdzania gotowości danych VL53L7CX: %d", status);
            *min_distance_mm = 0xFFFF;
            *is_mail_detected = false;
            return ESP_FAIL;
        }

        if (!isReady) {
            vTaskDelay(pdMS_TO_TICKS(10));
            timeout_count++;
        }
    }

    if (!isReady) {
        ESP_LOGE(TAG, "Timeout oczekiwania na dane z VL53L7CX");
        *min_distance_mm = 0xFFFF;
        *is_mail_detected = false;
        return ESP_ERR_TIMEOUT;
    }

    /* Odczyt danych pomiarowych */
    status = vl53l7cx_get_ranging_data(&s_vl53l7cx_dev, &s_vl53l7cx_results);
    if (status != VL53L7CX_STATUS_OK) {
        ESP_LOGE(TAG, "Błąd odczytu danych VL53L7CX: %d", status);
        *min_distance_mm = 0xFFFF;
        *is_mail_detected = false;
        return ESP_FAIL;
    }

    /* Wyznaczenie minimalnej odległości ze wszystkich stref */
    uint16_t min_dist = 0xFFFF;
    int valid_targets = 0;

    /* Iteracja przez wszystkie strefy (64 dla 8x8) */
    for (int i = 0; i < SENSORS_VL53L7CX_ZONES; i++) {
        /* Sprawdzenie czy w strefie wykryto cel */
        uint8_t nb_targets = s_vl53l7cx_results.nb_target_detected[i];

        if (nb_targets > 0) {
            int16_t distance = s_vl53l7cx_results.distance_mm[VL53L7CX_NB_TARGET_PER_ZONE * i];
            uint8_t target_status = s_vl53l7cx_results.target_status[VL53L7CX_NB_TARGET_PER_ZONE * i];
            valid_targets++;

            /* Ignoruj status 255 (no valid target) i zbyt niskie odległości (<10mm - błędy) */
            if (target_status != 255 && distance >= SENSORS_MAIL_THRESHOLD_MIN_MM && distance < min_dist) {
                min_dist = distance;
            }
        }
    }

    *min_distance_mm = min_dist;
    /* List wykryty gdy odległość jest w zakresie 1-4cm */
    *is_mail_detected = (min_dist >= SENSORS_MAIL_THRESHOLD_MIN_MM && min_dist <= SENSORS_MAIL_THRESHOLD_MAX_MM);

    ESP_LOGI(TAG, "VL53L7CX: min_dist = %d mm, mail = %s, valid_targets = %d",
             min_dist == 0xFFFF ? -1 : min_dist, *is_mail_detected ? "TAK" : "NIE", valid_targets);

    return ESP_OK;
}

/*===========================================================================*/
/*                      IMPLEMENTACJA FUNKCJI PUBLICZNYCH                    */
/*===========================================================================*/

esp_err_t sensors_init(void)
{
    if (s_sensors_initialized) {
        ESP_LOGW(TAG, "Czujniki już zainicjalizowane");
        return ESP_ERR_INVALID_STATE;
    }

    ESP_LOGI(TAG, "=== Inicjalizacja czujników ===");
    ESP_LOGI(TAG, "AHT20 zasilany bezpośrednio z 3.3V (dormant mode: 0.25 μA max)");

    /* 1. Inicjalizacja magistrali I2C (niezależnie od czujników) */
    esp_err_t ret = priv_init_i2c_bus();
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Krytyczny błąd: nie można zainicjalizować magistrali I2C");
        return ret;
    }

    /* 2. Udostępnienie magistrali I2C dla VL53L7CX (przez platform.c) */
    if (vl53l7cx_set_i2c_bus(s_i2c_bus_handle, SENSORS_VL53L7CX_I2C_ADDR) != 0) {
        ESP_LOGE(TAG, "Nie można dodać VL53L7CX do magistrali I2C");
    }

    /* 3. Dodanie AHT20 do magistrali I2C (czekamy 40ms po power-on) */
    vTaskDelay(pdMS_TO_TICKS(40));  // AHT20 datasheet wymaga 40ms po włączeniu zasilania
    ret = priv_init_aht20();
    if (ret != ESP_OK) {
        ESP_LOGW(TAG, "AHT20 niedostępny, kontynuuję...");
        /* Nie przerywamy - system może działać bez AHT20 */
    }

    /* 4. Konfiguracja pinu LPn dla VL53L7CX (ale NIE włączamy czujnika) */
    ret = priv_init_vl53l7cx_power_pin();
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Konfiguracja pinu LPn nie powiodła się");
        return ret;
    }

    /* 5. Inicjalizacja ADC dla baterii */
    ret = priv_init_adc();
    if (ret != ESP_OK) {
        ESP_LOGW(TAG, "ADC niedostępne, kontynuuję...");
        /* Nie przerywamy - system może działać bez pomiaru baterii */
    }

    s_sensors_initialized = true;
    ESP_LOGI(TAG, "=== Inicjalizacja czujników zakończona ===");
    return ESP_OK;
}

esp_err_t sensors_deinit(void)
{
    if (!s_sensors_initialized) {
        return ESP_OK;
    }

    ESP_LOGI(TAG, "Deinicjalizacja czujników...");

    /* Wyłączenie VL53L7CX */
    sensors_shutdown();

    /* Deinicjalizacja AHT20 */
    aht20_deinit(&s_aht20_handle);

    /* Deinicjalizacja ADC */
    if (s_adc_cali_handle != NULL) {
#if ADC_CALI_SCHEME_CURVE_FITTING_SUPPORTED
        adc_cali_delete_scheme_curve_fitting(s_adc_cali_handle);
#elif ADC_CALI_SCHEME_LINE_FITTING_SUPPORTED
        adc_cali_delete_scheme_line_fitting(s_adc_cali_handle);
#endif
        s_adc_cali_handle = NULL;
    }

    if (s_adc_handle != NULL) {
        adc_oneshot_del_unit(s_adc_handle);
        s_adc_handle = NULL;
    }

    /* Deinicjalizacja magistrali I2C */
    if (s_i2c_bus_handle != NULL) {
        i2c_del_master_bus(s_i2c_bus_handle);
        s_i2c_bus_handle = NULL;
    }

    s_sensors_initialized = false;
    ESP_LOGI(TAG, "Czujniki zdeinicjalizowane");
    return ESP_OK;
}

esp_err_t sensors_wake_up_tof(void)
{
    if (!s_sensors_initialized) {
        ESP_LOGE(TAG, "Czujniki nie są zainicjalizowane");
        return ESP_ERR_INVALID_STATE;
    }

    if (s_vl53l7cx_state == VL53L7CX_STATE_READY) {
        ESP_LOGI(TAG, "VL53L7CX już włączony");
        return ESP_OK;
    }

    ESP_LOGI(TAG, "Włączanie VL53L7CX...");

    /* 1. Włączenie zasilania (LPn = HIGH) */
    gpio_set_level(SENSORS_VL53L7CX_LPN_PIN, 1);
    s_vl53l7cx_state = VL53L7CX_STATE_POWERED_UP;

    /* 2. Oczekiwanie na stabilizację zasilania (wymagane min. 100ms) */
    vTaskDelay(pdMS_TO_TICKS(150));

    /* 3. Inicjalizacja czujnika */
    esp_err_t ret = priv_init_vl53l7cx_sensor();
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Inicjalizacja VL53L7CX nie powiodła się");
        /* Wyłączamy zasilanie w przypadku błędu */
        gpio_set_level(SENSORS_VL53L7CX_LPN_PIN, 0);
        s_vl53l7cx_state = VL53L7CX_STATE_ERROR;
        return ret;
    }

    ESP_LOGI(TAG, "VL53L7CX włączony i gotowy");
    return ESP_OK;
}

esp_err_t sensors_shutdown(void)
{
    ESP_LOGI(TAG, "Wyłączanie czujników przed Deep Sleep...");

    /* Zatrzymanie pomiaru VL53L7CX (jeśli aktywny) */
    if (s_vl53l7cx_state == VL53L7CX_STATE_READY) {
        vl53l7cx_stop_ranging(&s_vl53l7cx_dev);
    }

    /* Wyłączenie zasilania VL53L7CX */
    gpio_set_level(SENSORS_VL53L7CX_LPN_PIN, 0);
    s_vl53l7cx_state = VL53L7CX_STATE_POWERED_DOWN;

    /* AHT20 pozostaje zasilany - automatycznie przechodzi w dormant mode (0.25 μA) */

    ESP_LOGI(TAG, "OK Czujniki przygotowane do Deep Sleep");
    ESP_LOGI(TAG, "  Pobór prądu: ESP32 ~10μA + AHT20 ~0.25μA = ~10.25μA");
    return ESP_OK;
}

mailbox_data_t sensors_read_all(void)
{
    mailbox_data_t data;
    memset(&data, 0, sizeof(data));

    data.timestamp_ms = xTaskGetTickCount() * portTICK_PERIOD_MS;

    /* 1. Odczyt AHT20 (tylko jeśli został zainicjalizowany) */
    if (s_aht20_handle.is_initialized) {
        aht20_data_t aht20_data;
        esp_err_t ret = aht20_read_data(&s_aht20_handle, &aht20_data);
        if (ret == ESP_OK && aht20_data.crc_valid) {
            data.temperature_celsius = aht20_data.temperature_celsius;
            data.humidity_percent = aht20_data.humidity_percent;
            data.aht20_valid = true;
            ESP_LOGI(TAG, "AHT20: T=%.1f°C, H=%.1f%%",
                     data.temperature_celsius, data.humidity_percent);
        } else {
            ESP_LOGW(TAG, "Błąd odczytu AHT20: %s", esp_err_to_name(ret));
            data.temperature_celsius = 0.0f;
            data.humidity_percent = 0.0f;
            data.aht20_valid = false;
        }
    } else {
        /* AHT20 niedostępny - nie logujemy błędu */
        data.temperature_celsius = 0.0f;
        data.humidity_percent = 0.0f;
        data.aht20_valid = false;
    }

    /* 2. Odczyt VL53L7CX */
    uint16_t distance;
    bool is_mail;
    esp_err_t ret = priv_read_vl53l7cx(&distance, &is_mail);
    if (ret == ESP_OK) {
        data.distance_mm = distance;
        data.is_box_in = is_mail;
        data.vl53l7cx_valid = true;
        /* Log jest już w priv_read_vl53l7cx() */
    } else {
        ESP_LOGW(TAG, "Błąd odczytu VL53L7CX: %s", esp_err_to_name(ret));
        data.distance_mm = 0xFFFF;
        data.is_box_in = false;
        data.vl53l7cx_valid = false;
    }

    /* 3. Odczyt napięcia baterii */
    float voltage;
    ret = priv_read_battery_voltage(&voltage);
    if (ret == ESP_OK) {
        data.battery_voltage = voltage;
        data.battery_valid = true;
        ESP_LOGI(TAG, "Bateria: %.2f V", voltage);
    } else {
        ESP_LOGW(TAG, "Błąd odczytu baterii: %s", esp_err_to_name(ret));
        data.battery_voltage = 0.0f;
        data.battery_valid = false;
    }

    return data;
}

esp_err_t sensors_read_aht20_only(float *temperature, float *humidity)
{
    if (!s_sensors_initialized) {
        return ESP_ERR_INVALID_STATE;
    }

    aht20_data_t data;
    esp_err_t ret = aht20_read_data(&s_aht20_handle, &data);

    if (ret == ESP_OK && data.crc_valid) {
        *temperature = data.temperature_celsius;
        *humidity = data.humidity_percent;
        return ESP_OK;
    }

    return ret;
}

esp_err_t sensors_read_battery_only(float *voltage)
{
    if (!s_sensors_initialized) {
        return ESP_ERR_INVALID_STATE;
    }

    return priv_read_battery_voltage(voltage);
}

vl53l7cx_state_t sensors_get_tof_state(void)
{
    return s_vl53l7cx_state;
}

esp_err_t sensors_test_all(void)
{
    ESP_LOGI(TAG, "");
    ESP_LOGI(TAG, "====================================");
    ESP_LOGI(TAG, "   TEST DIAGNOSTYCZNY CZUJNIKÓW    ");
    ESP_LOGI(TAG, "====================================");

    bool all_ok = true;

    /* Test AHT20 */
    ESP_LOGI(TAG, "\n[1/3] Test AHT20...");
    float temp, hum;
    esp_err_t ret = sensors_read_aht20_only(&temp, &hum);
    if (ret == ESP_OK) {
        ESP_LOGI(TAG, "  OK AHT20 OK: T=%.1f°C, H=%.1f%%", temp, hum);
    } else {
        ESP_LOGE(TAG, "  BŁĄD AHT20 BŁĄD: %s", esp_err_to_name(ret));
        all_ok = false;
    }

    /* Test VL53L7CX */
    ESP_LOGI(TAG, "\n[2/3] Test VL53L7CX...");
    ret = sensors_wake_up_tof();
    if (ret == ESP_OK) {
        vTaskDelay(pdMS_TO_TICKS(1500));  // Oczekiwanie na pierwszy pomiar

        uint16_t dist;
        bool is_mail;
        ret = priv_read_vl53l7cx(&dist, &is_mail);
        if (ret == ESP_OK) {
            ESP_LOGI(TAG, "  OK VL53L7CX OK: dist=%d mm, mail=%s",
                     dist, is_mail ? "TAK" : "NIE");
        } else {
            ESP_LOGE(TAG, "  BŁĄD VL53L7CX BŁĄD ODCZYTU: %s", esp_err_to_name(ret));
            all_ok = false;
        }

        sensors_shutdown();
    } else {
        ESP_LOGE(TAG, "  BŁĄD VL53L7CX BŁĄD INICJALIZACJI: %s", esp_err_to_name(ret));
        all_ok = false;
    }

    /* Test ADC/Bateria */
    ESP_LOGI(TAG, "\n[3/3] Test ADC (Bateria)...");
    float voltage;
    ret = sensors_read_battery_only(&voltage);
    if (ret == ESP_OK) {
        ESP_LOGI(TAG, "  OK ADC OK: U=%.2f V", voltage);

        if (voltage < 3.0f) {
            ESP_LOGW(TAG, "  UWAGA: Niskie napięcie baterii!");
        }
    } else {
        ESP_LOGE(TAG, "  BŁĄD ADC BŁĄD: %s", esp_err_to_name(ret));
        all_ok = false;
    }

    /* Podsumowanie */
    ESP_LOGI(TAG, "\n====================================");
    if (all_ok) {
        ESP_LOGI(TAG, "  OK WSZYSTKIE CZUJNIKI DZIAŁAJĄ");
    } else {
        ESP_LOGE(TAG, "  BŁĄD WYKRYTO BŁĘDY W CZUJNIKACH");
    }
    ESP_LOGI(TAG, "====================================\n");

    return all_ok ? ESP_OK : ESP_FAIL;
}
