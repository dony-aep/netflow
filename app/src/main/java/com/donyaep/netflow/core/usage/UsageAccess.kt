package com.donyaep.netflow.core.usage

import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings

/** «Acceso a datos de uso»: lo concede el usuario en Ajustes, no con un diálogo de permiso. */
fun Context.hasUsageAccess(): Boolean {
    val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
    } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

fun Context.openUsageAccessSettings() {
    val general = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    val ownEntry = Intent(general).setData(Uri.fromParts("package", packageName, null))
    try {
        startActivity(ownEntry)
    } catch (_: ActivityNotFoundException) {
        // Algunos fabricantes solo admiten la lista general, sin la ficha de cada app.
        startActivity(general)
    }
}

fun Context.openAppInfo() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
    )
}
