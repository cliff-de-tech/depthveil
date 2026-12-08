package dev.cliffdetech.depthveil.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Midnight = darkColorScheme(
    primary = Color(0xffc4b5fd), onPrimary = Color(0xff201040),
    primaryContainer = Color(0xff6d28d9), onPrimaryContainer = Color.White,
    background = Color(0xff0c0914), onBackground = Color(0xfff5f3ff),
    surface = Color(0xff171321), onSurface = Color(0xfff5f3ff),
    surfaceVariant = Color(0xff241d31), onSurfaceVariant = Color(0xffb6afc4)
)
private val Frost = lightColorScheme(
    primary = Color(0xff6d28d9), onPrimary = Color.White,
    primaryContainer = Color(0xffe9ddff), onPrimaryContainer = Color(0xff20172c),
    background = Color(0xfff8f7fc), onBackground = Color(0xff20172c),
    surface = Color.White, onSurface = Color(0xff20172c),
    surfaceVariant = Color(0xffefeaf7), onSurfaceVariant = Color(0xff61596d)
)
@Composable
fun DepthveilTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Midnight else Frost, content = content)
}
