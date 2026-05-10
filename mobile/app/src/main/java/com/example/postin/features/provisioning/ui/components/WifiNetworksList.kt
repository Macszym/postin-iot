package com.example.postin.features.provisioning.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.postin.core.designsystem.components.icons.RssiIcon
import com.example.postin.features.provisioning.domain.model.WifiNetwork
import com.example.postin.features.provisioning.mocks.mockWifiNetworks

@Composable
fun WifiNetworksList(
    networks: List<WifiNetwork>,
    onNetworkSelected: (WifiNetwork) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
    ) {
        items(networks) { network ->
            WifiNetworkItem(
                network = network,
                onNetworkSelected = onNetworkSelected
            )
        }
    }
}

@Composable
private fun WifiNetworkItem(
    network: WifiNetwork,
    onNetworkSelected: (WifiNetwork) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onNetworkSelected(network) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = network.ssid,
                modifier = Modifier.weight(1f)
            )
            RssiIcon(rssi = network.rssi)
        }
    }
}

@Preview
@Composable
fun WifiNetworksListPreview() {
    WifiNetworksList(
        networks = mockWifiNetworks,
        onNetworkSelected = {}
    )
}