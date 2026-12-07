/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2022-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package ru.rezvorck.valence

import android.app.Application
import android.os.StrictMode
import androidx.compose.material3.ComposeMaterial3Flags.isAnchoredDraggableComponentsStrictOffsetCheckEnabled
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.startup.AppInitializer
import androidx.work.Configuration
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.createGraphFactory
import io.element.android.features.rageshake.api.logs.ApplicationInfoLogger
import io.element.android.libraries.architecture.bindings
import io.element.android.libraries.di.DependencyInjectionGraphOwner
import io.element.android.libraries.workmanager.api.di.MetroWorkerFactory
import ru.rezvorck.valence.di.AppBindings
import ru.rezvorck.valence.di.AppGraph
import ru.rezvorck.valence.di.ApplicationBindings
import ru.rezvorck.valence.initializer.CacheCleanerInitializer
import ru.rezvorck.valence.initializer.CrashInitializer
import ru.rezvorck.valence.initializer.PlatformInitializer

class ValenceApplication : Application(),
    DependencyInjectionGraphOwner,
    Configuration.Provider {
    override val graph: AppGraph = createGraphFactory<AppGraph.Factory>().create(this)

    override val workManagerConfiguration: Configuration = Configuration.Builder()
        .setWorkerFactory(MetroWorkerFactory(graph.workerProviders))
        .build()

    @Inject lateinit var applicationInfoLogger: ApplicationInfoLogger

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate() {
        super.onCreate()

        enableStrictMode()

        AppInitializer.getInstance(this).apply {
            initializeComponent(CrashInitializer::class.java)
            initializeComponent(PlatformInitializer::class.java)
            initializeComponent(CacheCleanerInitializer::class.java)
        }

        bindings<ApplicationBindings>().inject(this)
        applicationInfoLogger.log()

        // Disable the strict offset check for anchored draggable components, as it can cause issues with bottom sheets.
        // Remove once https://issuetracker.google.com/issues/477038695 is fixed.
        isAnchoredDraggableComponentsStrictOffsetCheckEnabled = false
    }

    private fun enableStrictMode() {
        // Workaround to avoid NetworkOnMainThreadException when using the network on the main thread.
        // This is a temporary solution to rustls doing the certificate verification using blocking network requests.
        // It should be removed once the underlying issue is fixed.
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectNetwork()
                .penaltyLog()
                .build()
        )
    }
}
