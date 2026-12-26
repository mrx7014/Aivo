package com.mrx7014.aivo.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.mrx7014.aivo.core.preferences.AppIconVariant

/**
 * Switches Aivo's launcher icon safely via Android `<activity-alias>` components.
 * Enables the selected alias BEFORE disabling other aliases so the launcher always sees
 * an active entry point.
 */
object AppIconManager {
    fun applyIcon(context: Context, variant: AppIconVariant) {
        val pm = context.packageManager
        val pkg = context.packageName

        // Enable target alias first to prevent transient removal from launchers
        val targetComponent = ComponentName(pkg, variant.aliasClassName)
        pm.setComponentEnabledSetting(
            targetComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )

        for (other in AppIconVariant.entries) {
            if (other == variant) continue
            val otherComponent = ComponentName(pkg, other.aliasClassName)
            val currentState = pm.getComponentEnabledSetting(otherComponent)
            if (currentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                pm.setComponentEnabledSetting(
                    otherComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
