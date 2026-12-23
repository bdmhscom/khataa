package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class KhataSemanticColors(
  val income: Color,
  val incomeContainer: Color,
  val expense: Color,
  val expenseContainer: Color,
  val transfer: Color,
  val transferContainer: Color,
  val amber: Color,
  val amberContainer: Color,
  val heroStart: Color,
  val heroEnd: Color,
  val cardBorder: Color,
)

private val LightSemanticColors = KhataSemanticColors(
  income = EmeraldPrimary,
  incomeContainer = MintSoft,
  expense = CoralExpense,
  expenseContainer = CoralContainer,
  transfer = TealTransfer,
  transferContainer = TealContainer,
  amber = AmberGold,
  amberContainer = AmberContainer,
  heroStart = Color(0xFF0A5C46),
  heroEnd = Color(0xFF0E8062),
  cardBorder = OutlineSubtle,
)

private val DarkSemanticColors = KhataSemanticColors(
  income = EmeraldDarkPrimary,
  incomeContainer = EmeraldDarkContainer,
  expense = CoralDark,
  expenseContainer = CoralDarkContainer,
  transfer = Color(0xFF67E8F9),
  transferContainer = Color(0xFF164E63),
  amber = AmberGoldLight,
  amberContainer = AmberDarkContainer,
  heroStart = Color(0xFF0B4636),
  heroEnd = Color(0xFF0F6B52),
  cardBorder = OutlineDark,
)

val LocalKhataColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = Color.White,
  primaryContainer = EmeraldContainer,
  onPrimaryContainer = OnEmeraldContainer,
  secondary = TealTransfer,
  onSecondary = Color.White,
  secondaryContainer = TealContainer,
  onSecondaryContainer = OnTealContainer,
  tertiary = AmberGold,
  onTertiary = Color.White,
  tertiaryContainer = AmberContainer,
  onTertiaryContainer = OnAmberContainer,
  error = CoralExpense,
  onError = Color.White,
  errorContainer = CoralContainer,
  onErrorContainer = OnCoralContainer,
  background = PaperBackground,
  onBackground = InkPrimary,
  surface = PaperSurface,
  onSurface = InkPrimary,
  surfaceVariant = PaperSurfaceVariant,
  onSurfaceVariant = InkSecondary,
  surfaceContainerLowest = Color.White,
  surfaceContainerLow = Color(0xFFFBFBF9),
  surfaceContainer = PaperSurface,
  surfaceContainerHigh = PaperSurfaceVariant,
  surfaceContainerHighest = PaperSurfaceHigh,
  outline = OutlineLight,
  outlineVariant = OutlineSubtle,
)

private val DarkColorScheme = darkColorScheme(
  primary = EmeraldDarkPrimary,
  onPrimary = Color(0xFF042B20),
  primaryContainer = EmeraldDarkContainer,
  onPrimaryContainer = OnEmeraldDarkContainer,
  secondary = Color(0xFF67E8F9),
  onSecondary = Color(0xFF083344),
  secondaryContainer = Color(0xFF164E63),
  onSecondaryContainer = Color(0xFFCFFAFE),
  tertiary = AmberGoldLight,
  onTertiary = Color(0xFF451A03),
  tertiaryContainer = AmberDarkContainer,
  onTertiaryContainer = OnAmberDarkContainer,
  error = CoralDark,
  onError = Color(0xFF4A0D0D),
  errorContainer = CoralDarkContainer,
  onErrorContainer = OnCoralDarkContainer,
  background = ObsidianBackground,
  onBackground = InkDarkPrimary,
  surface = ObsidianSurface,
  onSurface = InkDarkPrimary,
  surfaceVariant = ObsidianSurfaceVariant,
  onSurfaceVariant = InkDarkSecondary,
  surfaceContainerLowest = Color(0xFF0A0F0D),
  surfaceContainerLow = Color(0xFF111916),
  surfaceContainer = ObsidianSurface,
  surfaceContainerHigh = ObsidianSurfaceVariant,
  surfaceContainerHighest = ObsidianSurfaceHigh,
  outline = OutlineDark,
  outlineVariant = Color(0xFF26342F),
)

val KhataShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KhataTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

  CompositionLocalProvider(LocalKhataColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = KhataShapes,
      content = content,
    )
  }
}

object KhataThemeTokens {
  val colors: KhataSemanticColors
    @Composable get() = LocalKhataColors.current
}
