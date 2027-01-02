package com.mrx7014.aivo

import android.app.Activity
import android.app.Application
import android.os.Bundle
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.atomic.AtomicInteger

@HiltAndroidApp
class AivoApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        com.mrx7014.aivo.core.crash.CrashLogManager.install(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivities.incrementAndGet()
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivities.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    companion object {
        private val startedActivities = AtomicInteger(0)

        val isAppInForeground: Boolean
            get() = startedActivities.get() > 0
    }
}
