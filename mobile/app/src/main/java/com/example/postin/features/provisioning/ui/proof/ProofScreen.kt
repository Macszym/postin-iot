package com.example.postin.features.provisioning.ui.proof

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.postin.R
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.util.ObserveAsEvents
import com.example.postin.features.provisioning.ui.components.ProofOfPossessionStep
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProofRoot(
    onSessionEstablished: () -> Unit,
    onNavigateBack: () -> Unit,
    onReset: () -> Unit,
    proofViewModel: ProofViewModel = koinViewModel(),
) {
    val proofState by proofViewModel.proofState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(proofViewModel.uiEvents) { event ->
        when (event) {
            is ProofScreenEffect.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
            is ProofScreenEffect.SessionEstablished -> {
                onSessionEstablished()
            }
        }
    }

    ProofScreen(
        proofState = proofState,
        snackbarHostState = snackbarHostState,
        onAction = proofViewModel::onAction,
        onReset = onReset,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProofScreen(
    proofState: ProofState,
    snackbarHostState: SnackbarHostState,
    onAction: (ProofScreenAction) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(text = stringResource(R.string.provisioning_step_proof_title))
                },
                navigationIcon = {
                    TextButton(onClick = onReset) {
                        Text(text = stringResource(R.string.reset))
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { contentPadding ->
        ProofOfPossessionStep(
            isProcessing = proofState.isSubmitting,
            onSubmit = { proof ->
                onAction(ProofScreenAction.SubmitProof(proof))
            },
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        )
    }
}

@Preview
@Composable
private fun ProofScreenPreview() {
    PostInPreview {
        ProofScreen(
            proofState = ProofState(),
            snackbarHostState = SnackbarHostState(),
            onAction = {},
            onReset = {},
        )
    }
}
