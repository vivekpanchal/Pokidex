# Privacy Policy

**Effective Date:** December 29, 2026

This Privacy Policy applies to the **Pokidex** mobile application (`com.vivek.pokidex`, referred to as the "Application"), created by **Vivek Panchal** (referred to as the "Service Provider") as a free app. This service is provided "AS IS."

## Summary

- **No accounts or sign-in:** You can use Pokidex without creating an account.
- **No direct personal information:** Pokidex does not ask for or collect your name, email address, phone number, contacts, photos, or other personally identifiable information.
- **No location tracking:** Pokidex does not access or collect your precise or approximate location.
- **No ads or marketing:** Pokidex contains no advertising SDKs, does not use the Android Advertising ID, and does not send marketing communications.
- **Limited permission:** The Application only requests the `INTERNET` permission to load Pokémon data and artwork and to report crashes.

## Information Collected and Used

### 1. Crash Reports and Diagnostics (Firebase Crashlytics)

To keep the Application stable and fix bugs, release builds include **Firebase Crashlytics** (provided by Google LLC), which also uses Firebase Sessions and Firebase Installations. When the Application runs or encounters an error, Crashlytics may automatically collect:

- **Crash logs and stack traces** describing what happened when the Application crashed or encountered an error
- **Diagnostics and session metadata**, such as app version, operating system version, device model, screen orientation, free memory/storage at the time of a crash, and timestamps
- **Device or other IDs**, specifically a randomly generated **Firebase Installation ID** used by Firebase to route diagnostic reports (not linked to your name, email, or account)

**Purpose:** App functionality, stability monitoring, and crash diagnostics.

The Service Provider does **not** sell this data or use it for advertising or user tracking across apps.

### 2. Network Requests to PokéAPI and Artwork Hosting

Pokidex is a read-only viewer powered by public Pokémon data. To display Pokémon lists, details, Pokédex entries, type matchups, evolution chains, and images, the Application makes standard HTTPS requests directly from your device to:

- **PokéAPI** (`https://pokeapi.co/api/v2/`)
- **GitHub Raw Content / PokéAPI Sprites** (`https://raw.githubusercontent.com/PokeAPI/sprites/`)

When your device connects to these third-party services, standard technical network metadata (such as your **IP address**, **request timestamp**, and requested URL) may be processed by those services and their hosting/CDN providers under their own privacy policies. The Service Provider does **not** operate a backend server that receives, logs, or stores your IP address or search queries.

### 3. Local Caching on Your Device

The Application stores temporary data locally on your device—such as cached HTTP responses (up to 10 MB) and cached Pokémon images—solely to improve loading speed and reduce network usage. This data remains on your device and is not uploaded by the Application.

## Third-Party Services

The Application relies on the following third-party services, each governed by its own privacy policy:

- [Google Privacy Policy](https://policies.google.com/privacy)
- [Firebase Privacy and Security](https://firebase.google.com/support/privacy)
- [PokéAPI](https://pokeapi.co/)
- [GitHub Privacy Statement](https://docs.github.com/site-policy/privacy-policies/github-privacy-statement)

## Opt-Out, Data Retention, and Deletion

- **Stop collection:** You can stop all data collection at any time by uninstalling the Application using your device's standard uninstall process.
- **Clear local data:** You can clear cached responses and images at any time via Android **Settings → Apps → Pokidex → Storage & cache**.
- **Retention:** Crashlytics diagnostic reports are retained by Google in accordance with Firebase's standard retention period (typically up to 90 days) before automatic deletion. Because the Application does not maintain user accounts or collect direct personal information, there is no account-deletion workflow inside the app.
- **Questions or requests:** If you have a privacy request regarding diagnostic data, contact the Service Provider at **developervivekpanchal@gmail.com**.

## Children's Privacy

The Application does not knowingly collect personally identifiable information from children under the age of 13 (or the minimum age required in your jurisdiction). Because Pokidex does not include accounts, social features, advertising, or direct personal data collection, any automatic technical diagnostics are limited to crash and stability reporting as described above. If you believe a child has provided personal information to the Service Provider, please contact **developervivekpanchal@gmail.com** so it can be promptly removed.

## Security

All network communication performed by the Application—including requests to PokéAPI, sprite hosting, and Firebase Crashlytics—uses encrypted **HTTPS** connections. The Service Provider also disables debug-level HTTP and console logging in release builds.

## Changes to This Privacy Policy

This Privacy Policy may be updated periodically to reflect changes in the Application or applicable legal requirements. Updates will be posted on this page with a revised Effective Date.

## Contact Us

If you have any questions about this Privacy Policy or the Application's data practices, please contact:

- **Developer:** Vivek Panchal
- **Email:** developervivekpanchal@gmail.com
