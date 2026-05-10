package com.example.postin.features.provisioning.ui.success

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.postin.R
import com.example.postin.core.designsystem.components.buttons.PostInButton
import com.example.postin.core.designsystem.theme.ImageSize
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.util.ObserveAsEvents
import com.example.postin.features.provisioning.ui.components.SuccessAnimation
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SuccessRoot(
    onFinish: () -> Unit,
    onPairAnother: () -> Unit,
    successViewModel: SuccessViewModel = koinViewModel(),
) {
    val successState by successViewModel.successState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(successViewModel.uiEvents) { event ->
        when (event) {
            is SuccessScreenEffect.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    SuccessScreen(
        successState = successState,
        snackbarHostState = snackbarHostState,
        onFinish = onFinish,
        onPairAnother = onPairAnother,
    )
}

@Composable
private fun SuccessScreen(
    successState: SuccessState,
    snackbarHostState: SnackbarHostState,
    onFinish: () -> Unit,
    onPairAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize(),
    ) { contentPadding ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            if (successState.isCreatingMailbox) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.creating_mailbox),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Text(
                        text = stringResource(R.string.provisioning_success_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = stringResource(R.string.provisioning_success_body),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    SuccessAnimation(
                        size = ImageSize.extraLarge,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    PostInButton(
                        text = stringResource(R.string.provisioning_success_finish),
                        onClick = onFinish,
                        modifier = Modifier.fillMaxWidth()
                    )

                    PostInButton(
                        text = stringResource(R.string.provisioning_success_back_to_scan),
                        onClick = onPairAnother,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SuccessScreenPreview() {
    PostInPreview {
        SuccessScreen(
            successState = SuccessState(),
            snackbarHostState = SnackbarHostState(),
            onFinish = {},
            onPairAnother = {},
        )
    }
}
