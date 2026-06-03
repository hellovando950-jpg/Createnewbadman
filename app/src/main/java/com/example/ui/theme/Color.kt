package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

// Liquid Morphine Visual Identity Palette
val CyberGreen = Color(0xFFFF2A85)       // Liquid neon pink/rose accent (Primary)
val TerminalCyan = Color(0xFFB038FF)     // Electric lavender/neon amethyst (Secondary)
val SlateSlate = Color(0xFF9A8AA6)       // Plum-gray neutral contrast

// Surface Deep Shadows
val ObsidianVoid = Color(0xFF060212)     // Ultra-deep grape-black canvas void
val SlateTerminal = Color(0xFF140B2D)    // Smooth glowing plum slate active cards overlay
val BrightWhite = Color(0xFFF9F7FC)      // Purified light lilac text contrast
val DarkMuted = Color(0xFF75678C)        // Dusty lavender muted metadata

// Threshold Indicators
val AmberWariness = Color(0xFFFF8A00)    // Dynamic warmth copper warning
val AlertRed = Color(0xFFFF1744)         // Bleeding neon scarlet loss / warning
val SoftGreenHighlight = Color(0x1AFF2A85) // Translucent liquid rose highlight bounds

// Custom Liquid Gradients
val MorphineGradient = Brush.linearGradient(
    listOf(Color(0xFFB038FF), Color(0xFFFF2A85))
)
