package com.testerplatform.sdk

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

// يرصد دخول التطبيق للمقدّمة وخروجه — كل دورة = جلسة.
internal class SessionTracker(
    private val onSession: (durationMs: Long, screens: Int) -> Unit
) : DefaultLifecycleObserver {

    private var startedAt = 0L
    private var screenCount = 0

    override fun onStart(owner: LifecycleOwner) {
        startedAt = SystemClock.elapsedRealtime()
        screenCount = 0
    }

    override fun onStop(owner: LifecycleOwner) {
        if (startedAt == 0L) return
        val duration = SystemClock.elapsedRealtime() - startedAt
        startedAt = 0L
        onSession(duration, screenCount)
    }

    fun incScreen() { screenCount++ }
}
