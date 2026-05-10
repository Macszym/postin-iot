package com.example.postin.features.provisioning.mocks

import com.example.postin.features.provisioning.domain.model.WifiNetwork

val mockWifiNetworks = listOf(
    WifiNetwork(
        ssid = "MyHomeWiFi",
        rssi = -60,
        security = 3
    ),
    WifiNetwork(
        ssid = "Office-Guest",
        rssi = -75,
        security = 0
    ),
    WifiNetwork(
        ssid = "AndroidAP",
        rssi = -50,
        security = 2
    )
)
