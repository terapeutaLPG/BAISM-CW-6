package pl.fabiszak.baism6

object OidcConfig {
    const val CLIENT_KEY = "keycloak-lab"
    const val CLIENT_ID = "mobile-public"
    const val REDIRECT_URI = "myapp://oauth2redirect/callback"

    // 10.0.2.2 to localhost komputera widziany z emulatora
    const val DISCOVERY_URL =
        "http://10.0.2.2:8080/realms/lab/.well-known/openid-configuration"
}
