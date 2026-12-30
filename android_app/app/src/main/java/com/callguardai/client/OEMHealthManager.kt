package com.callguardai.client

import android.content.Context
import android.os.Build
import android.os.PowerManager

data class OEMSurvivalStatus(
    val brandName: String,
    val modelName: String,
    val isBatteryOptimizationIgnored: Boolean,
    val setupChecklist: List<String>,
)

object OEMHealthManager {
    fun getDeviceStatus(context: Context): OEMSurvivalStatus {
        val brand = Build.MANUFACTURER.uppercase()
        val model = Build.MODEL
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isIgnored = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false

        val checklist = when {
            brand.contains("INFINIX") || brand.contains("TECNO") || brand.contains("TRANSSION") -> listOf(
                "Enable Autostart in XOS Settings",
                "Set Battery Optimization to 'Unrestricted'",
                "Lock CallGuard AI in Recent Apps menu",
                "Allow Display over other apps",
            )

            brand.contains("XIAOMI") || brand.contains("REDMI") || brand.contains("POCO") -> listOf(
                "Enable Autostart in Security app",
                "Set Battery saver to 'No restrictions'",
                "Lock app in Recents screen",
                "Enable Display pop-up windows in background",
            )

            brand.contains("SAMSUNG") -> listOf(
                "Turn off 'Put unused apps to sleep'",
                "Add CallGuard AI to 'Never sleeping apps'",
                "Set Battery to 'Unrestricted'",
            )

            else -> listOf(
                "Set Battery usage to 'Unrestricted'",
                "Enable Display over other apps",
                "Allow background activity",
            )
        }

        return OEMSurvivalStatus(
            brandName = brand,
            modelName = model,
            isBatteryOptimizationIgnored = isIgnored,
            setupChecklist = checklist,
        )
    }
}
