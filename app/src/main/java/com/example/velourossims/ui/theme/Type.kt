package com.example.velourossims.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.velourossims.R

@OptIn(ExperimentalTextApi::class)
private val Lora = FontFamily(
    Font(R.font.lora, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.lora, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.lora, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

internal val BrandTagline = TextStyle(
    fontFamily = FontFamily(Font(R.font.alex_brush)),
    fontSize = 24.sp,
    lineHeight = 30.sp,
)

private fun loraStyle(weight: FontWeight, size: Int, line: Int) = TextStyle(
    fontFamily = Lora,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
)

internal val Typography = Typography(
    displayLarge = loraStyle(FontWeight.Bold, 51, 62),
    headlineSmall = loraStyle(FontWeight.SemiBold, 28, 36),
    titleMedium = loraStyle(FontWeight.SemiBold, 16, 21),
    titleSmall = loraStyle(FontWeight.SemiBold, 14, 19),
    bodyMedium = loraStyle(FontWeight.Normal, 14, 19),
    bodySmall = loraStyle(FontWeight.Normal, 13, 18),
    labelLarge = loraStyle(FontWeight.SemiBold, 14, 20),
)
