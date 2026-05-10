package com.example.postin.features.provisioning.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.postin.R
import com.example.postin.features.provisioning.domain.model.SignalStrength

fun Int.toSignalStrength(): SignalStrength {
    return when {
        this >= -67 -> SignalStrength.Excellent
        this >= -70 -> SignalStrength.Good
        this >= -80 -> SignalStrength.Moderate
        this >= -90 -> SignalStrength.Weak
        else -> SignalStrength.VeryWeak
    }
}

@Composable
fun Int.toSignalColor(): Color {
    return when (this.toSignalStrength()) {
        SignalStrength.Excellent -> Color.Green
        SignalStrength.Good -> Color(0xFFB2FF59) // Light Green
        SignalStrength.Moderate -> Color.Yellow
        SignalStrength.Weak -> Color.Red
        SignalStrength.VeryWeak -> Color.Red
    }
}

fun SignalStrength.toRes(): Int {
    return when (this) {
        SignalStrength.Excellent -> R.string.excellent
        SignalStrength.Good -> R.string.good
        SignalStrength.Moderate -> R.string.moderate
        SignalStrength.Weak -> R.string.weak
        SignalStrength.VeryWeak -> R.string.very_weak
    }
}
