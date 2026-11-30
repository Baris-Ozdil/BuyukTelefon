package com.yasli.arama

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

/** Kurulum ekranı: varsayılan telefon uygulaması olma + izinler. ACTION_DIAL ile gelirse numarayı arar. */
class MainActivity : ComponentActivity() {

    private var isDialer by mutableStateOf(false)

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refresh()
        if (isDialer) finish() // kurulum tamam
    }
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (isDialer && intent?.data == null) finish() // kurulum tamam
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refresh()
        val perms = mutableListOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)
        if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
        val missing = perms.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }

        val dialNumber = intent?.data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart
        // Kurulum bittiyse gösterilecek bir şey yok.
        if (isDialer && missing.isEmpty() && dialNumber == null) {
            finish()
            return
        }
        if (missing.isNotEmpty()) permLauncher.launch(missing.toTypedArray())

        setContent {
            Column(
                Modifier.fillMaxSize().background(Color.White).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when {
                    dialNumber != null -> {
                        Text(dialNumber, fontSize = 44.sp, color = Color.Black)
                        Spacer(Modifier.height(32.dp))
                        Big("ARA", Color(0xFF1B8E2D)) { placeCall(dialNumber) }
                    }
                    !isDialer -> {
                        Text(
                            "Bu uygulamayı varsayılan telefon uygulaması yapın.",
                            fontSize = 28.sp, textAlign = TextAlign.Center, color = Color.Black,
                        )
                        Spacer(Modifier.height(32.dp))
                        Big("AYARLA", Color(0xFF1565C0)) {
                            val rm = getSystemService(RoleManager::class.java)
                            roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER))
                        }
                    }
                }
            }
        }
    }

    private fun refresh() {
        isDialer = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER)
    }

    @Suppress("MissingPermission") // CALL_PHONE onCreate'te isteniyor; yoksa SecurityException yakalanır
    private fun placeCall(number: String) {
        runCatching {
            getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", number, null), null)
        }
        finish()
    }
}

@Composable
private fun Big(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(140.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) { Text(text, fontSize = 36.sp) }
}
