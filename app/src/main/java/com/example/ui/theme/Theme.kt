package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class HisabExtendedColors(
    val cardBorder: Color,
    val surfaceElevated: Color,
    val profit: Color,
    val profitContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val savings: Color,
    val savingsContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val violet: Color,
    val violetContainer: Color,
    val isDark: Boolean
)

val LocalHisabColors = staticCompositionLocalOf {
    HisabExtendedColors(
        cardBorder = VaultOutlineDark,
        surfaceElevated = VaultSurfaceElevatedDark,
        profit = EmeraldGreen,
        profitContainer = EmeraldContainerDark,
        expense = CoralRed,
        expenseContainer = CoralContainerDark,
        savings = AmberGold,
        savingsContainer = AmberContainerDark,
        info = CyanAccent,
        infoContainer = CyanContainerDark,
        violet = VioletAccent,
        violetContainer = VioletContainerDark,
        isDark = true
    )
}

private val VaultDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueContainerDark,
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = CyanAccent,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = EmeraldGreen,
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFBBF7D0),
    background = VaultBgDark,
    onBackground = TextPrimaryDark,
    surface = VaultSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = VaultSurfaceElevatedDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = VaultSurfaceDark,
    surfaceContainer = VaultSurfaceElevatedDark,
    surfaceContainerHigh = VaultSurfaceHighlightDark,
    outline = VaultOutlineDark,
    error = CoralRed,
    onError = Color.White,
    errorContainer = CoralContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

private val VaultLightColorScheme = lightColorScheme(
    primary = ElectricBlueDark,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = CyanAccent,
    onSecondary = Color.White,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = EmeraldGreen,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = Color(0xFF14532D),
    background = VaultBgLight,
    onBackground = TextPrimaryLight,
    surface = VaultSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = VaultSurfaceElevatedLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = VaultSurfaceLight,
    surfaceContainer = VaultSurfaceElevatedLight,
    surfaceContainerHigh = VaultSurfaceHighlightLight,
    outline = VaultOutlineLight,
    error = CoralRed,
    onError = Color.White,
    errorContainer = CoralContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val VaultShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HisabVaultTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VaultDarkColorScheme else VaultLightColorScheme
    val extendedColors = if (darkTheme) {
        HisabExtendedColors(
            cardBorder = VaultOutlineDark,
            surfaceElevated = VaultSurfaceElevatedDark,
            profit = EmeraldGreen,
            profitContainer = EmeraldContainerDark,
            expense = CoralRed,
            expenseContainer = CoralContainerDark,
            savings = AmberGold,
            savingsContainer = AmberContainerDark,
            info = CyanAccent,
            infoContainer = CyanContainerDark,
            violet = VioletAccent,
            violetContainer = VioletContainerDark,
            isDark = true
        )
    } else {
        HisabExtendedColors(
            cardBorder = VaultOutlineLight,
            surfaceElevated = VaultSurfaceElevatedLight,
            profit = Color(0xFF16A34A),
            profitContainer = EmeraldContainerLight,
            expense = Color(0xFFDC2626),
            expenseContainer = CoralContainerLight,
            savings = Color(0xFFD97706),
            savingsContainer = AmberContainerLight,
            info = Color(0xFF0891B2),
            infoContainer = CyanContainerLight,
            violet = Color(0xFF7C3AED),
            violetContainer = VioletContainerLight,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalHisabColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = VaultShapes,
            content = content
        )
    }
}
