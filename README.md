# Valence

**Valence** is a fast, lightweight, open-source [Matrix](https://matrix.org/) client for Android: an independent fork of
[Element X](https://github.com/element-hq/element-x-android) with no analytics, no automatic crash reporting and no
Google services.

* Website: <https://rezvorck.ru/valence/>
* Downloads: [GitHub Releases](https://github.com/rezvorck/valence-android/releases) (APK per ABI, plus a universal one)
* Support: Telegram [@rezvorck](https://t.me/rezvorck), Matrix [@rezvorck:matrix.org](https://matrix.to/#/@rezvorck:matrix.org),
  rezvorck@gmail.com · bugs and feature requests in [issues](https://github.com/rezvorck/valence-android/issues)
* Changelog: [CHANGES.md](CHANGES.md)

## Table of contents

<!--- TOC -->

* [Differences from Element X](#differences-from-element-x)
* [Building](#building)
* [Contributing](#contributing)
* [License](#license)

<!--- END -->

## Differences from Element X

* **Identity.** Application ID and OAuth redirect scheme `ru.rezvorck.valence` (the reverse-DNS of the website), app name
  "Valence", version `1.0.1`, a single FOSS build: no gplay/fdroid/nightly variants and no Enterprise code.
* **Privacy.** PostHog, Sentry and Firebase are removed. Push notifications use UnifiedPush only; without a distributor
  app installed, Valence simply polls in the background. "Report a bug" never uploads anything by itself: it opens the
  Android share sheet with the report text and, at your choice, logs, the crash log, a screenshot and the push rules.
* **Lighter.** The experimental native calls and the MapLibre maps are gone (location sharing uses static map images when a
  provider is configured and external map apps otherwise), as are the CI-only test modules. The embedded Element Call stays.
* **Branding.** Valence launcher icons, welcome screen logo, sky-blue accents and a fully translated Russian interface.

## Building

Requirements: JDK 21 and Android SDK platform 37 (`local.properties` → `sdk.dir`), or Android Studio. From the repository
root:

```sh
./gradlew assembleDebug      # app/build/outputs/apk/debug/
./gradlew assembleRelease    # app/build/outputs/apk/release/ — R8, unsigned (sign it yourself)
```

APKs are produced for `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` and a universal one. Release builds are minified and left
**unsigned** (`app-*-release-unsigned.apk`): sign them yourself, e.g. `apksigner sign --ks release.jks --out app-signed.apk app-unsigned.apk`.
For quick on-device checks build the debug variant (`assembleDebug`, a few minutes). `gradle.properties` caps the Gradle
daemon at 5 GB with the Kotlin compiler running in-process, tuned for building on a phone with the
[Gradle Android Builder](https://github.com/rezvorck/gradle-android-builder) plugin; on a machine with more memory raise
`org.gradle.jvmargs` to speed things up.

## Contributing

Code conventions, the module layout and the rules for pull requests are in [AGENTS.md](AGENTS.md). English strings live in
`values/localazy.xml` (new ones in `values/temporary.xml`), translations in `values-<lang>/translations.xml`; keep `%1$s`
placeholders intact. Bug reports may contain Matrix IDs but never message content or credentials.

## License

AGPL-3.0-only, see [LICENSE](LICENSE) and [LICENSE-COMMERCIAL](LICENSE-COMMERCIAL) for the upstream notices. Based on
Element X © Element Creations Ltd. / New Vector Ltd., fork changes © rezvorck — see [AUTHORS.md](AUTHORS.md). Valence is not
affiliated with Element Creations Ltd.; Element and Element X are trademarks of their respective owners.
