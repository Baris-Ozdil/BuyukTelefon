package com.yasli.arama

import android.telecom.Call

/** Ekranda ne gösterileceği: çalan arama ve süren (veya beklemedeki) arama. İndeksler listeye göredir. */
data class Picked(val ringing: Int?, val ongoing: Int?)

private val LIVE = setOf(Call.STATE_ACTIVE, Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_PULLING_CALL)

fun pickCalls(states: List<Int>): Picked {
    val ringing = states.indexOf(Call.STATE_RINGING).takeIf { it >= 0 }
    val ongoing = states.indexOfFirst { it in LIVE }.takeIf { it >= 0 }
        ?: states.indexOf(Call.STATE_HOLDING).takeIf { it >= 0 }
    return Picked(ringing, ongoing)
}
