Changes in Valence 1.0.1
=======================

Same code base version as 1.0.0 (version code 1), so the previous release can be installed over this one.

### Theme colour
* New "Theme colour" setting in the root of the settings: Standard, Monet, Red, Pink, Orange, Yellow, Green, Blue, Purple,
  Lilac. The accents of the interface follow the chosen hue; the launcher icon follows after a restart (one icon per
  colour, Monet takes the wallpaper colour on Android 12+).

### Branding
* New monolithic logo (a rounded speech bubble with the tail merged into its outline and two atoms) for the launcher,
  the welcome screen, the notification icon and the website.

### Interface
* Developer options and feature flags moved to string resources; every user-facing string translated into Russian.
* Notification accent colour matches the app; the room list top bar uses an accent scrim.
* «Several accounts» and «Black theme» are enabled by default (still switchable in the developer options).
* The splash screen is the plain upstream one (no logo).

### Notifications
* The UnifiedPush distributor gets up to 90 s to register instead of 30 s, and a timeout no longer shows an error dialog.
* The «push provider» section of the notification settings is hidden when no UnifiedPush distributor is installed (the
  app then polls in the background); the troubleshoot "push gateway" test is translated.

### Build
* Release APKs are built unsigned; they are signed separately before publication.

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
