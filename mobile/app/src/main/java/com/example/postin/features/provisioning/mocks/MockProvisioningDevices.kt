package com.example.postin.features.provisioning.mocks

import com.example.postin.features.provisioning.domain.model.ProvisioningDevice

val mockProvisioningDevices = listOf(
    ProvisioningDevice(
        name = "PostBox 1",
        address = "00:11:22:33:44:55",
        uuid = "123e4567-e89b-12d3-a456-426614174000"
    ),
    ProvisioningDevice(
        name = "PostBox 2",
        address = "00:11:22:33:44:56",
        uuid = "123e4567-e89b-12d3-a456-426614174001"
    ),
    ProvisioningDevice(
        name = "PostBox 3",
        address = "00:11:22:33:44:57",
        uuid = "123e4567-e89b-12d3-a456-426614174002"
    ),
)
