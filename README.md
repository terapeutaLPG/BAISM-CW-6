# BAISM-CW-6

OAuth 2.0 + OpenID Connect + PKCE: Keycloak i klient Android (Kotlin, Jetpack Compose, Lokksmith 2.6.0).

## Keycloak

    docker compose up -d
    docker compose ps

Panel: http://localhost:8080 (admin / admin, tylko do laboratorium).

1. Create realm: `lab`
2. Users -> Add user: `student1`, uzupelnij imie, nazwisko, e-mail, zaznacz Email verified
3. Credentials -> Set password: `Passw0rd!`, Temporary = OFF
4. Clients -> Create client: OpenID Connect, ID `mobile-public`
   - Client authentication: OFF
   - Standard flow: ON, Implicit flow: OFF, Direct access grants: OFF
   - Valid redirect URIs: `myapp://oauth2redirect/callback`
   - Valid post logout redirect URIs: `myapp://oauth2redirect/callback`
   - PKCE Code Challenge Method: `S256` (Advanced)
5. Client scopes: `profile`, `email` jako Default

## Aplikacja

Otworz projekt w Android Studio i uruchom wariant `debug` na emulatorze z przegladarka Chrome
(obraz Google APIs lub Google Play).

HTTP jest dozwolone tylko w wariancie debug i tylko dla `10.0.2.2`.
