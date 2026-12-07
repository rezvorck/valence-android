<!-- Copyright (c) 2026 rezvorck (Valence), SPDX-License-Identifier: AGPL-3.0-only -->

# Build compatibility overlays

## `sqlite-jdbc-linux-android-aarch64-musl.jar`

SQLDelight (`app.cash.sqldelight`) compiles `.sqm` migrations by replaying them through `org.xerial:sqlite-jdbc`,
a JDBC driver with a native SQLite library for every platform. On the musl-based Alpine environment that Gradle Android
Builder runs on a phone, the driver detects an Android host (its Termux detection sees `/system` from inside the proot),
so it looks for `org/sqlite/native/Linux-Android/aarch64/libsqlitejdbc.so`, which does not exist in the driver, and the
`generate*DatabaseInterface` tasks fail with `UnsatisfiedLinkError: no sqlitejdbc in java.library.path`.

This jar contains exactly that file, the musl aarch64 build bundled with the driver itself (`Linux-Musl/aarch64`).
`extension.SqlDelightCompat.kt` adds it to the classpath of every SQLDelight worker task. The driver extracts the library
to a unique temporary file per worker, which keeps it working for the several classloader-isolated workers a build runs.
Everywhere else the jar is never read: the lookup only happens on such hosts.

Regenerate it with the same `libsqlitejdbc.so` taken from `migration-env-<version>.jar` on the Gradle cache:

```sh
unzip -p migration-env-2.4.1.jar org/sqlite/native/Linux-Musl/aarch64/libsqlitejdbc.so > libsqlitejdbc.so
mkdir -p org/sqlite/native/Linux-Android/aarch64 && cp libsqlitejdbc.so org/sqlite/native/Linux-Android/aarch64/
jar --create --file=sqlite-jdbc-linux-android-aarch64-musl.jar org/sqlite/native/Linux-Android/aarch64/libsqlitejdbc.so
```
