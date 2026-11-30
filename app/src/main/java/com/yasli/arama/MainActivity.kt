package com.yasli.arama

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Kurulum adımları; sırayla ilk eksik olan gösterilir. */
private enum class Step { DIALER, PERMISSIONS, FULL_SCREEN, XIAOMI }

/**
 * Kurulum ekranı: varsayılan telefon uygulaması, izinler ve kilit ekranında açılma.
 * ACTION_DIAL ile gelirse numarayı arar. Kurulum tamamsa hiçbir şey göstermeden kapanır.
 */
class MainActivity : ComponentActivity() {

    private var step by mutableStateOf<Step?>(null)
    private var dialNumber: String? = null

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh() }
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh() }

    private val prefs by lazy { getSharedPreferences("kurulum", MODE_PRIVATE) }

    private val perms = buildList {
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.CALL_PHONE)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dialNumber = intent?.data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart

        setContent {
            val p = palette()
            Column(
                Modifier.fillMaxSize().background(p.bg).safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val number = dialNumber
                if (number != null) {
                    Text(number, fontSize = 44.sp, color = p.text)
                    Spacer(Modifier.height(32.dp))
                    Big("ARA", Green) { placeCall(number) }
                } else when (step) {
                    Step.DIALER -> Setup("Bu uygulamayı varsayılan telefon uygulaması yapın.") {
                        Big("AYARLA", Blue) {
                            val rm = getSystemService(RoleManager::class.java)
                            roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER))
                        }
                    }
                    Step.PERMISSIONS -> Setup("Rehber, arama ve bildirim izinlerini verin.") {
                        Big("İZİN VER", Blue) { permLauncher.launch(perms.toTypedArray()) }
                    }
                    Step.FULL_SCREEN -> Setup("Aramanın kilit ekranında açılması için \"tam ekran bildirim\" iznini açın.") {
                        Big("AYARLARI AÇ", Blue) {
                            open(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.fromParts("package", packageName, null)))
                        }
                    }
                    Step.XIAOMI -> Setup(
                        "Xiaomi / Poco: açılan ekranda\n\"Kilit ekranında göster\" ve\n\"Arka planda çalışırken açılır pencereler\"\nizinlerini açın.",
                    ) {
                        Big("AYARLARI AÇ", Blue) { openXiaomiPermissions() }
                        Spacer(Modifier.height(16.dp))
                        Big("TAMAM, AÇTIM", Green) {
                            prefs.edit().putBoolean(XIAOMI_DONE, true).apply()
                            refresh()
                        }
                    }
                    null -> {}
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh() // ayarlardan dönünce adımı yeniden hesapla
    }

    private fun refresh() {
        step = nextStep()
        if (step == null && dialNumber == null) finish()
    }

    private fun nextStep(): Step? = when {
        !getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER) -> Step.DIALER
        perms.any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED } -> Step.PERMISSIONS
        Build.VERSION.SDK_INT >= 34 && !getSystemService(NotificationManager::class.java).canUseFullScreenIntent() -> Step.FULL_SCREEN
        // shortcut: MIUI izinleri herkese açık bir API ile okunamıyor; kullanıcının onayına güveniyoruz.
        Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) && !prefs.getBoolean(XIAOMI_DONE, false) -> Step.XIAOMI
        else -> null
    }

    private fun openXiaomiPermissions() {
        val miui = Intent("miui.intent.action.APP_PERM_EDITOR")
            .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
            .putExtra("extra_pkgname", packageName)
        if (!open(miui)) open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    private fun open(intent: Intent) = runCatching { startActivity(intent) }.isSuccess

    @Suppress("MissingPermission") // CALL_PHONE kurulumda isteniyor; yoksa SecurityException yakalanır
    private fun placeCall(number: String) {
        runCatching {
            getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", number, null), null)
        }
        finish()
    }

    private companion object {
        const val XIAOMI_DONE = "xiaomi_izinleri_acildi"
    }
}

@Composable
private fun Setup(message: String, buttons: @Composable ColumnScope.() -> Unit) {
    Text(message, fontSize = 28.sp, textAlign = TextAlign.Center, color = palette().text, lineHeight = 36.sp)
    Spacer(Modifier.height(32.dp))
    Column(content = buttons)
}

@Composable
private fun Big(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(120.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) { Text(text, fontSize = 32.sp) }
}
