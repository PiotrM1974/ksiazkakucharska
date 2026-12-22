package pl.ksiazkakucharska.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private fun Context.openScreen(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

internal fun Context.homeSettings() {
    if (!openScreen(Intent(Settings.ACTION_HOME_SETTINGS)) && !openScreen(Intent(Settings.ACTION_SETTINGS))) {
        Toast.makeText(this, "Otwórz ustawienia ekranu startowego w systemie.", Toast.LENGTH_LONG).show()
    }
}

@Composable
internal fun TabletHome() {
    val context = LocalContext.current
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val pm = context.packageManager
    val current = pm.resolveActivity(home, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
    val isHome = current?.packageName == context.packageName
    val desktop = pm.queryIntentActivities(home, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        .map { it.activityInfo }
        .firstOrNull {
            it.exported && it.packageName != context.packageName && it.packageName != "android" &&
                it.packageName != "com.android.settings" &&
                it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
        }
    Text("Ekran startowy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Text(if (isHome) "Po uruchomieniu i odblokowaniu urządzenia otworzy się Książka Kucharska."
        else "Aby książka otwierała się po uruchomieniu urządzenia, wybierz ją jako ekran startowy.")
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isHome && desktop != null) OutlinedButton(onClick = {
            val intent = Intent(home).setClassName(desktop.packageName, desktop.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            if (!context.openScreen(intent)) context.homeSettings()
        }) {
            Text(if (desktop.packageName == "com.sec.android.app.launcher") "Pulpit Samsunga" else "Pulpit urządzenia")
        }
        OutlinedButton(onClick = { context.homeSettings() }) { Text("Zmień ekran startowy") }
    }
}
