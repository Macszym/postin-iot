package com.example.postin.features.settings.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.postin.R
import com.example.postin.core.designsystem.theme.IconSize
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.core.designsystem.theme.Spacing

@Composable
fun LogoutSection(
    isLoggingOut: Boolean,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.lg),
        horizontalArrangement = Arrangement.Center,
    ) {
        Button(
            onClick = onLogout,
            enabled = !isLoggingOut,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isLoggingOut) {
                CircularProgressIndicator(
                    modifier = Modifier.size(IconSize.small),
                    strokeWidth = Spacing.xxs,
                    color = MaterialTheme.colorScheme.onError,
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_logout),
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.small),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
            }
            Text(
                text = stringResource(R.string.settings_logout),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LogoutSectionPreview() {
    PostInTheme {
        LogoutSection(
            isLoggingOut = false,
            onLogout = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LogoutSectionLoggingOutPreview() {
    PostInTheme {
        LogoutSection(
            isLoggingOut = true,
            onLogout = {},
        )
    }
}
