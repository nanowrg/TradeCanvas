package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val DotGothic16Family = FontFamily(
    Font(R.font.dotgothic16, FontWeight.Normal),
    Font(R.font.dotgothic16, FontWeight.Medium),
    Font(R.font.dotgothic16, FontWeight.Bold)
)

val SilkscreenFamily = FontFamily(
    Font(R.font.silkscreen, FontWeight.Normal),
    Font(R.font.silkscreen, FontWeight.Bold)
)

val PressStart2PFamily = FontFamily(
    Font(R.font.press_start_2p, FontWeight.Normal),
    Font(R.font.press_start_2p, FontWeight.Bold)
)

val VT323Family = FontFamily(
    Font(R.font.vt323, FontWeight.Normal),
    Font(R.font.vt323, FontWeight.Bold)
)

val OutfitFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val PoppinsFamily = FontFamily(
    Font(R.font.poppins, FontWeight.Normal),
    Font(R.font.poppins, FontWeight.Medium),
    Font(R.font.poppins, FontWeight.SemiBold),
    Font(R.font.poppins, FontWeight.Bold)
)

val MontserratFamily = FontFamily(
    Font(R.font.montserrat, FontWeight.Normal),
    Font(R.font.montserrat, FontWeight.Medium),
    Font(R.font.montserrat, FontWeight.SemiBold),
    Font(R.font.montserrat, FontWeight.Bold)
)

val RobotoCondensedFamily = FontFamily(
    Font(R.font.roboto_condensed, FontWeight.Normal),
    Font(R.font.roboto_condensed, FontWeight.Medium),
    Font(R.font.roboto_condensed, FontWeight.SemiBold),
    Font(R.font.roboto_condensed, FontWeight.Bold)
)

enum class AppFontOption(
    val id: String,
    val label: String,
    val styleTagEs: String,
    val styleTagEn: String,
    val displayFamily: FontFamily,
    val bodyFamily: FontFamily,
    val monoFamily: FontFamily,
    val scaleFactor: Float = 1.0f
) {
    DEFAULT(
        id = "DEFAULT",
        label = "TradeCanvas Pro",
        styleTagEs = "Space Grotesk + Inter",
        styleTagEn = "Space Grotesk + Inter",
        displayFamily = SpaceGroteskFamily,
        bodyFamily = InterFamily,
        monoFamily = JetBrainsMonoFamily
    ),
    INTER(
        id = "INTER",
        label = "Inter",
        styleTagEs = "UI limpia neutra",
        styleTagEn = "Clean neutral UI",
        displayFamily = InterFamily,
        bodyFamily = InterFamily,
        monoFamily = JetBrainsMonoFamily
    ),
    PLUS_JAKARTA_SANS(
        id = "PLUS_JAKARTA_SANS",
        label = "San Francisco / Jakarta",
        styleTagEs = "Geométrica estilo iOS",
        styleTagEn = "iOS-style geometric",
        displayFamily = PlusJakartaSansFamily,
        bodyFamily = PlusJakartaSansFamily,
        monoFamily = JetBrainsMonoFamily
    ),
    NOTHING_DOT(
        id = "NOTHING_DOT",
        label = "Nothing Style (DotGothic16)",
        styleTagEs = "Matriz de puntos",
        styleTagEn = "Dot-matrix style",
        displayFamily = DotGothic16Family,
        bodyFamily = DotGothic16Family,
        monoFamily = DotGothic16Family,
        scaleFactor = 0.96f
    ),
    SILKSCREEN(
        id = "SILKSCREEN",
        label = "Silkscreen (Nothing Minimal)",
        styleTagEs = "Micro pixel limpio",
        styleTagEn = "Crisp micro-pixel",
        displayFamily = SilkscreenFamily,
        bodyFamily = SilkscreenFamily,
        monoFamily = SilkscreenFamily,
        scaleFactor = 0.88f
    ),
    PIXEL_RETRO(
        id = "PIXEL_RETRO",
        label = "Pixel Font (Press Start 2P)",
        styleTagEs = "Arcade 8-bit",
        styleTagEn = "8-bit arcade",
        displayFamily = PressStart2PFamily,
        bodyFamily = VT323Family,
        monoFamily = PressStart2PFamily,
        scaleFactor = 0.82f
    ),
    VT323_TERMINAL(
        id = "VT323_TERMINAL",
        label = "Pixel CRT (VT323)",
        styleTagEs = "Terminal retro",
        styleTagEn = "Retro CRT terminal",
        displayFamily = VT323Family,
        bodyFamily = VT323Family,
        monoFamily = VT323Family,
        scaleFactor = 1.08f
    ),
    JETBRAINS_MONO(
        id = "JETBRAINS_MONO",
        label = "JetBrains Mono",
        styleTagEs = "Monoespaciada cuantitativa",
        styleTagEn = "Quant monospace",
        displayFamily = JetBrainsMonoFamily,
        bodyFamily = JetBrainsMonoFamily,
        monoFamily = JetBrainsMonoFamily,
        scaleFactor = 0.94f
    ),
    SPACE_GROTESK(
        id = "SPACE_GROTESK",
        label = "Space Grotesk",
        styleTagEs = "Fintech técnica",
        styleTagEn = "Technical fintech",
        displayFamily = SpaceGroteskFamily,
        bodyFamily = SpaceGroteskFamily,
        monoFamily = JetBrainsMonoFamily
    ),
    OUTFIT(
        id = "OUTFIT",
        label = "Outfit",
        styleTagEs = "Moderna redondeada",
        styleTagEn = "Modern rounded",
        displayFamily = OutfitFamily,
        bodyFamily = OutfitFamily,
        monoFamily = JetBrainsMonoFamily
    ),
    POPPINS(
        id = "POPPINS",
        label = "Poppins",
        styleTagEs = "Geométrica amigable",
        styleTagEn = "Friendly geometric",
        displayFamily = PoppinsFamily,
        bodyFamily = PoppinsFamily,
        monoFamily = JetBrainsMonoFamily,
        scaleFactor = 0.96f
    ),
    MONTSERRAT(
        id = "MONTSERRAT",
        label = "Montserrat",
        styleTagEs = "Editorial elegante",
        styleTagEn = "Sleek editorial",
        displayFamily = MontserratFamily,
        bodyFamily = MontserratFamily,
        monoFamily = JetBrainsMonoFamily,
        scaleFactor = 0.96f
    ),
    ROBOTO_CONDENSED(
        id = "ROBOTO_CONDENSED",
        label = "Roboto Condensed",
        styleTagEs = "Alta densidad",
        styleTagEn = "High density",
        displayFamily = RobotoCondensedFamily,
        bodyFamily = RobotoCondensedFamily,
        monoFamily = JetBrainsMonoFamily
    );

    companion object {
        fun fromId(id: String?): AppFontOption =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

fun typographyFor(fontId: String): Typography {
    val opt = AppFontOption.fromId(fontId)
    val s = opt.scaleFactor
    val bodyS = if (opt == AppFontOption.PIXEL_RETRO) 1.08f else s
    val monoS = if (opt == AppFontOption.PIXEL_RETRO) 0.78f else s
    return Typography(
        displaySmall = TextStyle(
            fontFamily = opt.displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (26f * s).sp,
            lineHeight = (32f * s).sp,
            letterSpacing = (-0.5).sp
        ),
        titleLarge = TextStyle(
            fontFamily = opt.displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = opt.displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp
        ),
        titleSmall = TextStyle(
            fontFamily = opt.bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13f * bodyS).sp,
            lineHeight = (18f * bodyS).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = opt.bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15f * bodyS).sp,
            lineHeight = (21f * bodyS).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = opt.bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (13f * bodyS).sp,
            lineHeight = (18f * bodyS).sp
        ),
        bodySmall = TextStyle(
            fontFamily = opt.bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (11f * bodyS).sp,
            lineHeight = (15f * bodyS).sp
        ),
        labelLarge = TextStyle(
            fontFamily = opt.monoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13f * monoS).sp,
            lineHeight = (16f * monoS).sp,
            fontFeatureSettings = "tnum"
        ),
        labelMedium = TextStyle(
            fontFamily = opt.monoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * monoS).sp,
            lineHeight = (14f * monoS).sp,
            fontFeatureSettings = "tnum"
        ),
        labelSmall = TextStyle(
            fontFamily = opt.monoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (10f * monoS).sp,
            lineHeight = (13f * monoS).sp,
            fontFeatureSettings = "tnum"
        )
    )
}

val DegenTypography: Typography = typographyFor(AppFontOption.DEFAULT.id)
