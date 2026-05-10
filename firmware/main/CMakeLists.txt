# CMakeLists.txt dla głównej aplikacji
#
# Aplikacja: Inteligentna Skrzynka na Listy
# Architektura: Modułowa (sensor_manager, network_manager, main)

idf_component_register(
    SRCS
        "main.c"
        "sensor_manager.c"
        "network_manager.c"

    INCLUDE_DIRS
        "."

    REQUIRES
        # Komponenty czujników
        aht20
        vl53l7cx

        # ESP-IDF drivers
        driver          # GPIO, I2C, ADC
        esp_adc         # ADC (nowe API)
        esp_wifi        # WiFi
        esp_event       # Event loop
        esp_netif       # Network interface
        nvs_flash       # NVS (Non-Volatile Storage) with encryption
        efuse           # eFuse (MAC address)

        # Protokoły sieciowe
        mqtt            # MQTT client
        lwip            # TCP/IP stack

        # WiFi Provisioning
        wifi_provisioning
        protocomm

        # Narzędzia
        json            # cJSON - parsowanie JSON
)

# Opcjonalnie: Definicje kompilatora
target_compile_definitions(${COMPONENT_LIB} PRIVATE
    # Możesz dodać własne definicje tutaj
)

# Opcjonalnie: Flagi kompilatora dla lepszej optymalizacji
target_compile_options(${COMPONENT_LIB} PRIVATE
    -Wno-unused-function
    -Wno-unused-variable
)
