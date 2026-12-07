Changes in Valence 1.0.0
========================

First release of the fork, based on Element X 26.12.0.

### Identity
* Package, application ID and OAuth redirect scheme `ru.rezvorck.valence`, app name «Valence», version 1.0.0.
* Valence launcher icons (adaptive, round and regular legacy WebP icons), welcome screen logo and sky-blue colour scheme.
* OAuth client metadata points to https://rezvorck.ru/valence/.

### Privacy
* Removed PostHog, Sentry and Firebase; push notifications use UnifiedPush only.
* «Report a problem» shares the report (with optional logs) through the Android share sheet instead of uploading it.

### Simplification
* Single FOSS build: no gplay/fdroid flavours, no nightly build type, no Enterprise build.
* Removed the experimental native calls, MapLibre (location sharing uses static map images and external map apps), and the
  screenshot/quality test modules of the upstream CI.

### Build
* Gradle memory settings for building on a phone, SQLDelight compatibility overlay for the musl build host, project cleanup
  (upstream docs, release scripts, CI and store metadata removed).
