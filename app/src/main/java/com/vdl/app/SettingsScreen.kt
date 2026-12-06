package com.vdl.app

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title, color = c.primary, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 4.dp)
        )
        Panel(content = content)
    }
}

@Composable
private fun Divider() {
    Row(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant)) { }
}

@Composable
private fun SettingRow(
    title: String, subtitle: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}
) {
    val c = MaterialTheme.colorScheme
    val base = if (onClick != null) Modifier.fillMaxWidth().clickable(onClick = onClick) else Modifier.fillMaxWidth()
    Row(base.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        trailing()
    }
}

@Composable
private fun ChipsRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    val items by Store.items.collectAsState()

    var theme by remember { mutableIntStateOf(ThemeState.mode) }
    var quality by remember { mutableIntStateOf(Prefs.q) }
    var afmt by remember { mutableStateOf(Prefs.afmt) }
    var wifi by remember { mutableStateOf(Prefs.wifiOnly) }
    var fallback by remember { mutableStateOf(Prefs.fallback) }
    var signedIn by remember { mutableStateOf(Engine.hasSession(ctx)) }
    var updating by remember { mutableStateOf(false) }
    var lastUpdate by remember { mutableStateOf(Prefs.lastUpdate) }
    var confirmClear by remember { mutableStateOf(false) }

    val login = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        signedIn = Engine.hasSession(ctx)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Section("المظهر") {
            Column(Modifier.padding(12.dp)) {
                Toggle(
                    listOf("تلقائي" to Icons.Rounded.BrightnessAuto, "نهاري" to Icons.Rounded.LightMode, "ليلي" to Icons.Rounded.DarkMode),
                    theme
                ) {
                    theme = it
                    ThemeState.mode = it
                    Prefs.theme = it
                }
            }
        }

        Section("التنزيلات") {
            SettingRow("الجودة الافتراضية")
            ChipsRow {
                listOf(99999 to "الأعلى", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p").forEach { (v, label) ->
                    FilterChip(selected = quality == v, onClick = { quality = v; Prefs.q = v }, label = { Text(label) })
                }
            }
            Divider()
            SettingRow("صيغة الصوت")
            ChipsRow {
                listOf("mp3" to "MP3", "m4a" to "M4A").forEach { (v, label) ->
                    FilterChip(selected = afmt == v, onClick = { afmt = v; Prefs.afmt = v }, label = { Text(label) })
                }
            }
            Divider()
            SettingRow("الواي فاي فقط", "منع التنزيل عبر بيانات الجوال", onClick = { wifi = !wifi; Prefs.wifiOnly = wifi }) {
                Switch(checked = wifi, onCheckedChange = { wifi = it; Prefs.wifiOnly = it })
            }
        }

        Section("الحساب") {
            SettingRow(
                "حساب يوتيوب",
                if (signedIn) "متصل" else "غير متصل",
                onClick = if (signedIn) null else ({ login.launch(Intent(ctx, LoginActivity::class.java)) })
            ) {
                if (signedIn) TextButton(onClick = { Engine.clearSession(ctx); signedIn = false }) { Text("تسجيل الخروج") }
                else TextButton(onClick = { login.launch(Intent(ctx, LoginActivity::class.java)) }) { Text("تسجيل الدخول") }
            }
        }

        Section("التخزين") {
            SettingRow("مجلد التنزيلات", "$FOLDER_LABEL/$SUB_VIDEO\n$FOLDER_LABEL/$SUB_AUDIO") {
                TextButton(onClick = { openFolder(ctx) }) { Text("فتح") }
            }
            Divider()
            SettingRow("سجل التنزيلات", "${items.size} عنصر") {
                TextButton(enabled = items.isNotEmpty(), onClick = { confirmClear = true }) { Text("مسح") }
            }
            Divider()
            SettingRow("الملفات المؤقتة") {
                TextButton(onClick = {
                    if (Engine.tasks.value.any { it.st == St.RUNNING }) {
                        Toast.makeText(ctx, "انتظر انتهاء التنزيلات الجارية.", Toast.LENGTH_SHORT).show()
                    } else {
                        Engine.clearTemp(ctx)
                        Toast.makeText(ctx, "تم التفريغ", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("تفريغ") }
            }
        }

        Section("المحرّك") {
            SettingRow(
                "تحديث المحرّك",
                if (lastUpdate > 0) "آخر تحديث: " + SimpleDateFormat("d MMM yyyy HH:mm", Locale.getDefault()).format(Date(lastUpdate)) else "لم يُحدَّث بعد"
            ) {
                if (updating) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else TextButton(onClick = {
                    if (!Engine.online(ctx)) {
                        Toast.makeText(ctx, "لا يوجد اتصال بالإنترنت.", Toast.LENGTH_SHORT).show()
                    } else {
                        updating = true
                        scope.launch(Dispatchers.Main) {
                            val msg = Engine.update(ctx)
                            updating = false
                            lastUpdate = Prefs.lastUpdate
                            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text("تحديث") }
            }
            Divider()
            SettingRow(
                "خدمة بديلة لتيك توك", "تُستخدم عند فشل التحميل المباشر، ويُرسل إليها رابط المنشور فقط.",
                onClick = { fallback = !fallback; Prefs.fallback = fallback; Engine.clearCache() }
            ) {
                Switch(checked = fallback, onCheckedChange = { fallback = it; Prefs.fallback = it; Engine.clearCache() })
            }
        }

        Section("حول التطبيق") {
            val version = remember {
                try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
            }
            SettingRow("الإصدار", version)
            Divider()
            SettingRow("تقرير التشخيص", "للإبلاغ عن مشكلة") {
                TextButton(onClick = {
                    clip.setText(AnnotatedString(Engine.diagnostics()))
                    Toast.makeText(ctx, "تم النسخ", Toast.LENGTH_SHORT).show()
                }) { Text("نسخ") }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("مسح سجل التنزيلات؟") },
            text = { Text("يُحذف السجل من التطبيق فقط، وتبقى الملفات في مجلد التنزيلات.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    scope.launch(Dispatchers.IO) { Store.clearAll() }
                }) { Text("مسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("إلغاء") } }
        )
    }
}
