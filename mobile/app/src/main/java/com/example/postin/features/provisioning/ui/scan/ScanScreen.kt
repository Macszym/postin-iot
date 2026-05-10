package com.example.postin.features.provisioning.ui.scan

import android.app.Activity.RESULT_OK
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.postin.R
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.util.ObserveAsEvents
import com.example.postin.features.provisioning.ui.components.ProvisioningDevicesList
import com.example.postin.features.provisioning.ui.components.ToggleScanButton
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ScanRoot(
    onDeviceConnected: () -> Unit,
    onNavigateBack: () -> Unit,
    scanViewModel: ScanViewModel = koinViewModel(),
) {
    val scanState by scanViewModel.scanState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            scanViewModel.onAction(ScanScreenAction.StartScanning)
        } else {
            scanViewModel.onAction(ScanScreenAction.BluetoothDisabled)
        }
    }

    ObserveAsEvents(scanViewModel.uiEvents) { event ->
        when (event) {
            is ScanScreenEffect.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
            is ScanScreenEffect.AskForEnablingBluetooth -> {
                val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                enableBluetoothLauncher.launch(enableBtIntent)
            }
            is ScanScreenEffect.DeviceConnected -> {
                onDeviceConnected()
            }
        }
    }

    ScanScreen(
        scanState = scanState,
        snackbarHostState = snackbarHostState,
        onAction = scanViewModel::onAction,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalPermissionsApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
private fun ScanScreen(
    scanState: ScanState,
    snackbarHostState: SnackbarHostState,
    onAction: (ScanScreenAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blePermissions = rememberMultiplePermissionsState(
        permissions = buildList {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.R) {
                add(android.Manifest.permission.BLUETOOTH)
                add(android.Manifest.permission.BLUETOOTH_ADMIN)
                add(android.Manifest.permission.ACCESS_FINE_LOCATION)
            } else {
                add(android.Manifest.permission.BLUETOOTH_SCAN)
                add(android.Manifest.permission.BLUETOOTH_CONNECT)
            }
        },
        onPermissionsResult = { permissionResultMap ->
            if (permissionResultMap.values.all { it }) {
                onAction(ScanScreenAction.StartScanning)
            } else {
                onAction(ScanScreenAction.PermissionsDenied)
            }
        }
    )

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(text = stringResource(R.string.provisioning_step_scan_title))
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.navigate_back)
                        )
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            ProvisioningDevicesList(
                devices = scanState.devices,
                isScanning = scanState.isScanning,
                connectingDevice = scanState.connectingDevice,
                onConnectToDeviceClicked = { device ->
                    onAction(ScanScreenAction.ConnectToDevice(device))
                },
                modifier = Modifier.weight(1f)
            )
            ToggleScanButton(
                isScanning = scanState.isScanning,
                isEnabled = scanState.connectingDevice == null,
                onStartScan = {
                    if (blePermissions.allPermissionsGranted) {
                        onAction(ScanScreenAction.StartScanning)
                    } else {
                        blePermissions.launchMultiplePermissionRequest()
                    }
                },
                onStopScan = {
                    onAction(ScanScreenAction.StopScanning)
                },
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Preview
@Composable
private fun ScanScreenPreview() {
    PostInPreview {
        ScanScreen(
            scanState = ScanState(),
            snackbarHostState = SnackbarHostState(),
            onAction = {},
            onNavigateBack = {},
        )
    }
}
