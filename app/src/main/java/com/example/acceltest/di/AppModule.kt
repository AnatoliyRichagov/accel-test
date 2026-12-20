package com.example.acceltest.di

import com.example.acceltest.core.time.DurationFormatter
import com.example.acceltest.core.time.SystemTimeSource
import com.example.acceltest.core.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Provides app-wide singletons: coroutine scopes, the [TimeSource], and the formatter.
 *
 * Every member is `lazy` so that a member is only created when it is actually requested; this
 * keeps the module safe to touch from plain JVM unit tests, where `Dispatchers.Main` is not
 * available.
 */
object AppModule {

    /** Scope for background work that must outlive a single screen. */
    val applicationScope: CoroutineScope by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    /** Scope for I/O bound background work (database and DataStore access). */
    val ioScope: CoroutineScope by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    /** System clock used by the domain layer. */
    val timeSource: TimeSource by lazy { SystemTimeSource() }

    /** Formatter turning elapsed milliseconds into `mm:ss.SSS`. */
    val durationFormatter: DurationFormatter by lazy { DurationFormatter }
}
