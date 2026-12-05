package com.trozovka.pocketvdr.play

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.trozovka.pocketvdr.core.entitlement.EntitlementHost

/**
 * Installs the Google Play entitlement manager. Play Billing's purchase sheet needs a live
 * Activity, so the current resumed Activity is tracked here instead of changing shared :core
 * (same approach as the PocketMOBAlert Play build).
 */
class PlayApplication : Application() {
    private var resumedActivity: Activity? = null

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) { resumedActivity = activity }
            override fun onActivityPaused(activity: Activity) { if (resumedActivity === activity) resumedActivity = null }
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
        EntitlementHost.install(PlayEntitlementManager(this) { resumedActivity })
    }
}
