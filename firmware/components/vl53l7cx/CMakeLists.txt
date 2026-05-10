# CMakeLists.txt dla komponentu vl53l7cx
#
# Komponent zawiera:
# - Oficjalny sterownik ST VL53L7CX ULD API
# - Implementację warstwy HAL (platform.c) dla ESP-IDF

set(VL53L7CX_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/../VL53L7CX_ULD_driver_2.0.1")

idf_component_register(
    SRCS
        "platform.c"
        "${VL53L7CX_ROOT}/VL53L7CX_ULD_API/src/vl53l7cx_api.c"
        "${VL53L7CX_ROOT}/VL53L7CX_ULD_API/src/vl53l7cx_plugin_detection_thresholds.c"
        "${VL53L7CX_ROOT}/VL53L7CX_ULD_API/src/vl53l7cx_plugin_motion_indicator.c"
        "${VL53L7CX_ROOT}/VL53L7CX_ULD_API/src/vl53l7cx_plugin_xtalk.c"

    INCLUDE_DIRS
        "."
        "${VL53L7CX_ROOT}/VL53L7CX_ULD_API/inc"
        "${VL53L7CX_ROOT}/Platform"

    REQUIRES
        driver
        esp_common
)

# Dodanie definicji kompilatora (opcjonalnie)
target_compile_definitions(${COMPONENT_LIB} PRIVATE
    VL53L7CX_NB_TARGET_PER_ZONE=1
)
