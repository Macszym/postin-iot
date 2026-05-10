package com.example.postin.features.provisioning.domain.model

enum class WifiSecurity {
    OPEN,
    WEP,
    WPA_PSK,
    WPA2_PSK,
    WPA_WPA2_PSK;

    companion object {
        fun fromInt(value: Int): WifiSecurity {
            return when (value) {
                0 -> OPEN
                1 -> WEP
                2 -> WPA_PSK
                3 -> WPA2_PSK
                4 -> WPA_WPA2_PSK
                else -> OPEN
            }
        }
    }
}
