package com.danimorph.emptyfoldereraser

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp

private const val SEED = 0xFF2E6FE8L

/// Material 3 theme. On Android 12+ the dynamic (Material You / Monet) scheme
/// from the wallpaper is applied automatically; older versions fall back to a
/// scheme seeded with the launcher-icon blue.
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> darkColorScheme(
            primary = Color(0xFF9EC1FF),
            onPrimary = Color(0xFF003061),
            primaryContainer = Color(0xFF1E4788),
            onPrimaryContainer = Color(0xFFD8E2FF),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
        )
        else -> lightColorScheme(
            primary = Color(SEED),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD8E2FF),
            onPrimaryContainer = Color(0xFF001B3F),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

/// Draws the app's broom glyph, matching the launcher icon and the Flutter
/// app's CustomPaint: a thick diagonal handle ending in a rotated-square head,
/// laid out in a 0..100 unit box.
@Composable
fun BroomIcon(size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.width / 100f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) {
            drawLine(
                color = color,
                start = Offset(22f, 20f),
                end = Offset(60f, 58f),
                strokeWidth = 7.5f,
            )
            val head = Path().apply {
                moveTo(64.5f, 42.5f)
                lineTo(85f, 63f)
                lineTo(64.5f, 83.5f)
                lineTo(44f, 63f)
                close()
            }
            drawPath(head, color)
        }
    }
}

fun formatCount(n: Int): String {
    val digits = n.toString()
    val sb = StringBuilder()
    for (i in digits.indices) {
        val remaining = digits.length - i
        sb.append(digits[i])
        if (remaining > 1 && remaining % 3 == 1) sb.append(',')
    }
    return sb.toString()
}
