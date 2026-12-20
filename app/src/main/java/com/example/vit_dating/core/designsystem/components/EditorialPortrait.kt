package com.example.vit_dating.core.designsystem.components

import androidx.compose.ui.graphics.Color

/**
 * Curated warm editorial gradient pairs used when a local preview profile
 * has no uploaded photo yet. Refined, low-saturation tones fitting vit-dating.
 */
object EditorialPalettes {
    private val pairs: List<Pair<Color, Color>> = listOf(
        Color(0xFF7D3448) to Color(0xFF2E1821), // Velvet Plum
        Color(0xFF3E5A68) to Color(0xFF1A2830), // Slate Teal
        Color(0xFF7E5D47) to Color(0xFF2D211A), // Warm Terracotta
        Color(0xFF4F5E4B) to Color(0xFF1F271E), // Moss Sage
        Color(0xFF4E4B6C) to Color(0xFF1E1D2C), // Dusty Indigo
        Color(0xFF8A6542) to Color(0xFF322316)  // Ochre Bronze
    )

    fun gradientFor(index: Int): Pair<Color, Color> = pairs[Math.floorMod(index, pairs.size)]
}
