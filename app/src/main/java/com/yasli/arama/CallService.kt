package com.yasli.arama

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService
import kotlinx.coroutines.flow.MutableStateFlow

const val CALL_NOTIF_ID = 1

/** Durum da tutulur ki durum değişince StateFlow yeni değer yayınlasın. */
data class CallInfo(val call: Call, val state: Int)

/** Ekranın izlediği tüm aramalar (bekleyen ikinci arama dahil). */
object CallState {
    val calls = MutableStateFlow<List<CallInfo>>(emptyList())
}

class CallService : InCallService() {

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = publish(calls)
    }

    override fun onCallAdded(call: Call) {
        call.registerCallback(callback)
        publish(calls)

        val intent = Intent(this, CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (stateOf(call) == Call.STATE_RINGING && !CallActivity.visible) showRingingNotification(intent)
        startActivity(intent)
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        publish(calls.filter { it != call })
    }

    private fun publish(list: List<Call>) {
        val infos = list.map { CallInfo(it, stateOf(it)) }
        CallState.calls.value = infos
        if (infos.none { it.state == Call.STATE_RINGING }) {
            getSystemService(NotificationManager::class.java).cancel(CALL_NOTIF_ID)
        }
    }

    @Suppress("DEPRECATION") // Call.getState(): Details.getState() API 31+, minSdk 29
    private fun stateOf(call: Call) = call.state

    // Arka plandan activity açılamadığı durumlarda (ekran kilitli vb.) ekranı full-screen intent açar.
    private fun showRingingNotification(intent: Intent) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Gelen arama", NotificationManager.IMPORTANCE_HIGH)
                .apply { setSound(null, null) } // zili sistem çalıyor
        )
        val pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("Gelen arama")
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .build()
        nm.notify(CALL_NOTIF_ID, n)
    }

    private companion object {
        const val CHANNEL = "calls"
    }
}
