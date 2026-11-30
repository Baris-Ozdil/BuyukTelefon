package com.yasli.arama

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFF1B8E2D)
val Red = Color(0xFFD32F2F)
val Blue = Color(0xFF1565C0)

/** Telefonun açık/koyu temasına göre renkler. Yeşil/kırmızı butonlar iki temada da aynı. */
class Palette(
    val bg: Color,
    val text: Color,
    val subText: Color,
    val avatarBg: Color,
    val bannerBg: Color,
    val bannerText: Color,
)

private val Light = Palette(Color.White, Color.Black, Color(0xFF444444), Color(0xFFCCCCCC), Color(0xFFFFE082), Color.Black)
private val Dark = Palette(Color(0xFF121212), Color.White, Color(0xFFBBBBBB), Color(0xFF444444), Color(0xFF5D4600), Color.White)

@Composable
fun palette() = if (isSystemInDarkTheme()) Dark else Light
