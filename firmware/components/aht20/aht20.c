/**
 * @file aht20.c
 * @brief Implementacja biblioteki do obsługi czujnika AHT20
 */

#include "aht20.h"
#include "esp_log.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include <string.h>

static const char *TAG = "AHT20";

#define AHT20_I2C_TIMEOUT_MS    1000

/*===========================================================================*/
/*                     FUNKCJE PRYWATNE (WEWNĘTRZNE)                         */
/*===========================================================================*/

static void aht20_delay_ms(uint32_t ms)
{
    vTaskDelay(pdMS_TO_TICKS(ms));
}

static esp_err_t aht20_send_init_command(aht20_handle_t *handle)
{
    uint8_t cmd[3] = {
        AHT20_CMD_INITIALIZE,
        AHT20_INIT_PARAM1,
        AHT20_INIT_PARAM2
    };
    
    esp_err_t ret = i2c_master_transmit(handle->dev_handle, cmd, sizeof(cmd), 
                                         AHT20_I2C_TIMEOUT_MS);
    
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd wysyłania komendy inicjalizacji: %s", esp_err_to_name(ret));
        return ret;
    }
    
    aht20_delay_ms(AHT20_INIT_DELAY_MS);
    
    ESP_LOGD(TAG, "Komenda inicjalizacji wysłana pomyślnie");
    return ESP_OK;
}

static esp_err_t aht20_check_and_initialize(aht20_handle_t *handle)
{
    uint8_t status;
    esp_err_t ret;
    
    ret = aht20_get_status(handle, &status);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można odczytać statusu czujnika");
        return ret;
    }
    
    ESP_LOGD(TAG, "Status czujnika: 0x%02X", status);
    
    if (!(status & AHT20_STATUS_CAL_MASK)) {
        ESP_LOGW(TAG, "Czujnik nie jest skalibrowany - wysyłanie komendy inicjalizacji");
        
        ret = aht20_send_init_command(handle);
        if (ret != ESP_OK) {
            return ret;
        }
        
        ret = aht20_get_status(handle, &status);
        if (ret != ESP_OK) {
            return ret;
        }
        
        if (!(status & AHT20_STATUS_CAL_MASK)) {
            ESP_LOGE(TAG, "Inicjalizacja nie powiodła się - brak kalibracji");
            return ESP_FAIL;
        }
    }
    
    ESP_LOGI(TAG, "Czujnik AHT20 zainicjalizowany i skalibrowany");
    return ESP_OK;
}

/**
 * @brief Parsuje surowe bajty odczytane z czujnika
 * 
 * Format danych (7 bajtów):
 * - Bajt 0: Status
 * - Bajt 1: Humidity[19:12]
 * - Bajt 2: Humidity[11:4]
 * - Bajt 3: Humidity[3:0] | Temperature[19:16]
 * - Bajt 4: Temperature[15:8]
 * - Bajt 5: Temperature[7:0]
 * - Bajt 6: CRC
 */
static void aht20_parse_raw_bytes(const uint8_t *raw_bytes, aht20_raw_data_t *raw_data)
{
    raw_data->status = raw_bytes[0];
    
    /* Wilgotność: 20 bitów z bajtów 1, 2 i górnych 4 bitów bajtu 3 */
    raw_data->raw_humidity = ((uint32_t)raw_bytes[1] << 12) |
                             ((uint32_t)raw_bytes[2] << 4) |
                             ((uint32_t)(raw_bytes[3] >> 4));
    
    /* Temperatura: 20 bitów z dolnych 4 bitów bajtu 3 i bajtów 4, 5 */
    raw_data->raw_temperature = ((uint32_t)(raw_bytes[3] & 0x0F) << 16) |
                                ((uint32_t)raw_bytes[4] << 8) |
                                ((uint32_t)raw_bytes[5]);
    
    raw_data->crc = raw_bytes[6];
}

/*===========================================================================*/
/*                      IMPLEMENTACJA FUNKCJI PUBLICZNYCH                    */
/*===========================================================================*/

aht20_config_t aht20_get_default_config(void)
{
    aht20_config_t config = {
        .i2c_port = -1,
        .sda_pin = GPIO_NUM_22,
        .scl_pin = GPIO_NUM_23,
        .i2c_freq_hz = 100000,
        .enable_internal_pullup = true
    };
    
    return config;
}

esp_err_t aht20_init(aht20_handle_t *handle, const aht20_config_t *config)
{
    if (handle == NULL || config == NULL) {
        ESP_LOGE(TAG, "Nieprawidłowe argumenty - handle lub config jest NULL");
        return ESP_ERR_INVALID_ARG;
    }
    
    memset(handle, 0, sizeof(aht20_handle_t));
    
    esp_err_t ret;
    
    /* Konfiguracja magistrali I2C */
    i2c_master_bus_config_t bus_config = {
        .i2c_port = config->i2c_port,
        .sda_io_num = config->sda_pin,
        .scl_io_num = config->scl_pin,
        .clk_source = I2C_CLK_SRC_DEFAULT,
        .glitch_ignore_cnt = 7,
        .flags.enable_internal_pullup = config->enable_internal_pullup
    };
    
    ret = i2c_new_master_bus(&bus_config, &handle->bus_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można utworzyć magistrali I2C: %s", esp_err_to_name(ret));
        return ret;
    }
    
    ESP_LOGD(TAG, "Magistrala I2C utworzona pomyślnie");
    
    /* Dodanie urządzenia AHT20 */
    i2c_device_config_t dev_config = {
        .dev_addr_length = I2C_ADDR_BIT_LEN_7,
        .device_address = AHT20_I2C_ADDRESS,
        .scl_speed_hz = config->i2c_freq_hz
    };
    
    ret = i2c_master_bus_add_device(handle->bus_handle, &dev_config, &handle->dev_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można dodać urządzenia AHT20: %s", esp_err_to_name(ret));
        i2c_del_master_bus(handle->bus_handle);
        return ret;
    }
    
    ESP_LOGD(TAG, "Urządzenie AHT20 dodane do magistrali");
    
    /* Oczekiwanie po włączeniu zasilania - zgodnie z dokumentacją 40ms */
    ESP_LOGD(TAG, "Oczekiwanie %d ms po włączeniu zasilania...", AHT20_POWER_ON_DELAY_MS);
    aht20_delay_ms(AHT20_POWER_ON_DELAY_MS);
    
    /* Sprawdzenie i inicjalizacja czujnika */
    ret = aht20_check_and_initialize(handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Inicjalizacja czujnika nie powiodła się");
        i2c_master_bus_rm_device(handle->dev_handle);
        i2c_del_master_bus(handle->bus_handle);
        return ret;
    }
    
    handle->is_initialized = true;
    
    ESP_LOGI(TAG, "Czujnik AHT20 gotowy do pracy");
    return ESP_OK;
}

esp_err_t aht20_deinit(aht20_handle_t *handle)
{
    if (handle == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    esp_err_t ret = ESP_OK;
    
    if (handle->dev_handle != NULL) {
        ret = i2c_master_bus_rm_device(handle->dev_handle);
        if (ret != ESP_OK) {
            ESP_LOGW(TAG, "Błąd usuwania urządzenia: %s", esp_err_to_name(ret));
        }
    }
    
    if (handle->bus_handle != NULL) {
        ret = i2c_del_master_bus(handle->bus_handle);
        if (ret != ESP_OK) {
            ESP_LOGW(TAG, "Błąd usuwania magistrali: %s", esp_err_to_name(ret));
        }
    }
    
    memset(handle, 0, sizeof(aht20_handle_t));
    
    ESP_LOGI(TAG, "Czujnik AHT20 zdeinicjalizowany");
    return ESP_OK;
}

esp_err_t aht20_get_status(aht20_handle_t *handle, uint8_t *status)
{
    if (handle == NULL || status == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    /*
     * Wysyłamy komendę 0x71 i odczytujemy 1 bajt statusu.
     * UWAGA: Tej funkcji NIE należy używać między wyzwoleniem pomiaru
     * a odczytem danych, bo zakłóci transmisję!
     */
    uint8_t cmd = AHT20_CMD_GET_STATUS;
    
    esp_err_t ret = i2c_master_transmit_receive(handle->dev_handle, 
                                                 &cmd, sizeof(cmd),
                                                 status, 1,
                                                 AHT20_I2C_TIMEOUT_MS);
    
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd odczytu statusu: %s", esp_err_to_name(ret));
    }
    
    return ret;
}

esp_err_t aht20_is_busy(aht20_handle_t *handle, bool *is_busy)
{
    if (handle == NULL || is_busy == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    uint8_t status;
    esp_err_t ret = aht20_get_status(handle, &status);
    
    if (ret == ESP_OK) {
        *is_busy = (status & AHT20_STATUS_BUSY_MASK) != 0;
    }
    
    return ret;
}

esp_err_t aht20_is_calibrated(aht20_handle_t *handle, bool *is_calibrated)
{
    if (handle == NULL || is_calibrated == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    uint8_t status;
    esp_err_t ret = aht20_get_status(handle, &status);
    
    if (ret == ESP_OK) {
        *is_calibrated = (status & AHT20_STATUS_CAL_MASK) != 0;
    }
    
    return ret;
}

esp_err_t aht20_trigger_measurement(aht20_handle_t *handle)
{
    if (handle == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    if (!handle->is_initialized) {
        ESP_LOGE(TAG, "Czujnik nie jest zainicjalizowany");
        return ESP_ERR_INVALID_STATE;
    }
    
    uint8_t cmd[3] = {
        AHT20_CMD_TRIGGER_MEASURE,
        AHT20_MEASURE_PARAM1,
        AHT20_MEASURE_PARAM2
    };
    
    esp_err_t ret = i2c_master_transmit(handle->dev_handle, cmd, sizeof(cmd),
                                         AHT20_I2C_TIMEOUT_MS);
    
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd wysyłania komendy pomiaru: %s", esp_err_to_name(ret));
    }
    
    return ret;
}

esp_err_t aht20_soft_reset(aht20_handle_t *handle)
{
    if (handle == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    uint8_t cmd = AHT20_CMD_SOFT_RESET;
    
    esp_err_t ret = i2c_master_transmit(handle->dev_handle, &cmd, sizeof(cmd),
                                         AHT20_I2C_TIMEOUT_MS);
    
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Błąd wysyłania komendy resetu: %s", esp_err_to_name(ret));
        return ret;
    }
    
    aht20_delay_ms(AHT20_SOFT_RESET_DELAY_MS);
    
    ESP_LOGI(TAG, "Miękki reset wykonany");
    return ESP_OK;
}

esp_err_t aht20_read_raw_data(aht20_handle_t *handle, aht20_raw_data_t *raw_data)
{
    if (handle == NULL || raw_data == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    if (!handle->is_initialized) {
        ESP_LOGE(TAG, "Czujnik nie jest zainicjalizowany");
        return ESP_ERR_INVALID_STATE;
    }
    
    esp_err_t ret;
    uint8_t data[7];
    int retry_count = 0;
    const int max_retries = 10;
    
    /* ========== KROK 1: Wyzwolenie pomiaru ========== */
    ret = aht20_trigger_measurement(handle);
    if (ret != ESP_OK) {
        return ret;
    }
    
    /* ========== KROK 2: Oczekiwanie na zakończenie pomiaru ========== */
    /*
     * Zgodnie z dokumentacją czekamy 80ms, a następnie odczytujemy dane.
     * Status (w tym bit Busy) jest w pierwszym bajcie odczytanych danych.
     * NIE wysyłamy komendy 0x71 - to zakłóciłoby odczyt!
     */
    aht20_delay_ms(AHT20_MEASURE_DELAY_MS);
    
    /* ========== KROK 3: Odczyt danych z weryfikacją statusu ========== */
    do {
        ret = i2c_master_receive(handle->dev_handle, data, sizeof(data),
                                  AHT20_I2C_TIMEOUT_MS);
        
        if (ret != ESP_OK) {
            ESP_LOGE(TAG, "Błąd odczytu danych: %s", esp_err_to_name(ret));
            return ret;
        }
        
        /* Sprawdzenie bitu Busy (Bit[7]) w bajcie statusu */
        if (data[0] & AHT20_STATUS_BUSY_MASK) {
            ESP_LOGD(TAG, "Czujnik zajęty (status: 0x%02X), oczekiwanie...", data[0]);
            aht20_delay_ms(10);
            retry_count++;
        } else {
            break;  /* Pomiar zakończony */
        }
    } while (retry_count < max_retries);
    
    if (data[0] & AHT20_STATUS_BUSY_MASK) {
        ESP_LOGE(TAG, "Przekroczono czas oczekiwania na pomiar");
        return ESP_ERR_TIMEOUT;
    }
    
    /* ========== KROK 4: Parsowanie danych ========== */
    aht20_parse_raw_bytes(data, raw_data);
    
    ESP_LOGD(TAG, "Odczytane bajty: %02X %02X %02X %02X %02X %02X %02X",
             data[0], data[1], data[2], data[3], data[4], data[5], data[6]);
    ESP_LOGD(TAG, "Surowe dane - Wilgotność: 0x%05lX, Temperatura: 0x%05lX, CRC: 0x%02X",
             (unsigned long)raw_data->raw_humidity, 
             (unsigned long)raw_data->raw_temperature,
             raw_data->crc);
    
    return ESP_OK;
}

esp_err_t aht20_read_data(aht20_handle_t *handle, aht20_data_t *data)
{
    if (handle == NULL || data == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    esp_err_t ret;
    uint8_t raw_bytes[7];
    int retry_count = 0;
    const int max_retries = 10;
    
    if (!handle->is_initialized) {
        ESP_LOGE(TAG, "Czujnik nie jest zainicjalizowany");
        return ESP_ERR_INVALID_STATE;
    }
    
    /* Wyzwolenie pomiaru */
    ret = aht20_trigger_measurement(handle);
    if (ret != ESP_OK) {
        return ret;
    }
    
    /* Oczekiwanie na pomiar */
    aht20_delay_ms(AHT20_MEASURE_DELAY_MS);
    
    /* Odczyt danych */
    do {
        ret = i2c_master_receive(handle->dev_handle, raw_bytes, sizeof(raw_bytes),
                                  AHT20_I2C_TIMEOUT_MS);
        
        if (ret != ESP_OK) {
            ESP_LOGE(TAG, "Błąd odczytu danych: %s", esp_err_to_name(ret));
            return ret;
        }
        
        if (raw_bytes[0] & AHT20_STATUS_BUSY_MASK) {
            ESP_LOGD(TAG, "Czujnik zajęty, oczekiwanie...");
            aht20_delay_ms(10);
            retry_count++;
        } else {
            break;
        }
    } while (retry_count < max_retries);
    
    if (raw_bytes[0] & AHT20_STATUS_BUSY_MASK) {
        ESP_LOGE(TAG, "Przekroczono czas oczekiwania na pomiar");
        return ESP_ERR_TIMEOUT;
    }
    
    /* Parsowanie danych */
    aht20_raw_data_t raw_data;
    aht20_parse_raw_bytes(raw_bytes, &raw_data);
    
    /* Przeliczenie na wartości fizyczne */
    data->temperature_celsius = aht20_convert_temperature(raw_data.raw_temperature);
    data->humidity_percent = aht20_convert_humidity(raw_data.raw_humidity);
    data->status = raw_data.status;
    
    /* Weryfikacja CRC */
    uint8_t calculated_crc = aht20_calculate_crc(raw_bytes, 6);
    data->crc_valid = (calculated_crc == raw_bytes[6]);
    
    if (!data->crc_valid) {
        ESP_LOGW(TAG, "CRC nieprawidłowe! Obliczone: 0x%02X, Odczytane: 0x%02X",
                 calculated_crc, raw_bytes[6]);
        ESP_LOGD(TAG, "Bajty do CRC: %02X %02X %02X %02X %02X %02X",
                 raw_bytes[0], raw_bytes[1], raw_bytes[2], 
                 raw_bytes[3], raw_bytes[4], raw_bytes[5]);
    }
    
    ESP_LOGD(TAG, "Temperatura: %.2f °C, Wilgotność: %.2f %%RH",
             data->temperature_celsius, data->humidity_percent);
    
    return ESP_OK;
}

esp_err_t aht20_read_temperature(aht20_handle_t *handle, float *temperature)
{
    if (handle == NULL || temperature == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    aht20_data_t data;
    esp_err_t ret = aht20_read_data(handle, &data);
    
    if (ret == ESP_OK) {
        *temperature = data.temperature_celsius;
    }
    
    return ret;
}

esp_err_t aht20_read_humidity(aht20_handle_t *handle, float *humidity)
{
    if (handle == NULL || humidity == NULL) {
        return ESP_ERR_INVALID_ARG;
    }
    
    aht20_data_t data;
    esp_err_t ret = aht20_read_data(handle, &data);
    
    if (ret == ESP_OK) {
        *humidity = data.humidity_percent;
    }
    
    return ret;
}

/*===========================================================================*/
/*                  IMPLEMENTACJA FUNKCJI POMOCNICZYCH                       */
/*===========================================================================*/

float aht20_convert_temperature(uint32_t raw_temperature)
{
    /* T[°C] = (S_T / 2^20) * 200 - 50 */
    return ((float)raw_temperature / 1048576.0f) * 200.0f - 50.0f;
}

float aht20_convert_humidity(uint32_t raw_humidity)
{
    /* RH[%] = (S_RH / 2^20) * 100 */
    return ((float)raw_humidity / 1048576.0f) * 100.0f;
}

uint8_t aht20_calculate_crc(const uint8_t *data, size_t length)
{
    /*
     * CRC8 zgodnie z dokumentacją AHT20:
     * Wielomian: CRC[7:0] = 1 + x^4 + x^5 + x^8 = 0x31
     * Wartość początkowa: 0xFF
     */
    uint8_t crc = AHT20_CRC_INIT;
    
    for (size_t i = 0; i < length; i++) {
        crc ^= data[i];
        
        for (uint8_t bit = 0; bit < 8; bit++) {
            if (crc & 0x80) {
                crc = (crc << 1) ^ AHT20_CRC_POLYNOMIAL;
            } else {
                crc <<= 1;
            }
        }
    }
    
    return crc;
}

bool aht20_verify_crc(const uint8_t *data)
{
    if (data == NULL) {
        return false;
    }
    
    uint8_t calculated_crc = aht20_calculate_crc(data, 6);
    return (calculated_crc == data[6]);
}