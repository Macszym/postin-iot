package com.example.postin.features.provisioning.domain.model

data class WifiNetwork(
    val ssid: String,
    val rssi: Int,
    val security: Int,
)
