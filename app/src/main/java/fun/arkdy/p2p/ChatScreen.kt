package `fun`.arkdy.p2p

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun ChatList(state: PeerState, open: (String) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().padding(top = 64.dp),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            Text("Chats", style = MaterialTheme.typography.titleLarge)
            Text(state.status, style = MaterialTheme.typography.bodySmall)
            if (state.chats.isEmpty()) {
                Text("Connect to a peer or wait for someone to connect.", Modifier.padding(vertical = 24.dp))
            }
        }
        items(state.chats.keys.toList(), key = { it }) { id ->
            val last = state.chats[id]?.firstOrNull()
            ListItem(
                modifier = Modifier.clickable { open(id) },
                headlineContent = { Text("Peer …" + id.takeLast(12)) },
                supportingContent = {
                    val prefix = when {
                        last == null -> ""
                        last.failed -> "Failed: "
                        last.mine -> "You: "
                        else -> ""
                    }
                    Text(prefix + (last?.text ?: "Start a conversation"), maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
            )
            HorizontalDivider()
        }
    }
}

@Composable
internal fun ChatScreen(id: String, messages: List<ChatMessage>, send: (String) -> Unit, back: () -> Unit) {
    var draft by rememberSaveable(id) { mutableStateOf("") }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
        TextButton(onClick = back) { Text("← Chats") }
        SelectionContainer { Text(id, style = MaterialTheme.typography.labelMedium) }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            reverseLayout = true,
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom)
        ) {
            items(messages) { message ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.mine) Arrangement.End else Arrangement.Start) {
                    Surface(
                        modifier = Modifier.widthIn(max = 280.dp),
                        shape = MaterialTheme.shapes.large,
                        color = when {
                            message.failed -> MaterialTheme.colorScheme.errorContainer
                            message.mine -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        SelectionContainer {
                            Text((if (message.failed) "Send failed\n" else "") + message.text, Modifier.padding(12.dp))
                        }
                    }
                }
            }
        }
        val tooLong = draft.toByteArray().size > 1024
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message") },
                maxLines = 4,
                isError = tooLong
            )
            Spacer(Modifier.width(8.dp))
            Button(enabled = draft.isNotBlank() && !tooLong, onClick = {
                send(draft)
                draft = ""
            }) { Text("Send") }
        }
        if (tooLong) Text("Maximum 1,024 bytes", color = MaterialTheme.colorScheme.error)
    }
}
