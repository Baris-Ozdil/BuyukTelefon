package com.yasli.arama

import android.app.NotificationManager
import android.graphics.Bitmap
import android.os.Bundle
import android.telecom.Call
import android.telecom.VideoProfile
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { CallScreen(onDone = ::finish) }
    }

    // Ekran göründüyse bildirimin işi bitti; açık kalırsa fotoğrafın üstünü kapatıyor.
    override fun onResume() {
        super.onResume()
        visible = true
        getSystemService(NotificationManager::class.java).cancel(CALL_NOTIF_ID)
    }

    override fun onPause() {
        super.onPause()
        visible = false
    }

    companion object {
        /** Ekran zaten öndeyse servis bildirim göstermez. */
        @Volatile var visible = false
    }
}

private fun numberOf(call: Call) = call.details.handle?.schemeSpecificPart.orEmpty()

@Composable
private fun rememberContact(number: String): Pair<String?, Bitmap?> {
    val ctx = LocalContext.current
    val contact by produceState<Pair<String?, Bitmap?>>(null to null, number) {
        value = withContext(Dispatchers.IO) { lookupContact(ctx, number) }
    }
    return contact
}

@Composable
private fun CallScreen(onDone: () -> Unit) {
    val calls by CallState.calls.collectAsState()
    val picked = pickCalls(calls.map { it.state })
    val ringing = picked.ringing?.let { calls[it] }
    val ongoing = picked.ongoing?.let { calls[it] }
    val main = ringing ?: ongoing
    if (main == null) {
        LaunchedEffect(Unit) { onDone() }
        return
    }

    val number = numberOf(main.call)
    val (name, photo) = rememberContact(number)
    val p = palette()

    Column(
        // safeDrawingPadding: butonlar alttaki gezinme tuşlarının altında kalmasın
        Modifier.fillMaxSize().background(p.bg).safeDrawingPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Görüşme sürerken ikinci arama gelirse: kiminle konuşulduğu ve AÇ'ın ne yapacağı açıkça yazılır.
        if (ringing != null && ongoing != null) {
            val (otherName, _) = rememberContact(numberOf(ongoing.call))
            Text(
                "Şu an ${otherName ?: numberOf(ongoing.call)} ile görüşüyorsunuz.\nAÇ'a basarsanız o görüşme kapanır.",
                fontSize = 22.sp, textAlign = TextAlign.Center, color = p.bannerText,
                modifier = Modifier.fillMaxWidth().background(p.bannerBg, RoundedCornerShape(16.dp)).padding(12.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        val photoMod = Modifier.size(200.dp).clip(CircleShape)
        if (photo != null) {
            Image(photo.asImageBitmap(), null, photoMod, contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Filled.Person, null, photoMod.background(p.avatarBg), tint = Color.White)
        }
        Spacer(Modifier.height(24.dp))
        Text(
            name ?: number.ifBlank { "Bilinmeyen numara" },
            fontSize = 44.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            lineHeight = 50.sp, color = p.text,
        )
        if (name != null) Text(number, fontSize = 26.sp, color = p.subText)
        Text(statusText(main.state), fontSize = 26.sp, color = p.subText, modifier = Modifier.padding(top = 8.dp))

        Spacer(Modifier.weight(1f))

        when {
            ringing != null -> Row(Modifier.fillMaxWidth().height(260.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BigButton("AÇ", Green, Modifier.weight(1f)) {
                    // Yaşlı kullanıcı için beklemeye alma yok: diğer görüşmeler kapanır, yeni arama açılır.
                    calls.filter { it !== ringing }.forEach { it.call.disconnect() }
                    ringing.call.answer(VideoProfile.STATE_AUDIO_ONLY)
                }
                BigButton("REDDET", Red, Modifier.weight(1f)) { ringing.call.reject(false, null) }
            }
            main.state == Call.STATE_HOLDING -> Row(Modifier.fillMaxWidth().height(200.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BigButton("DEVAM", Green, Modifier.weight(1f)) { main.call.unhold() }
                BigButton("KAPAT", Red, Modifier.weight(1f)) { main.call.disconnect() }
            }
            else -> BigButton("KAPAT", Red, Modifier.fillMaxWidth().height(200.dp)) { main.call.disconnect() }
        }
    }
}

private fun statusText(state: Int) = when (state) {
    Call.STATE_RINGING -> "Arıyor..."
    Call.STATE_DIALING, Call.STATE_CONNECTING -> "Aranıyor..."
    Call.STATE_ACTIVE -> "Görüşmede"
    Call.STATE_HOLDING -> "Beklemede"
    else -> ""
}

@Composable
private fun BigButton(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(32.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        contentPadding = PaddingValues(4.dp),
    ) {
        Text(text, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}
