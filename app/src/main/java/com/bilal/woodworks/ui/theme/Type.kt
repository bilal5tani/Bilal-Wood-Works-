package com.bilal.woodworks.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R

val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins, FontWeight.Normal),
    Font(R.font.poppins, FontWeight.Medium),
    Font(R.font.poppins, FontWeight.SemiBold),
    Font(R.font.poppins, FontWeight.Bold)
)

val NastaliqUrduFontFamily = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Bold)
)

fun buildWoodCraftTypography(isUrdu: Boolean): Typography {
    val fontFamily = if (isUrdu) NastaliqUrduFontFamily else PoppinsFontFamily
    // Noto Nastaliq Urdu needs generous line height to prevent ascender/descender clipping
    val lineScale = if (isUrdu) 1.95f else 1.35f

    return Typography(
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isUrdu) 26.sp else 30.sp,
            lineHeight = (if (isUrdu) 26f else 30f * lineScale).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isUrdu) 22.sp else 24.sp,
            lineHeight = ((if (isUrdu) 22f else 24f) * lineScale).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isUrdu) 18.sp else 20.sp,
            lineHeight = ((if (isUrdu) 18f else 20f) * lineScale).sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isUrdu) 18.sp else 20.sp,
            lineHeight = ((if (isUrdu) 18f else 20f) * lineScale).sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (isUrdu) 15.sp else 16.sp,
            lineHeight = ((if (isUrdu) 15f else 16f) * lineScale).sp
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (isUrdu) 13.sp else 14.sp,
            lineHeight = ((if (isUrdu) 13f else 14f) * lineScale).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isUrdu) 15.sp else 16.sp,
            lineHeight = ((if (isUrdu) 15f else 16f) * lineScale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isUrdu) 13.sp else 14.sp,
            lineHeight = ((if (isUrdu) 13f else 14f) * lineScale).sp
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isUrdu) 12.sp else 12.sp,
            lineHeight = ((if (isUrdu) 12f else 12f) * lineScale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isUrdu) 13.sp else 14.sp,
            lineHeight = ((if (isUrdu) 13f else 14f) * lineScale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (isUrdu) 12.sp else 12.sp,
            lineHeight = ((if (isUrdu) 12f else 12f) * lineScale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (isUrdu) 11.sp else 11.sp,
            lineHeight = ((if (isUrdu) 11f else 11f) * lineScale).sp
        )
    )
}
