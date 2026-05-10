package com.example.postin.features.provisioning.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.example.postin.R
import kotlinx.coroutines.delay

@Composable
fun AnimatedWifiIcon(
    isScanning: Boolean,
    modifier: Modifier = Modifier,
) {
    val wifiFrames = listOf(
        R.drawable.ic_wifi_1_bar,
        R.drawable.ic_wifi_2_bar,
        R.drawable.ic_wifi_3_bar,
    )

    var frameIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(isScanning) {
        if (isScanning) {
            frameIndex = 0
            while (true) {
                delay(250)
                frameIndex = (frameIndex + 1) % wifiFrames.size
            }
        } else {
            frameIndex = wifiFrames.lastIndex
        }
    }

    val iconRes = if (isScanning) {
        wifiFrames[frameIndex]
    } else {
        R.drawable.ic_wifi_3_bar
    }

    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}