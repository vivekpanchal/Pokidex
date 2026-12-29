# Pokidex

An Android Pokédex app built with **Jetpack Compose**, **Material 3**, and **Clean Architecture**, powered by [PokéAPI v2](https://pokeapi.co/api/v2/).

> **Current Version:** `1.2.0` (`versionCode = 5`) · `minSdk 24` · `targetSdk 36` · `compileSdk 37`

## Features

- **Pokédex Device UI** – Custom Pokédex shell, lens header, opening animation, scan reveal, and typewriter entry text.
- **Paginated List & Search** – Infinite scrolling Pokémon list via Paging 3 with search by name or Pokédex number.
- **Rich Detail Screen** – Shared-element transitions from list to detail featuring:
  - Official artwork with animated per-type backgrounds
  - Pokédex entry & species category
  - Height, weight, and abilities (including hidden abilities)
  - Visual base stats bars (`HP`, `Attack`, `Defense`, `Sp. Atk`, `Sp. Def`, `Speed`)
  - Type matchups (weaknesses, resistances, and immunities with `4×`, `2×`, `½×`, `¼×`, and `0×` multipliers)
- **Interactive Evolution Chain** – Horizontally scrollable evolution chain showing evolution triggers (level, item, trade, friendship, affection, known move/type, location, time of day) where tapping any Pokémon opens its detail screen.
- **Edge-to-Edge & Release Hardening** – `enableEdgeToEdge` enabled out of the box, R8 minification enabled for release builds, Firebase Crashlytics integration, and debug-only logging (`Timber` and `HttpLoggingInterceptor` gated by `BuildConfig.DEBUG`).

## Tech Stack

| Category | Libraries / Tools |
| :--- | :--- |
| Language & Build | Kotlin `2.4.21`, AGP `9.5.1`, Gradle `9.9.0`, JDK `17`, KSP |
| UI | Jetpack Compose (BOM `2026.09.00`), Material 3, AndroidX Palette |
| Navigation | Navigation Compose `2.8.8` with Shared Element Transitions |
| Architecture | MVVM + Clean Architecture (`data` / `domain` / `presentation`) |
| DI | Hilt `2.60.1` (`hilt-navigation-compose`) |
| Async & Paging | Kotlin Coroutines `1.9.0`, Paging `3.3.6` |
| Networking & JSON | Retrofit `3.0.0`, OkHttp `4.12.0` (with HTTP cache), Moshi `1.15.2` (codegen) |
| Images | Coil Compose `2.7.0` |
| Observability | Firebase Crashlytics `19.4.1`, Timber `5.0.1` |
| Testing | JUnit 4, `kotlinx-coroutines-test`, Espresso, Compose UI Test |

## Project Structure

```text
app/src/main/java/com/vivek/pokidex/
├── PokeDexApp.kt
├── di/
│   ├── ApplicationModule.kt
│   ├── NetworkModule.kt
│   └── RepoModule.kt
├── data/
│   ├── remote/
│   │   ├── ApiService.kt
│   │   ├── Endpoints.kt
│   │   ├── PokemonPagingSource.kt
│   │   └── models/
│   └── repository/
│       └── PokemonRepositoryIml.kt
├── domain/
│   ├── model/          # Pokemon, SpeciesInfo, Evolution, TypeMatchups, PokemonSearch
│   ├── repository/
│   │   └── PokemonRepository.kt
│   └── usecase/        # GetPokemon, SearchPokemon, GetPokemonDetail,
│                       # GetPokemonSpecies, GetEvolutionChain, GetTypeMatchups
└── presentation/
    ├── MainActivity.kt
    ├── navigation/     # NavHost & shared transition wiring
    ├── viewModel/      # PokemonViewModel, PokemonDetailViewModel, DetailUiState
    └── ui/
        ├── screen/     # Screen, PokemonListScreen, PokemonDetailScreen
        ├── components/ # PokedexShell, PokedexOpening, TypeBackground,
        │               # EvolutionChainSection, TypeMatchupSection, StatBar, ...
        └── theme/      # Color, Type, Shape, Spacing, Motion, Contrast, PokemonType
```

## Getting Started

### Prerequisites

- Android Studio (latest stable supporting AGP `9.5.1`)
- JDK `17`
- Android SDK with API `37` installed

### Setup & Run

```sh
git clone https://github.com/vivekpanchal/Pokidex.git
cd Pokidex
```

Open the project in Android Studio, let Gradle sync, and run the `app` configuration on an emulator or device.

### Useful Gradle Commands

```sh
# Run local unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Build minified release App Bundle (.aab)
./gradlew :app:bundleRelease
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

## Release & Play Store Checklist

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts` (and ensure `targetSdk` meets current Google Play requirements).
2. Run `./gradlew :app:testDebugUnitTest` and verify CI passes on `main`.
3. In Android Studio, select **Build → Generate Signed App Bundle / APK…**, choose **Android App Bundle**, and sign with the upload keystore for `com.vivek.pokidex`.
4. Smoke-test the minified release build on a device/emulator (list, search, detail, evolution navigation, edge-to-edge insets, predictive back).
5. Upload `app/release/app-release.aab` in Google Play Console (Internal testing first recommended) and verify release notes and Data safety / privacy policy.

## CI

GitHub Actions (`.github/workflows/android.yml`) runs `./gradlew build` with JDK 17 on pushes and pull requests targeting `main`.

## Privacy Policy

See [`docs/privacy_policy.md`](docs/privacy_policy.md).

## Credits

- Pokémon data and artwork provided by [PokéAPI](https://pokeapi.co/).
- Pokémon and Pokémon character names are trademarks of Nintendo, Creatures Inc., and GAME FREAK inc. This project is fan-made and not affiliated with them.

## License

MIT License.
