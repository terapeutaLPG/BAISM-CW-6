package pl.fabiszak.baism6

import android.util.Base64
import org.json.JSONObject

// tylko odczyt zawartosci tokena, bez weryfikacji podpisu
fun decodeJwt(token: String): String {
    val parts = token.split(".")
    if (parts.size != 3) return "to nie jest token JWT"

    fun decode(part: String): String {
        val bytes = Base64.decode(part, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        return JSONObject(String(bytes, Charsets.UTF_8)).toString(2)
    }

    return "header:\n${decode(parts[0])}\n\npayload:\n${decode(parts[1])}"
}
