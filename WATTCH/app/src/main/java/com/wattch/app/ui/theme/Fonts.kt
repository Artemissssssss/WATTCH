package com.wattch.app.ui.theme

import androidx.compose.ui.text.font.FontFamily

/*
 * App font. Ships on the system font so the project builds with zero setup.
 *
 * UPGRADE (recommended, ~1 minute): Plus Jakarta Sans via Google Fonts.
 *  1. Add to build.gradle:  implementation("androidx.compose.ui:ui-text-google-fonts:<your compose version>")
 *  2. In Android Studio: res/font -> New -> Font resource... -> "Add downloadable font"
 *     pick "Plus Jakarta Sans". Studio generates res/values/font_certs.xml for you.
 *  3. Replace the line below with:
 *
 *  private val provider = GoogleFont.Provider(
 *      providerAuthority = "com.google.android.gms.fonts",
 *      providerPackage = "com.google.android.gms",
 *      certificates = com.wattch.app.R.array.com_google_android_gms_fonts_certs
 *  )
 *  private val jakarta = GoogleFont("Plus Jakarta Sans")
 *  val WattchFontFamily = FontFamily(
 *      Font(jakarta, provider, FontWeight.Normal),
 *      Font(jakarta, provider, FontWeight.Medium),
 *      Font(jakarta, provider, FontWeight.SemiBold),
 *      Font(jakarta, provider, FontWeight.Bold),
 *      Font(jakarta, provider, FontWeight.ExtraBold)
 *  )
 *  (Compose falls back to the system font while it downloads or if it is offline.)
 */
val WattchFontFamily: FontFamily = FontFamily.SansSerif
