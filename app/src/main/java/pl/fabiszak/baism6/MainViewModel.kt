package pl.fabiszak.baism6

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.lokksmith.client.Client
import dev.lokksmith.client.discovery.MetadataDiscoveryException
import dev.lokksmith.client.request.OAuthResponseException
import dev.lokksmith.client.request.RequestException
import dev.lokksmith.client.request.flow.AuthFlow
import dev.lokksmith.client.request.flow.AuthFlowResultProvider.Result
import dev.lokksmith.client.request.flow.authorizationCode.AuthorizationCodeFlow
import dev.lokksmith.client.request.flow.endSession.EndSessionFlow
import dev.lokksmith.client.request.parameter.CodeChallengeMethod
import dev.lokksmith.client.request.parameter.Scope
import dev.lokksmith.discoveryUrl
import dev.lokksmith.id
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class UiState(
    val status: String = "Nie zalogowano",
    val userInfo: String = "",
    val decoded: String = "",
    val busy: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val lokksmith = (application as App).lokksmith

    private val _ui = MutableStateFlow(UiState())
    val ui = _ui.asStateFlow()

    private val _tokens = MutableStateFlow<Client.Tokens?>(null)
    val tokens = _tokens.asStateFlow()

    private var watchJob: Job? = null
    private var loggingOut = false

    init {
        // po restarcie aplikacji odczytujemy tokeny zapisane przez biblioteke
        viewModelScope.launch {
            runSafely {
                lokksmith.get(OidcConfig.CLIENT_KEY)?.let {
                    watch(it)
                    if (it.tokens.value != null) status("Zalogowano")
                }
            }
        }
    }

    // pierwsze wywolanie pobiera konfiguracje przez oidc discovery
    private suspend fun client(): Client =
        lokksmith.getOrCreate(OidcConfig.CLIENT_KEY) {
            id = OidcConfig.CLIENT_ID
            discoveryUrl = OidcConfig.DISCOVERY_URL
        }.also(::watch)

    private fun watch(client: Client) {
        if (watchJob != null) return
        watchJob = viewModelScope.launch {
            client.tokens.collect { _tokens.value = it }
        }
    }

    suspend fun prepareLogin(): AuthFlow.Initiation? = runSafely {
        loggingOut = false
        status("Logowanie w przeglądarce...")
        // authorization code flow + pkce s256, scope openid dodaje biblioteka
        client().authorizationCodeFlow(
            AuthorizationCodeFlow.Request(
                redirectUri = OidcConfig.REDIRECT_URI,
                scope = setOf(Scope.Profile, Scope.Email),
                codeChallengeMethod = CodeChallengeMethod.SHA256,
            )
        ).prepare()
    }

    suspend fun prepareLogout(): AuthFlow.Initiation? = runSafely {
        val client = client()
        if (client.tokens.value == null) {
            status("Nie jesteś zalogowany")
            return@runSafely null
        }
        val flow = client.endSessionFlow(EndSessionFlow.Request(OidcConfig.REDIRECT_URI))
        if (flow == null) {
            client.resetTokens()
            status("Dostawca nie obsługuje logout, usunięto tylko lokalne tokeny")
            return@runSafely null
        }
        loggingOut = true
        flow.prepare()
    }

    fun onFlowResult(result: Result) {
        when (result) {
            is Result.Success -> {
                if (loggingOut) {
                    _ui.update { it.copy(userInfo = "", decoded = "") }
                    status("Wylogowano (sesja w Keycloak zakończona)")
                } else {
                    status("Zalogowano")
                }
            }
            is Result.Cancelled -> status(
                if (loggingOut) {
                    "Wylogowanie przerwane, tokeny nadal są w aplikacji"
                } else {
                    "Anulowano logowanie (lub Keycloak nie odpowiedział w przeglądarce)"
                }
            )
            is Result.Error -> status(
                "Błąd ${if (loggingOut) "wylogowania" else "logowania"}: " +
                    "${result.code.orEmpty()} ${result.message.orEmpty()}"
            )
            else -> Unit
        }
    }

    fun getUserInfo() = action {
        val client = lokksmith.get(OidcConfig.CLIENT_KEY)
        val accessToken = client?.tokens?.value?.accessToken?.token
        if (client == null || accessToken == null) {
            _ui.update { it.copy(userInfo = "") }
            status("Brak Access Tokena, najpierw się zaloguj")
            return@action
        }
        val endpoint = client.metadata.userInfoEndpoint
        if (endpoint == null) {
            status("Brak userinfo_endpoint w konfiguracji dostawcy")
            return@action
        }

        // celowo bez automatycznego odswiezania, zeby bylo widac wygasniecie tokena
        val result = fetchUserInfo(endpoint, accessToken)
        when (result.code) {
            200 -> {
                _ui.update { it.copy(userInfo = JSONObject(result.body).toString(2)) }
                status("Pobrano dane użytkownika (HTTP 200)")
            }
            401 -> {
                _ui.update { it.copy(userInfo = result.body) }
                status("HTTP 401: token wygasł lub jest nieważny, użyj Refresh token")
            }
            else -> {
                _ui.update { it.copy(userInfo = result.body) }
                status("Błąd UserInfo: HTTP ${result.code}")
            }
        }
    }

    fun refresh() = action {
        val client = lokksmith.get(OidcConfig.CLIENT_KEY)
        if (client?.tokens?.value?.refreshToken == null) {
            status("Brak Refresh Tokena, najpierw się zaloguj")
            return@action
        }
        try {
            client.refresh()
            _ui.update { it.copy(userInfo = "", decoded = "") }
            status("Tokeny odświeżone")
        } catch (e: OAuthResponseException) {
            // invalid_grant: sesja wygasla lub zostala zakonczona po stronie keycloaka
            if (e.error.code != "invalid_grant") throw e
            client.resetTokens()
            status("Sesja wygasła (invalid_grant), zaloguj się ponownie")
        }
    }

    // eksperyment: usuniecie tokenow bez konczenia sesji u dostawcy
    fun clearLocalTokens() = action {
        lokksmith.get(OidcConfig.CLIENT_KEY)?.resetTokens()
        _ui.update { it.copy(userInfo = "", decoded = "") }
        status("Usunięto tylko lokalne tokeny")
    }

    fun decodeTokens() {
        val current = tokens.value
        if (current == null) {
            status("Brak tokenów do zdekodowania")
            return
        }
        val text = runCatching {
            "=== ACCESS TOKEN ===\n${decodeJwt(current.accessToken.token)}\n\n" +
                "=== ID TOKEN ===\n${decodeJwt(current.idToken.raw)}"
        }.getOrElse { "Nie udało się zdekodować tokena" }
        _ui.update { it.copy(decoded = text) }
    }

    private fun action(block: suspend () -> Unit) {
        if (_ui.value.busy) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            runSafely { block() }
            _ui.update { it.copy(busy = false) }
        }
    }

    fun status(message: String) = _ui.update { it.copy(status = message) }

    // nie logujemy wyjatkow ani tokenow, pokazujemy tylko komunikat na ekranie
    private suspend fun <T> runSafely(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: MetadataDiscoveryException) {
            status("Brak połączenia z Keycloak albo zły realm, sprawdź kontener")
            null
        } catch (e: RequestException) {
            status("Brak połączenia z Keycloak, sprawdź czy kontener działa")
            null
        } catch (e: IOException) {
            status("Brak połączenia z Keycloak, sprawdź czy kontener działa")
            null
        } catch (e: Exception) {
            status("Błąd: ${e.message ?: e.javaClass.simpleName}")
            null
        }
}
