package `fun`.arkdy.p2p

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.activity.viewModels
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import `fun`.arkdy.p2p.ui.theme.ArkdyTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val model by viewModels<PeerModel>()
        setContent {
            ArkdyTheme {
                MainScreen(model)
            }
        }
    }
}

@Composable
fun MainScreen(model: PeerModel) {
    var connecting by rememberSaveable { mutableStateOf(false) }
    val state by model.state.collectAsState()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val peer = selected?.takeIf { it in state.chats }
    LaunchedEffect(state.connected) {
        if (state.connected) {
            connecting = false
            model.resetConnectionResult()
        }
    }
    Surface(Modifier.fillMaxSize()) {
        if (peer != null) {
            BackHandler { selected = null }
            ChatScreen(peer, state.chats.getValue(peer), { model.send(peer, it) }) { selected = null }
        } else if (connecting) {
            BackHandler { connecting = false }
            ConnectionScreen(state, model::connect) { connecting = false }
        } else {
            HomeScreen(state, model::configure, model::refreshAddresses, { selected = it }, onConnect = {
                model.resetConnectionResult()
                connecting = true
            })
        }
    }
}

private enum class Popup { Addresses, Relay }

@Composable
private fun HomeScreen(state: PeerState, onRelay: (String) -> Unit, refresh: () -> Unit, openChat: (String) -> Unit, onConnect: () -> Unit) {
    var popup by rememberSaveable { mutableStateOf<Popup?>(null) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val direction = LocalLayoutDirection.current

    fun show(item: Popup) {
        scope.launch {
            drawer.close()
            popup = item
        }
    }

    // Anchor the sheet to the physical right while preserving the locale inside it.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawer,
            drawerContent = {
                ModalDrawerSheet(drawerState = drawer) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        Text("Menu", Modifier.padding(24.dp), style = MaterialTheme.typography.titleLarge)
                        NavigationDrawerItem(
                            label = { Text("Your Addresses") },
                            selected = false,
                            onClick = { show(Popup.Addresses) }
                        )
                        NavigationDrawerItem(
                            label = { Text("Relay") },
                            selected = false,
                            onClick = { show(Popup.Relay) }
                        )
                    }
                }
            }
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
                    Text("Arkdy", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.headlineMedium)
                    TextButton(
                        onClick = { scope.launch { drawer.open() } },
                        modifier = Modifier.align(AbsoluteAlignment.TopRight)
                    ) { Text("☰  Menu") }
                    ChatList(state, openChat)
                    FloatingActionButton(
                        onClick = onConnect,
                        modifier = Modifier.align(AbsoluteAlignment.BottomRight).size(88.dp),
                        shape = CircleShape
                    ) { Text("Connect") }
                }
            }
        }
    }
    when (popup) {
        Popup.Addresses -> {
            LaunchedEffect(Unit) {
                while (true) {
                    refresh()
                    kotlinx.coroutines.delay(3000)
                }
            }
            AddressesDialog(state.addresses) { popup = null }
        }
        Popup.Relay -> RelayDialog(state.relay, state.busy, onDismiss = { popup = null }) {
            onRelay(it)
            popup = null
        }
        null -> Unit
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainScreenPreview() {
    ArkdyTheme {
        HomeScreen(PeerState(status = "Ready"), {}, {}, {}, {})
    }
}
