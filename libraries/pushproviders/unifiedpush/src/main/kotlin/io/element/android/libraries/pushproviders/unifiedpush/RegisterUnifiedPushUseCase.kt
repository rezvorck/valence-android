/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.unifiedpush

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import io.element.android.libraries.di.annotations.ApplicationContext
import io.element.android.libraries.matrix.api.core.SessionId
import io.element.android.libraries.pushproviders.api.Distributor
import io.element.android.libraries.pushproviders.unifiedpush.registration.EndpointRegistrationHandler
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.unifiedpush.android.connector.UnifiedPush
import timber.log.Timber
import kotlin.time.Duration.Companion.seconds

interface RegisterUnifiedPushUseCase {
    suspend fun execute(distributor: Distributor, clientSecret: String, sessionId: SessionId): Result<Unit>
}

@ContributesBinding(AppScope::class)
class DefaultRegisterUnifiedPushUseCase(
    @ApplicationContext private val context: Context,
    private val endpointRegistrationHandler: EndpointRegistrationHandler,
) : RegisterUnifiedPushUseCase {
    override suspend fun execute(distributor: Distributor, clientSecret: String, sessionId: SessionId): Result<Unit> {
        UnifiedPush.saveDistributor(context, distributor.value)
        // Wait for VectorUnifiedPushMessagingReceiver.onNewEndpoint to proceed. A distributor can take longer than one
        // wait window to register with its own server (ntfy retries on its schedule), so the wait is repeated a few times
        // before giving up. If the endpoint arrives even later, onNewEndpoint still registers the pusher.
        repeat(MAX_ATTEMPTS - 1) {
            val result = registerAndAwaitEndpoint(clientSecret, sessionId)
            if (result.isSuccess || result.exceptionOrNull() !is TimeoutCancellationException) {
                return result
            }
            Timber.w("Distributor ${distributor.name} did not answer within $WAIT_PER_ATTEMPT, retrying")
        }
        return registerAndAwaitEndpoint(clientSecret, sessionId)
    }

    private suspend fun registerAndAwaitEndpoint(clientSecret: String, sessionId: SessionId): Result<Unit> {
        // This will trigger the callback
        // VectorUnifiedPushMessagingReceiver.onNewEndpoint
        UnifiedPush.register(context = context, instance = clientSecret, messageForDistributor = sessionId.value)
        // The TimeoutCancellationException thrown by withTimeout is expected to be caught here and returned as a failure.
        @Suppress("RunCatchingNotAllowed", "SuspendFunSwallowedCancellation")
        return runCatching {
            withTimeout(WAIT_PER_ATTEMPT) {
                val result = endpointRegistrationHandler.state
                    .filter { it.clientSecret == clientSecret }
                    .first()
                    .result
                result.getOrThrow()
            }
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
        val WAIT_PER_ATTEMPT = 30.seconds
    }
}
