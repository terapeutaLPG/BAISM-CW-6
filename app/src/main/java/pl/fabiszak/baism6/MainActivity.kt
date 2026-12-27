package pl.fabiszak.baism6

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.lokksmith.compose.rememberAuthFlowLauncher
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) { MainScreen() }
            }
        }
    }
}

@Composable
fun MainScreen(vm: MainViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val tokens by vm.tokens.collectAsStateWithLifecycle()
    // launcher otwiera zewnetrzna przegladarke (custom tab) i odbiera redirect
    val launcher = rememberAuthFlowLauncher()
    val scope = rememberCoroutineScope()

    LaunchedEffect(launcher.result) { vm.onFlowResult(launcher.result) }

    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("BAISM - OAuth 2.0 / OIDC", style = MaterialTheme.typography.headlineSmall)
        Text(ui.status, color = MaterialTheme.colorScheme.primary)

        Button(
            onClick = { scope.launch { vm.prepareLogin()?.let { launcher.launch(it) } } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Zaloguj się") }

        Button(onClick = vm::getUserInfo, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Get user info")
        }

        Button(onClick = vm::refresh, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Refresh token")
        }

        Button(
            onClick = { scope.launch { vm.prepareLogout()?.let { launcher.launch(it) } } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Wyloguj się") }

        OutlinedButton(onClick = vm::decodeTokens, modifier = Modifier.fillMaxWidth()) {
            Text("Dekoduj tokeny (lokalnie)")
        }

        OutlinedButton(onClick = vm::clearLocalTokens, modifier = Modifier.fillMaxWidth()) {
            Text("Usuń tylko lokalne tokeny (test)")
        }

        // tylko 16 ostatnich znakow kazdego tokena
        tokens?.let {
            Text("Access Token: …${it.accessToken.token.takeLast(16)}", fontFamily = FontFamily.Monospace)
            Text("ID Token: …${it.idToken.raw.takeLast(16)}", fontFamily = FontFamily.Monospace)
            Text(
                "Refresh Token: ${it.refreshToken?.token?.takeLast(16)?.let { s -> "…$s" } ?: "brak"}",
                fontFamily = FontFamily.Monospace,
            )
        }

        if (ui.userInfo.isNotBlank()) {
            Text("UserInfo:", style = MaterialTheme.typography.titleMedium)
            SelectionContainer { Text(ui.userInfo, fontFamily = FontFamily.Monospace) }
        }

        if (ui.decoded.isNotBlank()) {
            Text(ui.decoded, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
        }
    }
}
