/*
 * Copyright (c) 2026 rezvorck (Valence)
 *
 * SPDX-License-Identifier: AGPL-3.0-only
 * Please see the LICENSE file in the repository root for full details.
 */

package extension

import org.gradle.api.Project
import org.gradle.api.Task
import com.android.build.api.variant.AndroidComponentsExtension
import org.gradle.api.file.ConfigurableFileCollection

private const val SQLDELIGHT_PLUGIN_ID = "app.cash.sqldelight"
private const val SQLDELIGHT_WORKER_TASK = "app.cash.sqldelight.gradle.SqlDelightWorkerTask"
private const val OVERLAY_JAR = "gradle/compat/sqlite-jdbc-linux-android-aarch64-musl.jar"

/**
 * SQLDelight replays the `sqldelight` migrations of a database through sqlite-jdbc, whose native library lookup picks the
 * `Linux-Android` folder on a musl host that looks like Android (the Termux detection sees `/system` from inside a proot).
 * The driver does not ship that folder, so the task fails with `UnsatisfiedLinkError: no sqlitejdbc`. The overlay jar
 * provides the musl aarch64 library under that path. It is inert everywhere else, since the lookup only happens on such
 * hosts, and the library extracted from a jar gets a unique file per Gradle worker, which a JVM needs since it only loads a
 * native library once per classloader. See gradle/compat/README.md.
 */
private fun Task.isSqlDelightWorkerTask(): Boolean {
    var clazz: Class<*>? = javaClass
    while (clazz != null) {
        if (clazz.name == SQLDELIGHT_WORKER_TASK) return true
        clazz = clazz.superclass
    }
    return false
}

fun Project.configureSqlDelightCompat() {
    val overlay = rootDir.resolve(OVERLAY_JAR)
    fun configure() {
        tasks.matching { it.isSqlDelightWorkerTask() }.configureEach {
            @Suppress("UNCHECKED_CAST")
            val classpath = javaClass.getMethod("getClasspath").invoke(this) as ConfigurableFileCollection
            classpath.from(overlay)
        }
    }
    pluginManager.withPlugin(SQLDELIGHT_PLUGIN_ID) {
        // SQLDelight sets the classpath of its tasks in an `afterEvaluate` (and in `finalizeDsl` with the Android plugins),
        // both registered when it is applied, so before this callback: register the same hooks after them, so that the
        // overlay is added once the classpath has been built and is not overwritten.
        afterEvaluate { configure() }
        pluginManager.withPlugin("com.android.base") {
            @Suppress("UNCHECKED_CAST")
            val androidComponents = extensions.findByName("androidComponents") as? AndroidComponentsExtension<Any, Any, Any>
            androidComponents?.finalizeDsl { configure() }
        }
    }
}
