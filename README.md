# Cassa BLP (AGESCI) — App Android

Applicazione Android nativa in **Kotlin + Jetpack Compose** (Android 14–16, 120 Hz, Design System Revolut OLED + Glass selettivo) per la gestione della cassa della branca Lupetti su Google Sheets (`CASSA_BLP_26/27`).

## Configurazione Google Cloud (una tantum)
1. Abilita **Google Sheets API** nel tuo progetto Google Cloud.
2. Crea un **OAuth 2.0 Client ID** di tipo **Android** con:
   - Package name: `it.agesci.cassablp`
   - Impronta SHA-1 del keystore:
     ```bash
     keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA1
     ```
3. Avvia l'app, sblocca con biometria e collega l'account Google da **Impostazioni**.
