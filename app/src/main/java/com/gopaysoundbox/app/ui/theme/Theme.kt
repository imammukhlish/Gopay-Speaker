package com.gopaysoundbox.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GopayBlue = Color(0xFF009CDE)
val GopayBlueDark = Color(0xFF0284C7)
val GopayBlueSoft = Color(0xFFEAF7FD)
val GopayGreen = Color(0xFF16A34A)
val MintSuccessBg = Color(0xFFECFDF5)
val MintSuccessBorder = Color(0xFFA7F3D0)
val SurfaceBg = Color(0xFFF6F8FA)
val CardBg = Color(0xFFFFFFFF)
val WarnAmber = Color(0xFFD97706)
val WarnAmberBg = Color(0xFFFEF3C7)
val ErrorRed = Color(0xFFDC2626)
val ErrorRedBg = Color(0xFFFEE2E2)
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF64748B)
val BorderLight = Color(0xFFE2E8F0)

private val LightColors = lightColorScheme(
    primary = GopayBlue,
    onPrimary = Color.White,
    primaryContainer = GopayBlueSoft,
    onPrimaryContainer = GopayBlueDark,
    secondary = GopayGreen,
    onSecondary = Color.White,
    background = SurfaceBg,
    onBackground = TextPrimary,
    surface = CardBg,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = TextSecondary
)

@Composable
fun GoPaySoundboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
