package com.example.postin.core.designsystem.components.icons

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.postin.R
import com.example.postin.features.provisioning.ui.util.toRes
import com.example.postin.features.provisioning.ui.util.toSignalColor
import com.example.postin.features.provisioning.ui.util.toSignalStrength

@Composable
fun RssiIcon(rssi: Int, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(R.drawable.ic_signal),
        tint = rssi.toSignalColor(),
        contentDescription = stringResource(
            R.string.signal_strength,
            stringResource(rssi.toSignalStrength().toRes()),
        ),
        modifier = modifier.size(24.dp),
    )
}
