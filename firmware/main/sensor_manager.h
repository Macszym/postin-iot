/**
 * @file sensor_manager.h
 * @brief Moduł zarządzania czujnikami dla Inteligentnej Skrzynki na Listy
 *
 * Odpowiedzialność:
 * - Inicjalizacja magistrali I2C
 * - Obsługa czujnika AHT20 (temperatura, wilgotność)
 * - Obsługa czujnika VL53L7CX (ToF - detekcja listu)
 * - Obsługa ADC (pomiar napięcia baterii)
 * - Zarządzanie zasilaniem czujników (pin LPn dla VL53L7CX)
 *
 * @author Maciej
 * @date 2026-01-14
 */

#ifndef SENSOR_MANAGER_H
#define SENSOR_MANAGER_H

#include <stdint.h>
#include <stdbool.h>
#include "esp_err.h"

/*===========================================================================*/
/*                              KONFIGURACJA                                 */
/*===========================================================================*/

/* Konfiguracja pinów I2C - Seeed XIAO ESP32-C6 */
#define SENSORS_I2C_SDA_PIN             GPIO_NUM_22    // D4
#define SENSORS_I2C_SCL_PIN             GPIO_NUM_23    // D5

/* Konfiguracja pinów GPIO */
#define SENSORS_VL53L7CX_LPN_PIN        GPIO_NUM_1     // D2 - Enable VL53L7CX
#define SENSORS_BATTERY_ADC_PIN         GPIO_NUM_2     // D1 - ADC dla baterii
#define SENSORS_WAKEUP_PIN              GPIO_NUM_0     // D0 - Krańcówka (Wakeup) - jedyny RTC GPIO dostępny na XIAO

/* Uwaga: AHT20 zasilany bezpośrednio z 3.3V (pobór w dormant mode: 0.25 μA max) */

/* Parametry czujnika VL53L7CX */
#define SENSORS_VL53L7CX_I2C_ADDR       0x29           // Domyślny adres VL53L7CX
#define SENSORS_MAIL_THRESHOLD_MIN_MM   10             // Minimalny próg detekcji listu [mm] (1cm)
#define SENSORS_MAIL_THRESHOLD_MAX_MM   40             // Maksymalny próg detekcji listu [mm] (4cm)
#define SENSORS_VL53L7CX_ZONES          64             // 8x8 stref (można zmienić na 16 dla 4x4)

/* Parametry ADC */
#define SENSORS_BATTERY_DIVIDER         2.0f           // Dzielnik napięcia 1/2
#define SENSORS_BATTERY_CORRECTION      0.635f         // Współczynnik korekcyjny kalibracji (zmierzone empirycznie)
#define SENSORS_BATTERY_ATTEN           ADC_ATTEN_DB_12 // Zakres 0-3.3V
#define SENSORS_BATTERY_SAMPLES         10             // Liczba próbek do uśrednienia

/* Timeout'y */
#define SENSORS_I2C_TIMEOUT_MS          1000
#define SENSORS_VL53L7CX_INIT_TIMEOUT_MS 5000
#define SENSORS_VL53L7CX_READ_TIMEOUT_MS 2000

/*===========================================================================*/
/*                           STRUKTURY I TYPY                                */
/*===========================================================================*/

/**
 * @brief Struktura przechowująca wszystkie dane z czujników
 *
 * Ta struktura jest przekazywana między modułami (sensor_manager -> main -> network_manager)
 */
typedef struct {
    float temperature_celsius;      /**< Temperatura z AHT20 [°C] */
    float humidity_percent;         /**< Wilgotność z AHT20 [%RH] */
    uint16_t distance_mm;           /**< Minimalna odległość z VL53L7CX [mm] */
    float battery_voltage;          /**< Napięcie baterii [V] */
    bool is_box_in;                 /**< Czy list jest w skrzynce (dist < THRESHOLD) */
    bool aht20_valid;               /**< Czy odczyt AHT20 jest poprawny */
    bool vl53l7cx_valid;            /**< Czy odczyt VL53L7CX jest poprawny */
    bool battery_valid;             /**< Czy odczyt baterii jest poprawny */
    uint32_t timestamp_ms;          /**< Znacznik czasu pomiaru [ms od boot] */
} mailbox_data_t;

/**
 * @brief Stan czujnika VL53L7CX
 */
typedef enum {
    VL53L7CX_STATE_UNINITIALIZED,   /**< Czujnik nie zainicjalizowany */
    VL53L7CX_STATE_POWERED_DOWN,    /**< Czujnik wyłączony (LPn = LOW) */
    VL53L7CX_STATE_POWERED_UP,      /**< Czujnik włączony (LPn = HIGH) */
    VL53L7CX_STATE_READY,           /**< Czujnik gotowy do pomiaru */
    VL53L7CX_STATE_ERROR            /**< Czujnik w stanie błędu */
} vl53l7cx_state_t;

/*===========================================================================*/
/*                           FUNKCJE PUBLICZNE API                           */
/*===========================================================================*/

/**
 * @brief Inicjalizacja wszystkich czujników i peryferiów
 *
 * Wykonuje:
 * - Konfigurację magistrali I2C
 * - Inicjalizację czujnika AHT20
 * - Konfigurację pinu LPn dla VL53L7CX (ustawia LOW - zasilanie wyłączone)
 * - Konfigurację ADC dla pomiaru baterii
 *
 * UWAGA: VL53L7CX NIE jest inicjalizowany w tej funkcji - używamy sensors_wake_up_tof()
 *
 * @return
 *     - ESP_OK: Inicjalizacja zakończona sukcesem
 *     - ESP_ERR_INVALID_STATE: Czujniki już zainicjalizowane
 *     - ESP_FAIL: Błąd inicjalizacji
 */
esp_err_t sensors_init(void);

/**
 * @brief Deinicjalizacja czujników i zwolnienie zasobów
 *
 * Wykonuje:
 * - Wyłączenie zasilania VL53L7CX (LPn = LOW)
 * - Deinicjalizację magistrali I2C
 * - Zwolnienie zasobów ADC
 *
 * @return
 *     - ESP_OK: Deinicjalizacja zakończona sukcesem
 *     - ESP_FAIL: Błąd podczas deinicjalizacji
 */
esp_err_t sensors_deinit(void);

/**
 * @brief Włączenie zasilania i inicjalizacja czujnika VL53L7CX
 *
 * Sekwencja:
 * 1. Ustawienie pinu LPn na HIGH (włączenie zasilania)
 * 2. Odczekanie 100ms (wymagane przez czujnik)
 * 3. Inicjalizacja komunikacji I2C z VL53L7CX
 * 4. Konfiguracja czujnika (zakres, częstotliwość)
 * 5. Start ciągłego pomiaru
 *
 * UWAGA: Ta funkcja może trwać kilka sekund (ładowanie firmware'u do czujnika)
 *
 * @return
 *     - ESP_OK: VL53L7CX włączony i gotowy do pomiaru
 *     - ESP_ERR_TIMEOUT: Przekroczono czas inicjalizacji
 *     - ESP_FAIL: Błąd komunikacji lub inicjalizacji
 */
esp_err_t sensors_wake_up_tof(void);

/**
 * @brief Wyłączenie zasilania czujnika VL53L7CX i uśpienie peryferiów
 *
 * Sekwencja:
 * 1. Zatrzymanie pomiaru VL53L7CX
 * 2. Ustawienie pinu LPn na LOW (wyłączenie zasilania)
 * 3. Opcjonalnie: uśpienie magistrali I2C (light sleep)
 *
 * Funkcja używana przed wejściem w Deep Sleep, aby zaoszczędzić energię
 *
 * @return
 *     - ESP_OK: Czujniki wyłączone pomyślnie
 *     - ESP_FAIL: Błąd podczas wyłączania
 */
esp_err_t sensors_shutdown(void);

/**
 * @brief Odczyt wszystkich danych z czujników
 *
 * Wykonuje:
 * 1. Odczyt temperatury i wilgotności z AHT20
 * 2. Odczyt odległości z VL53L7CX (wszystkie strefy)
 * 3. Wyznaczenie minimalnej odległości
 * 4. Detekcja listu (is_box_in = dist < 150mm)
 * 5. Pomiar napięcia baterii przez ADC
 *
 * UWAGA: VL53L7CX musi być wcześniej włączony przez sensors_wake_up_tof()
 *
 * @return Struktura mailbox_data_t z danymi pomiarowymi
 *
 * @note W przypadku błędu odczytu z konkretnego czujnika:
 *       - Odpowiednia flaga *_valid jest ustawiana na false
 *       - Wartość jest ustawiana na 0 lub wartość domyślną
 *       - Funkcja kontynuuje odczyt pozostałych czujników
 */
mailbox_data_t sensors_read_all(void);

/**
 * @brief Odczyt tylko temperatury i wilgotności z AHT20
 *
 * Funkcja pomocnicza do szybkiego odczytu tylko AHT20
 * (nie włącza VL53L7CX - oszczędność energii)
 *
 * @param[out] temperature Wskaźnik na zmienną temperatury [°C]
 * @param[out] humidity Wskaźnik na zmienną wilgotności [%RH]
 *
 * @return
 *     - ESP_OK: Odczyt zakończony sukcesem
 *     - ESP_FAIL: Błąd odczytu
 */
esp_err_t sensors_read_aht20_only(float *temperature, float *humidity);

/**
 * @brief Odczyt tylko napięcia baterii
 *
 * Funkcja pomocnicza do szybkiego sprawdzenia stanu baterii
 * bez uruchamiania innych czujników
 *
 * @param[out] voltage Wskaźnik na zmienną napięcia [V]
 *
 * @return
 *     - ESP_OK: Odczyt zakończony sukcesem
 *     - ESP_FAIL: Błąd odczytu ADC
 */
esp_err_t sensors_read_battery_only(float *voltage);

/**
 * @brief Sprawdzenie stanu czujnika VL53L7CX
 *
 * @return Stan czujnika (enum vl53l7cx_state_t)
 */
vl53l7cx_state_t sensors_get_tof_state(void);

/**
 * @brief Test wszystkich czujników (funkcja diagnostyczna)
 *
 * Wykonuje sekwencyjny test wszystkich czujników i wypisuje wyniki do konsoli.
 * Przydatne podczas debugowania hardware'u.
 *
 * @return
 *     - ESP_OK: Wszystkie czujniki działają poprawnie
 *     - ESP_FAIL: Co najmniej jeden czujnik nie działa
 */
esp_err_t sensors_test_all(void);

#endif /* SENSOR_MANAGER_H */
