/**
 * @file platform.c
 * @brief Warstwa HAL (Hardware Abstraction Layer) dla VL53L7CX na ESP-IDF
 *
 * Implementacja funkcji platformowych wymaganych przez oficjalny sterownik
 * ST VL53L7CX ULD (Ultra Lite Driver).
 *
 * Dostosowane do ESP-IDF v5.5.1 z użyciem nowego API I2C Master Driver.
 *
 * @author Maciej
 * @date 2026-01-14
 */

#include "platform.h"
#include "esp_log.h"
#include "driver/i2c_master.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "esp_task_wdt.h"
#include <string.h>

static const char *TAG = "VL53L7CX_PLATFORM";

/*===========================================================================*/
/*                         KONFIGURACJA I2C                                  */
/*===========================================================================*/

/* Piny I2C - muszą być zgodne z sensor_manager.h */
#define VL53L7CX_I2C_SDA_PIN        GPIO_NUM_21
#define VL53L7CX_I2C_SCL_PIN        GPIO_NUM_22
#define VL53L7CX_I2C_FREQ_HZ        400000  // 400 kHz (Fast Mode)
#define VL53L7CX_I2C_TIMEOUT_MS     1000

/* Statyczne uchwyty I2C (współdzielone z sensor_manager) */
static i2c_master_bus_handle_t s_i2c_bus_handle = NULL;
static i2c_master_dev_handle_t s_vl53l7cx_dev_handle = NULL;

/*===========================================================================*/
/*                    FUNKCJE INICJALIZACJI (OPCJONALNE)                     */
/*===========================================================================*/

/**
 * @brief Ustawienie współdzielonego uchwytu magistrali I2C
 *
 * Ta funkcja pozwala użyć magistrali I2C utworzonej przez sensor_manager
 * (współdzielonej z AHT20) zamiast tworzyć nową.
 *
 * @param bus_handle Uchwyt magistrali I2C z sensor_manager
 * @param device_address Adres I2C czujnika VL53L7CX (0x29)
 * @return 0 jeśli OK, 255 jeśli błąd
 */
uint8_t vl53l7cx_set_i2c_bus(void *bus_handle, uint16_t device_address)
{
    if (bus_handle == NULL) {
        ESP_LOGE(TAG, "Nieprawidłowy uchwyt magistrali I2C");
        return 255;
    }

    s_i2c_bus_handle = (i2c_master_bus_handle_t)bus_handle;

    /* Dodanie urządzenia VL53L7CX do współdzielonej magistrali */
    i2c_device_config_t dev_config = {
        .dev_addr_length = I2C_ADDR_BIT_LEN_7,
        .device_address = device_address,
        .scl_speed_hz = VL53L7CX_I2C_FREQ_HZ
    };

    esp_err_t ret = i2c_master_bus_add_device(s_i2c_bus_handle, &dev_config, &s_vl53l7cx_dev_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można dodać urządzenia VL53L7CX do magistrali: %s", esp_err_to_name(ret));
        s_i2c_bus_handle = NULL;
        return 255;
    }

    ESP_LOGI(TAG, "VL53L7CX dodany do współdzielonej magistrali I2C (addr: 0x%02X)", device_address);
    return 0;
}

/**
 * @brief Inicjalizacja magistrali I2C dla VL53L7CX
 *
 * UWAGA: Ta funkcja NIE jest wymagana przez ULD driver!
 * Jest to pomocnicza funkcja do inicjalizacji I2C przed użyciem czujnika.
 * W sensor_manager.c ta magistrala jest współdzielona z AHT20.
 */
esp_err_t vl53l7cx_platform_init(VL53L7CX_Platform *p_platform)
{
    if (s_i2c_bus_handle != NULL) {
        ESP_LOGW(TAG, "Magistrala I2C już zainicjalizowana");
        return ESP_OK;
    }

    /* Konfiguracja magistrali I2C */
    i2c_master_bus_config_t bus_config = {
        .i2c_port = -1,  // Auto-select
        .sda_io_num = VL53L7CX_I2C_SDA_PIN,
        .scl_io_num = VL53L7CX_I2C_SCL_PIN,
        .clk_source = I2C_CLK_SRC_DEFAULT,
        .glitch_ignore_cnt = 7,
        .flags.enable_internal_pullup = true
    };

    esp_err_t ret = i2c_new_master_bus(&bus_config, &s_i2c_bus_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można utworzyć magistrali I2C: %s", esp_err_to_name(ret));
        return ret;
    }

    /* Dodanie urządzenia VL53L7CX */
    i2c_device_config_t dev_config = {
        .dev_addr_length = I2C_ADDR_BIT_LEN_7,
        .device_address = p_platform->address,
        .scl_speed_hz = VL53L7CX_I2C_FREQ_HZ
    };

    ret = i2c_master_bus_add_device(s_i2c_bus_handle, &dev_config, &s_vl53l7cx_dev_handle);
    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "Nie można dodać urządzenia VL53L7CX: %s", esp_err_to_name(ret));
        i2c_del_master_bus(s_i2c_bus_handle);
        s_i2c_bus_handle = NULL;
        return ret;
    }

    ESP_LOGI(TAG, "Platform I2C zainicjalizowany (addr: 0x%02X, freq: %d Hz)",
             p_platform->address, VL53L7CX_I2C_FREQ_HZ);

    return ESP_OK;
}

/**
 * @brief Deinicjalizacja platformy
 */
esp_err_t vl53l7cx_platform_deinit(void)
{
    if (s_vl53l7cx_dev_handle != NULL) {
        i2c_master_bus_rm_device(s_vl53l7cx_dev_handle);
        s_vl53l7cx_dev_handle = NULL;
    }

    if (s_i2c_bus_handle != NULL) {
        i2c_del_master_bus(s_i2c_bus_handle);
        s_i2c_bus_handle = NULL;
    }

    ESP_LOGI(TAG, "Platform zdeinicjalizowany");
    return ESP_OK;
}

/*===========================================================================*/
/*            WYMAGANE FUNKCJE DLA VL53L7CX ULD DRIVER                       */
/*===========================================================================*/

/**
 * @brief Odczyt pojedynczego bajtu z rejestru VL53L7CX
 *
 * @param p_platform Wskaźnik na strukturę platformy
 * @param RegisterAdress Adres rejestru (16-bit)
 * @param p_value Wskaźnik na odczytaną wartość
 * @return 0 jeśli OK, inaczej kod błędu
 */
uint8_t VL53L7CX_RdByte(VL53L7CX_Platform *p_platform,
                        uint16_t RegisterAdress,
                        uint8_t *p_value)
{
    if (s_vl53l7cx_dev_handle == NULL) {
        ESP_LOGE(TAG, "Urządzenie I2C nie zainicjalizowane");
        return 255;
    }

    /* VL53L7CX używa 16-bitowych adresów rejestrów (Big Endian) */
    uint8_t reg_addr[2];
    reg_addr[0] = (RegisterAdress >> 8) & 0xFF;  // MSB
    reg_addr[1] = RegisterAdress & 0xFF;         // LSB

    esp_err_t ret = i2c_master_transmit_receive(s_vl53l7cx_dev_handle,
                                                reg_addr, sizeof(reg_addr),
                                                p_value, 1,
                                                VL53L7CX_I2C_TIMEOUT_MS);

    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "I2C RdByte błąd: reg=0x%04X, err=%s",
                 RegisterAdress, esp_err_to_name(ret));
        return 255;
    }

    return 0;  // Sukces
}

/**
 * @brief Zapis pojedynczego bajtu do rejestru VL53L7CX
 *
 * @param p_platform Wskaźnik na strukturę platformy
 * @param RegisterAdress Adres rejestru (16-bit)
 * @param value Wartość do zapisu
 * @return 0 jeśli OK, inaczej kod błędu
 */
uint8_t VL53L7CX_WrByte(VL53L7CX_Platform *p_platform,
                        uint16_t RegisterAdress,
                        uint8_t value)
{
    if (s_vl53l7cx_dev_handle == NULL) {
        ESP_LOGE(TAG, "Urządzenie I2C nie zainicjalizowane");
        return 255;
    }

    /* Przygotowanie bufora: adres (2 bajty) + wartość (1 bajt) */
    uint8_t buffer[3];
    buffer[0] = (RegisterAdress >> 8) & 0xFF;  // MSB adresu
    buffer[1] = RegisterAdress & 0xFF;         // LSB adresu
    buffer[2] = value;

    esp_err_t ret = i2c_master_transmit(s_vl53l7cx_dev_handle,
                                       buffer, sizeof(buffer),
                                       VL53L7CX_I2C_TIMEOUT_MS);

    if (ret != ESP_OK) {
        ESP_LOGE(TAG, "I2C WrByte błąd: reg=0x%04X, val=0x%02X, err=%s",
                 RegisterAdress, value, esp_err_to_name(ret));
        return 255;
    }

    return 0;  // Sukces
}

/**
 * @brief Odczyt wielu bajtów z VL53L7CX
 *
 * @param p_platform Wskaźnik na strukturę platformy
 * @param RegisterAdress Adres początkowy
 * @param p_values Bufor na odczytane dane
 * @param size Liczba bajtów do odczytu
 * @return 0 jeśli OK, inaczej kod błędu
 */
uint8_t VL53L7CX_RdMulti(VL53L7CX_Platform *p_platform,
                         uint16_t RegisterAdress,
                         uint8_t *p_values,
                         uint32_t size)
{
    if (s_vl53l7cx_dev_handle == NULL) {
        ESP_LOGE(TAG, "Urządzenie I2C nie zainicjalizowane");
        return 255;
    }

    if (size == 0 || p_values == NULL) {
        ESP_LOGE(TAG, "Nieprawidłowe parametry RdMulti");
        return 255;
    }

    /* Adres rejestru (Big Endian) */
    uint8_t reg_addr[2];
    reg_addr[0] = (RegisterAdress >> 8) & 0xFF;
    reg_addr[1] = RegisterAdress & 0xFF;

    /* VL53L7CX może wymagać odczytu dużych bloków danych (do kilku KB)
     * ESP-IDF I2C ma limit pojedynczej transakcji, więc dzielimy na części */
    const uint32_t MAX_I2C_TRANSFER = 256;  // Bezpieczny limit
    uint32_t bytes_read = 0;

    while (bytes_read < size) {
        uint32_t chunk_size = (size - bytes_read > MAX_I2C_TRANSFER) ?
                              MAX_I2C_TRANSFER : (size - bytes_read);

        esp_err_t ret;

        if (bytes_read == 0) {
            /* Pierwszy odczyt: wysyłamy adres i odczytujemy */
            ret = i2c_master_transmit_receive(s_vl53l7cx_dev_handle,
                                             reg_addr, sizeof(reg_addr),
                                             p_values, chunk_size,
                                             VL53L7CX_I2C_TIMEOUT_MS);
        } else {
            /* Kolejne odczyty: kontynuacja (repeated start nie jest potrzebny,
             * VL53L7CX auto-inkrementuje adres) */
            ret = i2c_master_receive(s_vl53l7cx_dev_handle,
                                    p_values + bytes_read, chunk_size,
                                    VL53L7CX_I2C_TIMEOUT_MS);
        }

        if (ret != ESP_OK) {
            ESP_LOGE(TAG, "I2C RdMulti błąd: reg=0x%04X, size=%lu, offset=%lu, err=%s",
                     RegisterAdress, (unsigned long)size, (unsigned long)bytes_read,
                     esp_err_to_name(ret));
            return 255;
        }

        bytes_read += chunk_size;
    }

    ESP_LOGD(TAG, "RdMulti OK: reg=0x%04X, size=%lu", RegisterAdress, (unsigned long)size);
    return 0;  // Sukces
}

/**
 * @brief Zapis wielu bajtów do VL53L7CX
 *
 * @param p_platform Wskaźnik na strukturę platformy
 * @param RegisterAdress Adres początkowy
 * @param p_values Dane do zapisu
 * @param size Liczba bajtów do zapisu
 * @return 0 jeśli OK, inaczej kod błędu
 */
uint8_t VL53L7CX_WrMulti(VL53L7CX_Platform *p_platform,
                         uint16_t RegisterAdress,
                         uint8_t *p_values,
                         uint32_t size)
{
    if (s_vl53l7cx_dev_handle == NULL) {
        ESP_LOGE(TAG, "Urządzenie I2C nie zainicjalizowane");
        return 255;
    }

    if (size == 0 || p_values == NULL) {
        ESP_LOGE(TAG, "Nieprawidłowe parametry WrMulti");
        return 255;
    }

    /* VL53L7CX może wymagać zapisu dużych bloków (firmware ~90 KB!)
     * Dzielimy na mniejsze chunki */
    const uint32_t MAX_I2C_TRANSFER = 254;  // 256 - 2 (adres)
    uint32_t bytes_written = 0;

    while (bytes_written < size) {
        uint32_t chunk_size = (size - bytes_written > MAX_I2C_TRANSFER) ?
                              MAX_I2C_TRANSFER : (size - bytes_written);

        /* Bufor: adres (2B) + dane (chunk_size) */
        uint8_t *buffer = (uint8_t *)malloc(2 + chunk_size);
        if (buffer == NULL) {
            ESP_LOGE(TAG, "Brak pamięci dla bufora I2C");
            return 255;
        }

        /* Adres rejestru */
        uint16_t current_addr = RegisterAdress + bytes_written;
        buffer[0] = (current_addr >> 8) & 0xFF;
        buffer[1] = current_addr & 0xFF;

        /* Skopiowanie danych */
        memcpy(buffer + 2, p_values + bytes_written, chunk_size);

        esp_err_t ret = i2c_master_transmit(s_vl53l7cx_dev_handle,
                                           buffer, 2 + chunk_size,
                                           VL53L7CX_I2C_TIMEOUT_MS);

        free(buffer);

        if (ret != ESP_OK) {
            ESP_LOGE(TAG, "I2C WrMulti błąd: reg=0x%04X, size=%lu, offset=%lu, err=%s",
                     RegisterAdress, (unsigned long)size, (unsigned long)bytes_written,
                     esp_err_to_name(ret));
            return 255;
        }

        bytes_written += chunk_size;

        /* Krótka przerwa co kilka KB (ułatwienie dla czujnika) */
        if (bytes_written % 1024 == 0) {
            vTaskDelay(pdMS_TO_TICKS(1));
        }
    }

    ESP_LOGD(TAG, "WrMulti OK: reg=0x%04X, size=%lu", RegisterAdress, (unsigned long)size);
    return 0;  // Sukces
}

/**
 * @brief Reset sprzętowy czujnika VL53L7CX (opcjonalny)
 *
 * @param p_platform Wskaźnik na strukturę platformy
 * @return 0 jeśli OK
 */
uint8_t VL53L7CX_Reset_Sensor(VL53L7CX_Platform *p_platform)
{
    ESP_LOGI(TAG, "Hardware reset czujnika");

    /* Reset przez pin LPn jest obsługiwany w sensor_manager.c
     * (funkcja sensors_wake_up_tof / sensors_shutdown).
     *
     * Tutaj moglibyśmy dodać dodatkową logikę, ale na razie
     * zostawiamy pustą implementację, zgodnie z ULD driver template. */

    return 0;  // Sukces
}

/**
 * @brief Swap bajtów w buforze (konwersja endianness)
 *
 * Funkcja wymagana przez ULD driver do konwersji danych między
 * reprezentacją little-endian (ESP32) a formatem firmware'u VL53L7CX.
 *
 * @param buffer Bufor do swap'u
 * @param size Rozmiar bufora (musi być wielokrotnością 4)
 */
void VL53L7CX_SwapBuffer(uint8_t *buffer, uint16_t size)
{
    /* Implementacja zgodna z ULD driver template */
    uint32_t tmp;

    for (uint16_t i = 0; i < size; i += 4) {
        tmp = (buffer[i] << 24) |
              (buffer[i + 1] << 16) |
              (buffer[i + 2] << 8) |
              buffer[i + 3];

        memcpy(&buffer[i], &tmp, 4);
    }
}

/**
 * @brief Oczekiwanie (delay) w milisekundach
 *
 * @param p_platform Wskaźnik na strukturę platformy (nieużywany)
 * @param TimeMs Czas oczekiwania w ms
 * @return 0 jeśli OK
 */
uint8_t VL53L7CX_WaitMs(VL53L7CX_Platform *p_platform, uint32_t TimeMs)
{
    /* Reset watchdog podczas długich operacji inicjalizacji */
    esp_task_wdt_reset();

    vTaskDelay(pdMS_TO_TICKS(TimeMs));
    return 0;  // Sukces
}
