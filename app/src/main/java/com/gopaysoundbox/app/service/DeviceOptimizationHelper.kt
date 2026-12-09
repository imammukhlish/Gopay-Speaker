package com.gopaysoundbox.app.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

enum class DeviceBrand {
    XIAOMI,
    SAMSUNG,
    OPPO_REALME_ONEPLUS,
    VIVO,
    TRANSSION,
    HUAWEI_HONOR,
    ASUS,
    GENERIC
}

data class OemGuideInfo(
    val brand: DeviceBrand,
    val sectionTitle: String,
    val actionTitle: String,
    val actionSubtitle: String
)

/**
 * Detects device OEM brand and opens the appropriate autostart / background-keep-alive
 * settings screen across Xiaomi, Samsung, OPPO/Realme/OnePlus, Vivo, Infinix/Tecno/Itel,
 * Huawei/Honor, Asus, and stock Android devices.
 */
object DeviceOptimizationHelper {

    fun detectBrand(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty()
    ): DeviceBrand {
        val id = "$manufacturer $brand".lowercase()
        return when {
            id.contains("xiaomi") || id.contains("redmi") || id.contains("poco") -> DeviceBrand.XIAOMI
            id.contains("samsung") -> DeviceBrand.SAMSUNG
            id.contains("oppo") || id.contains("realme") || id.contains("oneplus") -> DeviceBrand.OPPO_REALME_ONEPLUS
            id.contains("vivo") || id.contains("iqoo") -> DeviceBrand.VIVO
            id.contains("infinix") || id.contains("tecno") || id.contains("itel") -> DeviceBrand.TRANSSION
            id.contains("huawei") || id.contains("honor") -> DeviceBrand.HUAWEI_HONOR
            id.contains("asus") -> DeviceBrand.ASUS
            else -> DeviceBrand.GENERIC
        }
    }

    fun getGuideInfo(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty()
    ): OemGuideInfo {
        return when (detectBrand(manufacturer, brand)) {
            DeviceBrand.XIAOMI -> OemGuideInfo(
                brand = DeviceBrand.XIAOMI,
                sectionTitle = "Keandalan Anti-Mati (Xiaomi / MIUI)",
                actionTitle = "Autostart MIUI & Kunci Recent Apps",
                actionSubtitle = "Aktifkan Mulai Otomatis (Autostart) & kunci aplikasi di Recent Apps."
            )
            DeviceBrand.SAMSUNG -> OemGuideInfo(
                brand = DeviceBrand.SAMSUNG,
                sectionTitle = "Keandalan Anti-Mati (Samsung One UI)",
                actionTitle = "Baterai Tidak Dibatasi & Never Sleeping",
                actionSubtitle = "Buka Info Aplikasi -> Baterai -> pilih 'Tidak dibatasi' (Unrestricted)."
            )
            DeviceBrand.OPPO_REALME_ONEPLUS -> OemGuideInfo(
                brand = DeviceBrand.OPPO_REALME_ONEPLUS,
                sectionTitle = "Keandalan Anti-Mati (OPPO / Realme / OnePlus)",
                actionTitle = "Izinkan Aktivitas Latar Belakang & Auto-Launch",
                actionSubtitle = "Aktifkan Auto-launch & izinkan berjalan di latar belakang pada menu Baterai."
            )
            DeviceBrand.VIVO -> OemGuideInfo(
                brand = DeviceBrand.VIVO,
                sectionTitle = "Keandalan Anti-Mati (Vivo / iQOO)",
                actionTitle = "Autostart & Daya Latar Belakang Tinggi",
                actionSubtitle = "Aktifkan Autostart & izinkan konsumsi daya latar belakang tinggi."
            )
            DeviceBrand.TRANSSION -> OemGuideInfo(
                brand = DeviceBrand.TRANSSION,
                sectionTitle = "Keandalan Anti-Mati (Infinix / Tecno / Itel)",
                actionTitle = "Auto-Start Phone Master",
                actionSubtitle = "Aktifkan Auto-start untuk aplikasi ini di Phone Master & kunci di Recent Apps."
            )
            DeviceBrand.HUAWEI_HONOR -> OemGuideInfo(
                brand = DeviceBrand.HUAWEI_HONOR,
                sectionTitle = "Keandalan Anti-Mati (Huawei / Honor)",
                actionTitle = "App Launch (Kelola Manual)",
                actionSubtitle = "Ubah App Launch ke Manual & aktifkan Auto-launch + Run in background."
            )
            DeviceBrand.ASUS -> OemGuideInfo(
                brand = DeviceBrand.ASUS,
                sectionTitle = "Keandalan Anti-Mati (ASUS)",
                actionTitle = "Auto-Start Manager",
                actionSubtitle = "Izinkan aplikasi di Auto-start Manager agar tidak berhenti di latar belakang."
            )
            DeviceBrand.GENERIC -> OemGuideInfo(
                brand = DeviceBrand.GENERIC,
                sectionTitle = "Keandalan Anti-Mati (Android)",
                actionTitle = "Pengaturan Baterai & Latar Belakang",
                actionSubtitle = "Pastikan izin latar belakang tidak dibatasi & baterai di-set Unrestricted."
            )
        }
    }

    fun openOemBackgroundSettings(context: Context) {
        val brand = detectBrand()
        val candidates = intentsForBrand(brand, context.packageName)
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        openAppDetailsSettings(context)
    }

    private fun intentsForBrand(brand: DeviceBrand, packageName: String): List<Intent> {
        return when (brand) {
            DeviceBrand.XIAOMI -> listOf(
                componentIntent("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                componentIntent("com.miui.securitycenter", "com.miui.powercenter.PowerSettings")
            )
            DeviceBrand.SAMSUNG -> listOf(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                },
                componentIntent("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                componentIntent("com.samsung.android.sm", "com.samsung.android.sm.battery.ui.BatteryActivity")
            )
            DeviceBrand.OPPO_REALME_ONEPLUS -> listOf(
                componentIntent("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                componentIntent("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                componentIntent("com.oplus.safecenter", "com.oplus.safecenter.startupapp.StartupAppListActivity"),
                componentIntent("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")
            )
            DeviceBrand.VIVO -> listOf(
                componentIntent("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
                componentIntent("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
                componentIntent("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
            )
            DeviceBrand.TRANSSION -> listOf(
                componentIntent("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
                componentIntent("com.itel.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity")
            )
            DeviceBrand.HUAWEI_HONOR -> listOf(
                componentIntent("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                componentIntent("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")
            )
            DeviceBrand.ASUS -> listOf(
                componentIntent("com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity")
            )
            DeviceBrand.GENERIC -> emptyList()
        }
    }

    private fun componentIntent(pkg: String, cls: String): Intent {
        return Intent().setComponent(ComponentName(pkg, cls))
    }

    private fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
