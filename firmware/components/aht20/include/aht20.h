/**
 * @file aht20.h
 * @brief Biblioteka do obsługi czujnika temperatury i wilgotności AHT20
 * 
 * Implementacja własna oparta na dokumentacji AHT20 Product Manual V1.1
 * Używa ESP-IDF I2C Master Driver
 */

#ifndef AHT20_H
#define AHT20_H

#include <stdint.h>
#include <stdbool.h>
#include "esp_err.h"
#include "driver/i2c_master.h"

/*===========================================================================*/
/*                              STAŁE I DEFINICJE                            */
/*===========================================================================*/

/**
 * @brief Adres I2C czujnika AHT20 (7-bitowy)
 * 
 * Zgodnie z dokumentacją, AHT20 ma stały adres 0x38.
 * W komunikacji I2C ten adres jest przesuwany w lewo i dodawany jest bit R/W.
 */
#define AHT20_I2C_ADDRESS           0x38

/**
 * @brief Komendy I2C dla AHT20
 * 
 * Komendy wysyłane do czujnika w celu sterowania jego pracą.
 */
#define AHT20_CMD_INITIALIZE        0xBE    // Komenda inicjalizacji
#define AHT20_CMD_TRIGGER_MEASURE   0xAC    // Komenda wyzwolenia pomiaru
#define AHT20_CMD_SOFT_RESET        0xBA    // Komenda miękkiego resetu
#define AHT20_CMD_GET_STATUS        0x71    // Komenda odczytu statusu

/**
 * @brief Parametry dla komend AHT20
 */
#define AHT20_INIT_PARAM1           0x08    // Pierwszy parametr inicjalizacji
#define AHT20_INIT_PARAM2           0x00    // Drugi parametr inicjalizacji
#define AHT20_MEASURE_PARAM1        0x33    // Pierwszy parametr pomiaru
#define AHT20_MEASURE_PARAM2        0x00    // Drugi parametr pomiaru

/**
 * @brief Maski bitowe dla rejestru statusu
 * 
 * Bit[7] - Busy: 1 = zajęty pomiarem, 0 = wolny (stan uśpienia)
 * Bit[3] - CAL Enable: 1 = skalibrowany, 0 = nieskalibrowany
 */
#define AHT20_STATUS_BUSY_MASK      0x80    // Maska bitu zajętości (bit 7)
#define AHT20_STATUS_CAL_MASK       0x08    // Maska bitu kalibracji (bit 3)

/**
 * @brief Czasy oczekiwania (w milisekundach)
 * 
 * Wartości zgodne z dokumentacją AHT20.
 */
#define AHT20_POWER_ON_DELAY_MS     40      // Czas po włączeniu zasilania
#define AHT20_INIT_DELAY_MS         10      // Czas po inicjalizacji
#define AHT20_MEASURE_DELAY_MS      80      // Czas pomiaru
#define AHT20_SOFT_RESET_DELAY_MS   20      // Czas miękkiego resetu

/**
 * @brief Wielomian CRC8 dla AHT20
 * 
 * CRC[7:0] = 1 + x^4 + x^5 + x^8
 * W postaci binarnej: 0x31 (bez najstarszego bitu)
 */
#define AHT20_CRC_POLYNOMIAL        0x31
#define AHT20_CRC_INIT              0xFF    // Wartość początkowa CRC

/*===========================================================================*/
/*                           STRUKTURY I TYPY DANYCH                         */
/*===========================================================================*/

/**
 * @brief Struktura konfiguracji czujnika AHT20
 * 
 * Zawiera wszystkie parametry potrzebne do inicjalizacji komunikacji I2C.
 */
typedef struct {
    i2c_port_num_t i2c_port;        /**< Numer portu I2C (-1 dla auto) */
    gpio_num_t sda_pin;              /**< Numer pinu GPIO dla SDA */
    gpio_num_t scl_pin;              /**< Numer pinu GPIO dla SCL */
    uint32_t i2c_freq_hz;            /**< Częstotliwość zegara I2C w Hz */
    bool enable_internal_pullup;     /**< Włącz wewnętrzne rezystory pull-up */
} aht20_config_t;

/**
 * @brief Struktura przechowująca uchwyt do czujnika AHT20
 * 
 * Zawiera uchwyty do magistrali I2C i urządzenia,
 * oraz flagę informującą o stanie inicjalizacji.
 */
typedef struct {
    i2c_master_bus_handle_t bus_handle;     /**< Uchwyt magistrali I2C */
    i2c_master_dev_handle_t dev_handle;     /**< Uchwyt urządzenia I2C */
    bool is_initialized;                     /**< Flaga inicjalizacji */
} aht20_handle_t;

/**
 * @brief Struktura przechowująca dane pomiarowe
 * 
 * Zawiera odczytane wartości temperatury i wilgotności
 * wraz z surową wartością statusu.
 */
typedef struct {
    float temperature_celsius;      /**< Temperatura w stopniach Celsjusza */
    float humidity_percent;         /**< Wilgotność względna w procentach */
    uint8_t status;                 /**< Surowa wartość rejestru statusu */
    bool crc_valid;                 /**< Flaga poprawności CRC (jeśli sprawdzane) */
} aht20_data_t;

/**
 * @brief Surowe dane odczytane z czujnika
 * 
 * Struktura pomocnicza do przechowywania nieprzeliczonych danych.
 */
typedef struct {
    uint32_t raw_humidity;          /**< Surowa wartość wilgotności (20 bitów) */
    uint32_t raw_temperature;       /**< Surowa wartość temperatury (20 bitów) */
    uint8_t status;                 /**< Bajt statusu */
    uint8_t crc;                    /**< Bajt CRC (jeśli odczytany) */
} aht20_raw_data_t;

/*===========================================================================*/
/*                           FUNKCJE PUBLICZNE API                           */
/*===========================================================================*/

/**
 * @brief Tworzy domyślną konfigurację dla AHT20
 * 
 * Funkcja pomocnicza zwracająca strukturę konfiguracji z domyślnymi
 * wartościami odpowiednimi dla Seeed XIAO ESP32-C6.
 * 
 * @return Struktura konfiguracji z domyślnymi wartościami
 * 
 * @note Domyślne piny GPIO:
 *       - SDA: GPIO 22 (pin D4 na XIAO ESP32-C6)
 *       - SCL: GPIO 23 (pin D5 na XIAO ESP32-C6)
 *       - Częstotliwość: 100 kHz (Standard Mode)
 */
aht20_config_t aht20_get_default_config(void);

/**
 * @brief Inicjalizuje czujnik AHT20
 * 
 * Funkcja wykonuje następujące kroki:
 * 1. Konfiguruje magistralę I2C jako master
 * 2. Dodaje urządzenie AHT20 do magistrali
 * 3. Czeka wymagany czas po włączeniu zasilania (40ms)
 * 4. Sprawdza status kalibracji i inicjalizuje czujnik jeśli potrzeba
 * 
 * @param[out] handle Wskaźnik na uchwyt czujnika (zostanie wypełniony)
 * @param[in] config Wskaźnik na strukturę konfiguracji
 * 
 * @return
 *     - ESP_OK: Inicjalizacja zakończona sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowe argumenty
 *     - ESP_ERR_NO_MEM: Brak pamięci
 *     - ESP_FAIL: Błąd komunikacji I2C lub inicjalizacji czujnika
 */
esp_err_t aht20_init(aht20_handle_t *handle, const aht20_config_t *config);

/**
 * @brief Deinicjalizuje czujnik AHT20
 * 
 * Zwalnia zasoby zajęte przez magistralę I2C i urządzenie.
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * 
 * @return
 *     - ESP_OK: Deinicjalizacja zakończona sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowy uchwyt
 */
esp_err_t aht20_deinit(aht20_handle_t *handle);

/**
 * @brief Wykonuje pomiar temperatury i wilgotności
 * 
 * Funkcja wykonuje pełny cykl pomiaru:
 * 1. Wysyła komendę wyzwolenia pomiaru (0xAC)
 * 2. Czeka na zakończenie pomiaru (max 80ms)
 * 3. Odczytuje 6 bajtów danych + opcjonalnie CRC
 * 4. Przelicza surowe dane na wartości fizyczne
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * @param[out] data Wskaźnik na strukturę, która zostanie wypełniona danymi
 * 
 * @return
 *     - ESP_OK: Pomiar zakończony sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowe argumenty
 *     - ESP_ERR_INVALID_STATE: Czujnik nie jest zainicjalizowany
 *     - ESP_ERR_TIMEOUT: Przekroczono czas oczekiwania na pomiar
 *     - ESP_FAIL: Błąd komunikacji I2C
 */
esp_err_t aht20_read_data(aht20_handle_t *handle, aht20_data_t *data);

/**
 * @brief Wykonuje pomiar i zwraca surowe dane
 * 
 * Podobne do aht20_read_data(), ale zwraca surowe wartości
 * bez przeliczania na jednostki fizyczne.
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * @param[out] raw_data Wskaźnik na strukturę surowych danych
 * 
 * @return
 *     - ESP_OK: Pomiar zakończony sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowe argumenty
 *     - ESP_ERR_INVALID_STATE: Czujnik nie jest zainicjalizowany
 *     - ESP_ERR_TIMEOUT: Przekroczono czas oczekiwania
 *     - ESP_FAIL: Błąd komunikacji I2C
 */
esp_err_t aht20_read_raw_data(aht20_handle_t *handle, aht20_raw_data_t *raw_data);

/**
 * @brief Odczytuje tylko temperaturę
 * 
 * Funkcja pomocnicza wykonująca pomiar i zwracająca tylko temperaturę.
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * @param[out] temperature Wskaźnik na zmienną, do której zostanie zapisana temperatura
 * 
 * @return
 *     - ESP_OK: Pomiar zakończony sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowe argumenty
 *     - ESP_FAIL: Błąd pomiaru
 */
esp_err_t aht20_read_temperature(aht20_handle_t *handle, float *temperature);

/**
 * @brief Odczytuje tylko wilgotność
 * 
 * Funkcja pomocnicza wykonująca pomiar i zwracająca tylko wilgotność.
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * @param[out] humidity Wskaźnik na zmienną, do której zostanie zapisana wilgotność
 * 
 * @return
 *     - ESP_OK: Pomiar zakończony sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowe argumenty
 *     - ESP_FAIL: Błąd pomiaru
 */
esp_err_t aht20_read_humidity(aht20_handle_t *handle, float *humidity);

/**
 * @brief Odczytuje bajt statusu czujnika
 * 
 * Pozwala sprawdzić stan czujnika (zajętość, kalibracja) bez
 * wykonywania pełnego pomiaru.
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * @param[out] status Wskaźnik na zmienną, do której zostanie zapisany status
 * 
 * @return
 *     - ESP_OK: Odczyt zakończony sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowe argumenty
 *     - ESP_FAIL: Błąd komunikacji I2C
 */
esp_err_t aht20_get_status(aht20_handle_t *handle, uint8_t *status);

/**
 * @brief Sprawdza czy czujnik jest zajęty pomiarem
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * @param[out] is_busy Wskaźnik na zmienną logiczną (true = zajęty)
 * 
 * @return
 *     - ESP_OK: Sprawdzenie zakończone sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowe argumenty
 *     - ESP_FAIL: Błąd komunikacji I2C
 */
esp_err_t aht20_is_busy(aht20_handle_t *handle, bool *is_busy);

/**
 * @brief Sprawdza czy czujnik jest skalibrowany
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * @param[out] is_calibrated Wskaźnik na zmienną logiczną (true = skalibrowany)
 * 
 * @return
 *     - ESP_OK: Sprawdzenie zakończone sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowe argumenty
 *     - ESP_FAIL: Błąd komunikacji I2C
 */
esp_err_t aht20_is_calibrated(aht20_handle_t *handle, bool *is_calibrated);

/**
 * @brief Wykonuje miękki reset czujnika
 * 
 * Reset przywraca czujnik do stanu domyślnego bez wyłączania zasilania.
 * Po resecie należy odczekać max 20ms.
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * 
 * @return
 *     - ESP_OK: Reset zakończony sukcesem
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowy uchwyt
 *     - ESP_FAIL: Błąd komunikacji I2C
 */
esp_err_t aht20_soft_reset(aht20_handle_t *handle);

/**
 * @brief Wyzwala pomiar bez odczytu danych
 * 
 * Przydatne gdy chcemy wyzwolić pomiar i odczytać dane później.
 * 
 * @param[in] handle Wskaźnik na uchwyt czujnika
 * 
 * @return
 *     - ESP_OK: Komenda wysłana pomyślnie
 *     - ESP_ERR_INVALID_ARG: Nieprawidłowy uchwyt
 *     - ESP_FAIL: Błąd komunikacji I2C
 */
esp_err_t aht20_trigger_measurement(aht20_handle_t *handle);

/*===========================================================================*/
/*                          FUNKCJE POMOCNICZE                               */
/*===========================================================================*/

/**
 * @brief Przelicza surową wartość na temperaturę w °C
 * 
 * Wzór: T[°C] = (S_T / 2^20) * 200 - 50
 * 
 * @param[in] raw_temperature Surowa wartość temperatury (20 bitów)
 * 
 * @return Temperatura w stopniach Celsjusza
 */
float aht20_convert_temperature(uint32_t raw_temperature);

/**
 * @brief Przelicza surową wartość na wilgotność w %RH
 * 
 * Wzór: RH[%] = (S_RH / 2^20) * 100%
 * 
 * @param[in] raw_humidity Surowa wartość wilgotności (20 bitów)
 * 
 * @return Wilgotność względna w procentach
 */
float aht20_convert_humidity(uint32_t raw_humidity);

/**
 * @brief Oblicza CRC8 dla danych
 * 
 * Używa wielomianu CRC8: 1 + x^4 + x^5 + x^8
 * Wartość początkowa: 0xFF
 * 
 * @param[in] data Wskaźnik na dane do obliczenia CRC
 * @param[in] length Długość danych w bajtach
 * 
 * @return Obliczona wartość CRC8
 */
uint8_t aht20_calculate_crc(const uint8_t *data, size_t length);

/**
 * @brief Sprawdza poprawność CRC odczytanych danych
 * 
 * @param[in] data Wskaźnik na dane (6 bajtów + 1 bajt CRC)
 * 
 * @return
 *     - true: CRC poprawne
 *     - false: CRC błędne
 */
bool aht20_verify_crc(const uint8_t *data);

#endif /* AHT20_H */