package `fun`.arkdy.p2p

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ConnectionScreen(state: PeerState, connect: (String) -> Unit, onBack: () -> Unit) {
    var address by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Back") }
        Text("Connect to a peer", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Peer multiaddress") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { connect(address) }, enabled = !state.busy && address.isNotBlank()) {
            Text("Connect")
        }
        if (state.result.isNotBlank()) Text(state.result)
    }
}

@Composable
internal fun RelayDialog(initial: String, busy: Boolean, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var address by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Relay") },
        text = {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Relay address") },
                supportingText = { Text("Use a relay multiaddress, or clear for direct mode. Applying restarts the host with a new peer ID and disconnects peers.") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(address.trim()) }, enabled = !busy) {
                Text("Submit")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun AddressesDialog(addresses: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your Addresses") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Peer multiaddresses · Long press to copy", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(16.dp))
                SelectionContainer { Text(addresses.ifBlank { "Loading…" }) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}
