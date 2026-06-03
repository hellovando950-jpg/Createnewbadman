package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val QuantColorScheme = darkColorScheme(
    primary = CyberGreen,
    secondary = TerminalCyan,
    tertiary = SlateSlate,
    background = ObsidianVoid,
    surface = SlateTerminal,
    onPrimary = ObsidianVoid,
    onSecondary = ObsidianVoid,
    onBackground = BrightWhite,
    onSurface = BrightWhite,
    surfaceVariant = ObsidianVoid,
    error = AlertRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force premium dark layout for Quant Trader Console
    dynamicColor: Boolean = false, // Disable dynamic colors to keep brand identity
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = QuantColorScheme,
        typography = Typography,
        content = content
    )
}
