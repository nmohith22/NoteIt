package com.noteit.app.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.noteit.app.data.AppPalette
import com.noteit.app.data.CheckboxStyle
import com.noteit.app.data.NoteColor

private val LightColors = lightColorScheme(
    primary = Color(0xFF2835F5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE0FF),
    onPrimaryContainer = Color(0xFF0A105C),
    secondary = Color(0xFFFF5A36),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDDD4),
    onSecondaryContainer = Color(0xFF471104),
    tertiary = Color(0xFF0E9F6E),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F3EE),
    onBackground = Color(0xFF101014),
    surface = Color(0xFFF3F3EE),
    onSurface = Color(0xFF101014),
    surfaceVariant = Color(0xFFE5E5DE),
    onSurfaceVariant = Color(0xFF4B4B55),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECECE6),
    surfaceContainer = Color(0xFFE4E4DD),
    surfaceContainerHigh = Color(0xFFDCDCD4),
    surfaceContainerHighest = Color(0xFFD2D2C9),
    outline = Color(0xFF6E6E78),
    outlineVariant = Color(0xFFCACAC2),
    error = Color(0xFFD92D20),
    onError = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF141419),
    inverseOnSurface = Color(0xFFF4F4F0),
    inversePrimary = Color(0xFFA8B0FF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9EA6FF),
    onPrimary = Color(0xFF0B115E),
    primaryContainer = Color(0xFF202A9C),
    onPrimaryContainer = Color(0xFFE1E4FF),
    secondary = Color(0xFFFF886B),
    onSecondary = Color(0xFF4E1204),
    secondaryContainer = Color(0xFF7D2712),
    onSecondaryContainer = Color(0xFFFFDDD4),
    tertiary = Color(0xFF56DDA8),
    onTertiary = Color(0xFF003824),
    background = Color(0xFF0D0D11),
    onBackground = Color(0xFFF2F2EC),
    surface = Color(0xFF0D0D11),
    onSurface = Color(0xFFF2F2EC),
    surfaceVariant = Color(0xFF1C1C23),
    onSurfaceVariant = Color(0xFFB4B4C2),
    surfaceContainerLowest = Color(0xFF15151B),
    surfaceContainerLow = Color(0xFF18181F),
    surfaceContainer = Color(0xFF1E1E27),
    surfaceContainerHigh = Color(0xFF262632),
    surfaceContainerHighest = Color(0xFF30303F),
    outline = Color(0xFF7E7E8F),
    outlineVariant = Color(0xFF343442),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    inverseSurface = Color(0xFFF2F2EC),
    inverseOnSurface = Color(0xFF141419),
    inversePrimary = Color(0xFF2835F5),
)

@Immutable
data class NoteItPalette(
    val isDark: Boolean,
    val matchHighlightBg: Color,
    val matchHighlightFg: Color,
    val activeJumpBg: Color,
    val checkedChipBg: Color,
    val checkedChipFg: Color,
    val dockBg: Color,
    val dockFg: Color,
    val dockAccent: Color,
)

private val LightPalette = NoteItPalette(
    isDark = false,
    matchHighlightBg = Color(0xFF2835F5),
    matchHighlightFg = Color(0xFFFFFFFF),
    activeJumpBg = Color(0xFFDCE0FF),
    checkedChipBg = Color(0xFFE0E0D8),
    checkedChipFg = Color(0xFF3B3B45),
    dockBg = Color(0xFF121217),
    dockFg = Color(0xFFF4F4F0),
    dockAccent = Color(0xFFFF5A36),
)

private val DarkPalette = NoteItPalette(
    isDark = true,
    matchHighlightBg = Color(0xFF9EA6FF),
    matchHighlightFg = Color(0xFF0A0D3D),
    activeJumpBg = Color(0xFF23285C),
    checkedChipBg = Color(0xFF282834),
    checkedChipFg = Color(0xFFC8C8D6),
    dockBg = Color(0xFFF2F2EC),
    dockFg = Color(0xFF101015),
    dockAccent = Color(0xFF2835F5),
)

val LocalNoteItPalette = staticCompositionLocalOf { LightPalette }
val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalCheckboxStyle = staticCompositionLocalOf { CheckboxStyle.CIRCLE }

fun NoteColor.surfaceColor(isDark: Boolean, defaultSurface: Color): Color = when (this) {
    NoteColor.DEFAULT -> defaultSurface
    NoteColor.SAND -> if (isDark) Color(0xFF342B0E) else Color(0xFFFBE9A4)
    NoteColor.SAGE -> if (isDark) Color(0xFF123023) else Color(0xFFC9F2DE)
    NoteColor.SKY -> if (isDark) Color(0xFF162749) else Color(0xFFCCDCFF)
    NoteColor.LAVENDER -> if (isDark) Color(0xFF281E47) else Color(0xFFE0D5FF)
    NoteColor.ROSE -> if (isDark) Color(0xFF421C1B) else Color(0xFFFFD1CA)
    NoteColor.PEACH -> if (isDark) Color(0xFF402516) else Color(0xFFFCD2B4)
    NoteColor.SLATE -> if (isDark) Color(0xFF1F232C) else Color(0xFFDDE1E8)
}

fun NoteColor.accentColor(isDark: Boolean): Color = when (this) {
    NoteColor.DEFAULT -> if (isDark) Color(0xFF9EA6FF) else Color(0xFF2835F5)
    NoteColor.SAND -> if (isDark) Color(0xFFF5C84B) else Color(0xFFD99500)
    NoteColor.SAGE -> if (isDark) Color(0xFF56DDA8) else Color(0xFF0E9F6E)
    NoteColor.SKY -> if (isDark) Color(0xFF7CA4FF) else Color(0xFF2557D6)
    NoteColor.LAVENDER -> if (isDark) Color(0xFFB59AFF) else Color(0xFF6B3FD9)
    NoteColor.ROSE -> if (isDark) Color(0xFFFF8C82) else Color(0xFFD63B30)
    NoteColor.PEACH -> if (isDark) Color(0xFFFFA56D) else Color(0xFFE05D1B)
    NoteColor.SLATE -> if (isDark) Color(0xFF9FA8B8) else Color(0xFF4B5568)
}

fun NoteColor.inkAccentColor(isDark: Boolean): Color = when (this) {
    NoteColor.DEFAULT -> if (isDark) Color(0xFFB5BCFF) else Color(0xFF1B27C9)
    NoteColor.SAND -> if (isDark) Color(0xFFFCD973) else Color(0xFF704A00)
    NoteColor.SAGE -> if (isDark) Color(0xFF7CF0C2) else Color(0xFF065E41)
    NoteColor.SKY -> if (isDark) Color(0xFFA0BEFF) else Color(0xFF173A9E)
    NoteColor.LAVENDER -> if (isDark) Color(0xFFCBB6FF) else Color(0xFF4B24A8)
    NoteColor.ROSE -> if (isDark) Color(0xFFFFAEA7) else Color(0xFF941B14)
    NoteColor.PEACH -> if (isDark) Color(0xFFFFBF94) else Color(0xFF943305)
    NoteColor.SLATE -> if (isDark) Color(0xFFC4CCD9) else Color(0xFF333C4D)
}

fun NoteColor.swatchColor(isDark: Boolean): Color = when (this) {
    NoteColor.DEFAULT -> if (isDark) Color(0xFF1C1C23) else Color(0xFFFFFFFF)
    NoteColor.SAND -> if (isDark) Color(0xFF8C6E19) else Color(0xFFF5D55C)
    NoteColor.SAGE -> if (isDark) Color(0xFF1D7A54) else Color(0xFF82E2B6)
    NoteColor.SKY -> if (isDark) Color(0xFF2856B8) else Color(0xFF8EB1FF)
    NoteColor.LAVENDER -> if (isDark) Color(0xFF5C3CA8) else Color(0xFFB79BFF)
    NoteColor.ROSE -> if (isDark) Color(0xFFA13530) else Color(0xFFFF988B)
    NoteColor.PEACH -> if (isDark) Color(0xFFA35325) else Color(0xFFFAA36C)
    NoteColor.SLATE -> if (isDark) Color(0xFF4E5768) else Color(0xFFB2BBC9)
}

data class PaletteTokens(
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val lightSecondary: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
    val darkSecondary: Color,
    val swatch: Color,
)

fun AppPalette.tokens(): PaletteTokens = when (this) {
    AppPalette.COBALT -> PaletteTokens(
        lightPrimary = Color(0xFF2835F5),
        lightContainer = Color(0xFFDCE0FF),
        lightOnContainer = Color(0xFF0A105C),
        lightSecondary = Color(0xFFFF5A36),
        darkPrimary = Color(0xFF9EA6FF),
        darkContainer = Color(0xFF202A9C),
        darkOnContainer = Color(0xFFE1E4FF),
        darkSecondary = Color(0xFFFF886B),
        swatch = Color(0xFF2835F5),
    )
    AppPalette.VERMILION -> PaletteTokens(
        lightPrimary = Color(0xFFD63B20),
        lightContainer = Color(0xFFFFDAD2),
        lightOnContainer = Color(0xFF470C02),
        lightSecondary = Color(0xFF2835F5),
        darkPrimary = Color(0xFFFF9883),
        darkContainer = Color(0xFF8C210F),
        darkOnContainer = Color(0xFFFFDAD2),
        darkSecondary = Color(0xFF9EA6FF),
        swatch = Color(0xFFD63B20),
    )
    AppPalette.EMERALD -> PaletteTokens(
        lightPrimary = Color(0xFF0A7D56),
        lightContainer = Color(0xFFC2F2DF),
        lightOnContainer = Color(0xFF00291B),
        lightSecondary = Color(0xFFE05D1B),
        darkPrimary = Color(0xFF5EE3B0),
        darkContainer = Color(0xFF00573B),
        darkOnContainer = Color(0xFFC2F2DF),
        darkSecondary = Color(0xFFFFA56D),
        swatch = Color(0xFF0A7D56),
    )
    AppPalette.IRIS -> PaletteTokens(
        lightPrimary = Color(0xFF6B3FD9),
        lightContainer = Color(0xFFE6DCFF),
        lightOnContainer = Color(0xFF22075C),
        lightSecondary = Color(0xFF0E9F6E),
        darkPrimary = Color(0xFFC5B0FF),
        darkContainer = Color(0xFF4823A3),
        darkOnContainer = Color(0xFFE6DCFF),
        darkSecondary = Color(0xFF56DDA8),
        swatch = Color(0xFF6B3FD9),
    )
    AppPalette.AMBER -> PaletteTokens(
        lightPrimary = Color(0xFFB56800),
        lightContainer = Color(0xFFFFE5B8),
        lightOnContainer = Color(0xFF381C00),
        lightSecondary = Color(0xFF1F63C9),
        darkPrimary = Color(0xFFFFC96E),
        darkContainer = Color(0xFF7A4400),
        darkOnContainer = Color(0xFFFFE5B8),
        darkSecondary = Color(0xFF8CB4FF),
        swatch = Color(0xFFD68400),
    )
}

@Composable
fun NoteItTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    appPalette: AppPalette = AppPalette.COBALT,
    checkboxStyle: CheckboxStyle = CheckboxStyle.CIRCLE,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val tokens = appPalette.tokens()
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors.copy(
            primary = tokens.darkPrimary,
            primaryContainer = tokens.darkContainer,
            onPrimaryContainer = tokens.darkOnContainer,
            secondary = tokens.darkSecondary,
            inversePrimary = tokens.lightPrimary,
        )
        else -> LightColors.copy(
            primary = tokens.lightPrimary,
            primaryContainer = tokens.lightContainer,
            onPrimaryContainer = tokens.lightOnContainer,
            secondary = tokens.lightSecondary,
            inversePrimary = tokens.darkPrimary,
        )
    }
    val reduceMotion = try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    } catch (_: Exception) {
        false
    }
    val palette = if (darkTheme) {
        DarkPalette.copy(
            matchHighlightBg = colorScheme.primary,
            matchHighlightFg = colorScheme.onPrimary,
            activeJumpBg = colorScheme.primaryContainer.copy(alpha = 0.70f),
            dockAccent = if (dynamicColor) colorScheme.primary else tokens.lightPrimary,
        )
    } else {
        LightPalette.copy(
            matchHighlightBg = colorScheme.primary,
            matchHighlightFg = colorScheme.onPrimary,
            activeJumpBg = colorScheme.primaryContainer,
            dockAccent = if (dynamicColor) colorScheme.primary else tokens.lightSecondary,
        )
    }

    CompositionLocalProvider(
        LocalNoteItPalette provides palette,
        LocalReduceMotion provides reduceMotion,
        LocalCheckboxStyle provides checkboxStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
