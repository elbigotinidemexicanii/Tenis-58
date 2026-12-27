package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val ShareTechMonoFamily = FontFamily(
  Font(R.font.share_tech_mono, FontWeight.Normal),
  Font(R.font.share_tech_mono, FontWeight.Medium),
  Font(R.font.share_tech_mono, FontWeight.Bold),
)

val IbmPlexMonoFamily = FontFamily(
  Font(R.font.ibm_plex_mono, FontWeight.Normal),
  Font(R.font.ibm_plex_mono, FontWeight.Medium),
  Font(R.font.ibm_plex_mono, FontWeight.Bold),
)

val Typography = Typography(
  displayMedium = TextStyle(
    fontFamily = ShareTechMonoFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 32.sp,
    lineHeight = 36.sp,
    letterSpacing = 2.sp,
  ),
  headlineSmall = TextStyle(
    fontFamily = ShareTechMonoFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 20.sp,
    lineHeight = 24.sp,
    letterSpacing = 1.5.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = ShareTechMonoFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = 1.2.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = IbmPlexMonoFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 19.sp,
    letterSpacing = 0.2.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = ShareTechMonoFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 16.sp,
    letterSpacing = 1.0.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = ShareTechMonoFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.8.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = IbmPlexMonoFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 10.sp,
    lineHeight = 12.sp,
    letterSpacing = 0.6.sp,
  ),
)
