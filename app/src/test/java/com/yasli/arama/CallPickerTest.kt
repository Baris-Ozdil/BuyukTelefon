package com.yasli.arama

import android.telecom.Call.STATE_ACTIVE
import android.telecom.Call.STATE_DIALING
import android.telecom.Call.STATE_DISCONNECTED
import android.telecom.Call.STATE_HOLDING
import android.telecom.Call.STATE_RINGING
import org.junit.Assert.assertEquals
import org.junit.Test

class CallPickerTest {
    @Test fun tekGelenArama() = assertEquals(Picked(0, null), pickCalls(listOf(STATE_RINGING)))

    @Test fun gorusmeSurerkenIkinciArama() =
        assertEquals(Picked(1, 0), pickCalls(listOf(STATE_ACTIVE, STATE_RINGING)))

    @Test fun aktifArama_beklemedekindenOnceGelir() =
        assertEquals(Picked(null, 1), pickCalls(listOf(STATE_HOLDING, STATE_ACTIVE)))

    @Test fun sadeceBeklemede() = assertEquals(Picked(null, 0), pickCalls(listOf(STATE_HOLDING)))

    @Test fun gidenArama() = assertEquals(Picked(null, 0), pickCalls(listOf(STATE_DIALING)))

    @Test fun kapanmisArama_gosterilmez() =
        assertEquals(Picked(null, null), pickCalls(listOf(STATE_DISCONNECTED)))
}
