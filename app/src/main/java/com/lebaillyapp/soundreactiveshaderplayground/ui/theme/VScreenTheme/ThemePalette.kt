
package com.lebaillyapp.soundreactiveshaderplayground.ui.theme.VScreenTheme

import androidx.compose.ui.graphics.Color

/**
 * Defines the complete color palette used by a Workbench theme.
 *
 * @property bgTop Top background gradient color.
 * @property bgBottom Bottom background gradient color.
 * @property plateTop Top surface color.
 * @property plateBottom Bottom surface color.
 * @property well Recessed surface color.
 * @property border Surface border color.
 * @property primary Main accent color.
 * @property secondary Secondary accent color.
 * @property warn Warning color.
 * @property error Error color.
 * @property ink Main text color.
 * @property inkMuted Secondary text color.
 * @property onPrimary Text or icon color displayed on primary surfaces.
 * @property knobDark Dark knob shading color.
 * @property knobLight Light knob shading color.
 * @property shaderTint RGB tint applied to the shader.
 */
data class ThemePalette(
    val bgTop: Color,
    val bgBottom: Color,
    val plateTop: Color,
    val plateBottom: Color,
    val well: Color,
    val border: Color,
    val primary: Color,
    val secondary: Color,
    val warn: Color,
    val error: Color,
    val ink: Color,
    val inkMuted: Color,
    val onPrimary: Color,
    val knobDark: Color,
    val knobLight: Color,
    val shaderTint: Triple<Float, Float, Float>
)

/**
 * Returns the color palette associated with a Workbench theme.
 *
 * @param theme Selected Workbench theme.
 * @return Complete palette for the selected theme.
 */
fun paletteFor(theme: WorkbenchTheme): ThemePalette = when (theme) {

    WorkbenchTheme.DONUT_AUBERGINE -> ThemePalette(
        Color(0xFF1D1022), Color(0xFF0B060D),
        Color(0xFF2D1935), Color(0xFF140B18),
        Color(0xFF0A050C), Color(0xFF5D3A69),
        Color(0xFFFF79C6), Color(0xFFFFD180),
        Color(0xFFFFB86C), Color(0xFFFF5555),
        Color(0xFFFDF5FA), Color(0xFFB596BD),
        Color(0xFF1C0818), Color(0xFF473152),
        Color(0xFFF5D8EC), Triple(0.14f, 0.06f, 0.16f)
    )

    WorkbenchTheme.DUB_ACID -> ThemePalette(
        Color(0xFF10151C), Color(0xFF05070A),
        Color(0xFF1E2632), Color(0xFF0D1117),
        Color(0xFF05070A), Color(0xFF344156),
        Color(0xFFD9FF4E), Color(0xFFB388FF),
        Color(0xFFFFAB40), Color(0xFFFF5252),
        Color(0xFFF4F7EE), Color(0xFF8E9BB0),
        Color(0xFF0D1202), Color(0xFF3B434E),
        Color(0xFFE4EBD8), Triple(0.08f, 0.13f, 0.05f)
    )

    WorkbenchTheme.TAPE_CREAM -> ThemePalette(
        Color(0xFF211A15), Color(0xFF0D0A08),
        Color(0xFF352920), Color(0xFF18110D),
        Color(0xFF090706), Color(0xFF765A46),
        Color(0xFFE87958), Color(0xFF75A6CE),
        Color(0xFFE5A34B), Color(0xFFDF5148),
        Color(0xFFFFF1DF), Color(0xFFBBA58F),
        Color(0xFF24100A), Color(0xFF554238),
        Color(0xFFF3E2CB), Triple(0.15f, 0.10f, 0.07f)
    )

    WorkbenchTheme.MIAMI_CRT -> ThemePalette(
        Color(0xFF140D2B), Color(0xFF06040E),
        Color(0xFF231747), Color(0xFF0E091F),
        Color(0xFF05030C), Color(0xFF56388A),
        Color(0xFF38F8FF), Color(0xFFFF3EA5),
        Color(0xFFFFC857), Color(0xFFFF4D6D),
        Color(0xFFF5F8FF), Color(0xFF9D8EC7),
        Color(0xFF04181E), Color(0xFF3A2C63),
        Color(0xFFE3F9FF), Triple(0.08f, 0.06f, 0.19f)
    )

    WorkbenchTheme.SOLAR_BRAUN -> ThemePalette(
        Color(0xFF1A1918), Color(0xFF0A0A09),
        Color(0xFF292725), Color(0xFF141312),
        Color(0xFF080807), Color(0xFF4A4642),
        Color(0xFFFF6B1A), Color(0xFFE8D5B7),
        Color(0xFFF59E0B), Color(0xFFEF4444),
        Color(0xFFF6F2EB), Color(0xFF9C948A),
        Color(0xFF1A0900), Color(0xFF3F3B37),
        Color(0xFFEAE3D7), Triple(0.11f, 0.10f, 0.09f)
    )

    WorkbenchTheme.MATCHA_LAB -> ThemePalette(
        Color(0xFF111C16), Color(0xFF060B08),
        Color(0xFF1B2E24), Color(0xFF0C1510),
        Color(0xFF050A07), Color(0xFF345744),
        Color(0xFF9BE564), Color(0xFFE08E55),
        Color(0xFFEAB308), Color(0xFFF87171),
        Color(0xFFF1F7F2), Color(0xFF8AA896),
        Color(0xFF0C1A06), Color(0xFF2E4739),
        Color(0xFFE6F2D9), Triple(0.07f, 0.12f, 0.09f)
    )

    WorkbenchTheme.COBALT_VFD -> ThemePalette(
        Color(0xFF0A1626), Color(0xFF040912),
        Color(0xFF122640), Color(0xFF081220),
        Color(0xFF03070E), Color(0xFF294D7A),
        Color(0xFF4CD7FF), Color(0xFFFFB74D),
        Color(0xFFFFCA28), Color(0xFFFF5252),
        Color(0xFFEFF8FF), Color(0xFF84A3C4),
        Color(0xFF041521), Color(0xFF243D5C),
        Color(0xFFDDF1FF), Triple(0.05f, 0.10f, 0.18f)
    )

    WorkbenchTheme.OXBLOOD_DUB -> ThemePalette(
        Color(0xFF210E14), Color(0xFF0C0407),
        Color(0xFF341620), Color(0xFF18090E),
        Color(0xFF090305), Color(0xFF663143),
        Color(0xFFE5A93C), Color(0xFFFF7A90),
        Color(0xFFF59E0B), Color(0xFFEF4444),
        Color(0xFFFDF3F5), Color(0xFFC295A3),
        Color(0xFF211200), Color(0xFF4F2836),
        Color(0xFFF7E2C0), Triple(0.16f, 0.06f, 0.09f)
    )

    WorkbenchTheme.ARCTIC_DAW -> ThemePalette(
        Color(0xFF111B28), Color(0xFF060B12),
        Color(0xFF1B2A3B), Color(0xFF0B1420),
        Color(0xFF050A10), Color(0xFF3C536D),
        Color(0xFF65B8F5), Color(0xFFA5BBD0),
        Color(0xFFFFC36A), Color(0xFFFF626E),
        Color(0xFFEAF4FF), Color(0xFF91A9C0),
        Color(0xFF071727), Color(0xFF34495E),
        Color(0xFFE4F2FF), Triple(0.07f, 0.11f, 0.17f)
    )

    WorkbenchTheme.MONO_GRAPHITE -> ThemePalette(
        Color(0xFF191919), Color(0xFF080808),
        Color(0xFF292929), Color(0xFF121212),
        Color(0xFF050505), Color(0xFF484848),
        Color(0xFFE5E5E5), Color(0xFF929292),
        Color(0xFFFFC66D), Color(0xFFFF6262),
        Color(0xFFF4F4F4), Color(0xFF999999),
        Color(0xFF151515), Color(0xFF404040),
        Color(0xFFECECEC), Triple(0.10f, 0.10f, 0.10f)
    )

    WorkbenchTheme.PHOSPHOR_GREEN -> ThemePalette(
        Color(0xFF102016), Color(0xFF050D08),
        Color(0xFF193321), Color(0xFF0A170E),
        Color(0xFF030905), Color(0xFF356B43),
        Color(0xFF65FF91), Color(0xFFB5E5B9),
        Color(0xFFE9E56B), Color(0xFFFF6B6B),
        Color(0xFFE5FFE9), Color(0xFF83B88E),
        Color(0xFF071B0D), Color(0xFF294A32),
        Color(0xFFDDF8E0), Triple(0.05f, 0.16f, 0.08f)
    )

    WorkbenchTheme.AMBER_SCOPE -> ThemePalette(
        Color(0xFF21170B), Color(0xFF0B0703),
        Color(0xFF382713), Color(0xFF191006),
        Color(0xFF090501), Color(0xFF72502A),
        Color(0xFFFFB547), Color(0xFFF07835),
        Color(0xFFFFD36A), Color(0xFFFF6252),
        Color(0xFFFFF2D5), Color(0xFFBDA17A),
        Color(0xFF241504), Color(0xFF58432A),
        Color(0xFFF8E5C5), Triple(0.17f, 0.10f, 0.04f)
    )

    WorkbenchTheme.ULTRAVIOLET_PLASMA -> ThemePalette(
        Color(0xFF171025), Color(0xFF080510),
        Color(0xFF281A3E), Color(0xFF110A20),
        Color(0xFF06030C), Color(0xFF59427D),
        Color(0xFFB8A0FF), Color(0xFFF080D0),
        Color(0xFFFFC66D), Color(0xFFFF657A),
        Color(0xFFF6F0FF), Color(0xFFAA98C5),
        Color(0xFF1A1030), Color(0xFF44345D),
        Color(0xFFE9DFFF), Triple(0.12f, 0.07f, 0.19f)
    )

    WorkbenchTheme.DEEP_TEAL -> ThemePalette(
        Color(0xFF101D1B), Color(0xFF050B0A),
        Color(0xFF1B302D), Color(0xFF0B1715),
        Color(0xFF030807), Color(0xFF35665D),
        Color(0xFF50D8C0), Color(0xFF8BC7AE),
        Color(0xFFE8BE65), Color(0xFFFF6D70),
        Color(0xFFE9FFF9), Color(0xFF8DB9AD),
        Color(0xFF06201A), Color(0xFF2C4943),
        Color(0xFFDDF5ED), Triple(0.05f, 0.13f, 0.12f)
    )

    WorkbenchTheme.RUST_ENGINE -> ThemePalette(
        Color(0xFF1D120F), Color(0xFF0A0605),
        Color(0xFF33201A), Color(0xFF170D0A),
        Color(0xFF070403), Color(0xFF704538),
        Color(0xFFF07850), Color(0xFFD5A078),
        Color(0xFFE9B04B), Color(0xFFDC4E46),
        Color(0xFFFFEEE5), Color(0xFFB99A8D),
        Color(0xFF261008), Color(0xFF50372E),
        Color(0xFFF0DCCD), Triple(0.16f, 0.07f, 0.05f)
    )

    WorkbenchTheme.NOIR_PLUM -> ThemePalette(
        Color(0xFF1B1020), Color(0xFF09050C),
        Color(0xFF2C1934), Color(0xFF130A18),
        Color(0xFF060309), Color(0xFF60436D),
        Color(0xFFE1A5FF), Color(0xFFA58BDB),
        Color(0xFFFFC66D), Color(0xFFFF657A),
        Color(0xFFF9F0FF), Color(0xFFB69BBF),
        Color(0xFF210E2B), Color(0xFF493352),
        Color(0xFFEEDDF5), Triple(0.13f, 0.06f, 0.16f)
    )

    WorkbenchTheme.OBSIDIAN_RED -> ThemePalette(
        Color(0xFF1B1012), Color(0xFF090506),
        Color(0xFF30191D), Color(0xFF140A0C),
        Color(0xFF060304), Color(0xFF66333A),
        Color(0xFFFF5268), Color(0xFFE0A0A0),
        Color(0xFFFFB347), Color(0xFFFF4545),
        Color(0xFFFFF0F1), Color(0xFFB9969A),
        Color(0xFF29070C), Color(0xFF4B3034),
        Color(0xFFF3DADD), Triple(0.16f, 0.05f, 0.07f)
    )

    WorkbenchTheme.GLACIER_BLUE -> ThemePalette(
        Color(0xFF0D1923), Color(0xFF040A10),
        Color(0xFF182A3A), Color(0xFF091520),
        Color(0xFF03070B), Color(0xFF355D7A),
        Color(0xFF7CE6FF), Color(0xFF78A9FF),
        Color(0xFFFFD27A), Color(0xFFFF6678),
        Color(0xFFEAFBFF), Color(0xFF91B5CA),
        Color(0xFF071A28), Color(0xFF2C465B),
        Color(0xFFDDF7FF), Triple(0.05f, 0.12f, 0.19f)
    )

    // New themes

    WorkbenchTheme.CARBON_FIBER -> ThemePalette(
        Color(0xFF202326), Color(0xFF090B0D),
        Color(0xFF30363A), Color(0xFF15191C),
        Color(0xFF07090A), Color(0xFF59636A),
        Color(0xFFB7C7D1), Color(0xFF6F8C9B),
        Color(0xFFE9B45B), Color(0xFFFF5F61),
        Color(0xFFF0F4F6), Color(0xFF9BAAB1),
        Color(0xFF182027), Color(0xFF414B51),
        Color(0xFFE1E9ED), Triple(0.12f, 0.14f, 0.16f)
    )

    WorkbenchTheme.LASER_LIME -> ThemePalette(
        Color(0xFF18200C), Color(0xFF070A04),
        Color(0xFF283515), Color(0xFF111A09),
        Color(0xFF050703), Color(0xFF536B2D),
        Color(0xFFC6FF36), Color(0xFF8FE35B),
        Color(0xFFFFD166), Color(0xFFFF5C55),
        Color(0xFFF4FFE3), Color(0xFFA5B98A),
        Color(0xFF172304), Color(0xFF3C5020),
        Color(0xFFE6F5C9), Triple(0.13f, 0.18f, 0.04f)
    )

    WorkbenchTheme.NEON_CORAL -> ThemePalette(
        Color(0xFF281719), Color(0xFF0D080A),
        Color(0xFF3D2427), Color(0xFF1B1012),
        Color(0xFF090506), Color(0xFF78454A),
        Color(0xFFFF786E), Color(0xFFFFB18A),
        Color(0xFFFFD166), Color(0xFFFF4858),
        Color(0xFFFFF2EF), Color(0xFFC49A95),
        Color(0xFF301013), Color(0xFF58383B),
        Color(0xFFFFE1D9), Triple(0.18f, 0.08f, 0.08f)
    )

    WorkbenchTheme.SYNTH_ORCHID -> ThemePalette(
        Color(0xFF21132A), Color(0xFF09050E),
        Color(0xFF352043), Color(0xFF170D20),
        Color(0xFF06030A), Color(0xFF69477C),
        Color(0xFFDF9BFF), Color(0xFF9DBBFF),
        Color(0xFFFFCB73), Color(0xFFFF657D),
        Color(0xFFFAF1FF), Color(0xFFBDA3CA),
        Color(0xFF281337), Color(0xFF51375E),
        Color(0xFFEFDFFF), Triple(0.16f, 0.07f, 0.20f)
    )

    WorkbenchTheme.PETROL_NOIR -> ThemePalette(
        Color(0xFF0B2426), Color(0xFF030B0D),
        Color(0xFF14383A), Color(0xFF08191B),
        Color(0xFF020708), Color(0xFF32676A),
        Color(0xFF45E0D0), Color(0xFF74B9C1),
        Color(0xFFE9C46A), Color(0xFFFF626B),
        Color(0xFFE9FFFF), Color(0xFF8EB9B9),
        Color(0xFF062626), Color(0xFF285052),
        Color(0xFFD9F6F2), Triple(0.03f, 0.16f, 0.17f)
    )

    WorkbenchTheme.GOLDEN_VU -> ThemePalette(
        Color(0xFF282012), Color(0xFF0D0904),
        Color(0xFF40321C), Color(0xFF1C150A),
        Color(0xFF090602), Color(0xFF80663A),
        Color(0xFFFFD477), Color(0xFFE3A94F),
        Color(0xFFFFE29A), Color(0xFFFF6655),
        Color(0xFFFFF5DF), Color(0xFFC2AE86),
        Color(0xFF30200A), Color(0xFF5A4728),
        Color(0xFFF6E7C7), Triple(0.18f, 0.13f, 0.05f)
    )

    WorkbenchTheme.CYBER_MAGENTA -> ThemePalette(
        Color(0xFF261326), Color(0xFF0A050C),
        Color(0xFF3C1E3B), Color(0xFF190C1B),
        Color(0xFF070309), Color(0xFF754477),
        Color(0xFFFF4FCB), Color(0xFF8DA7FF),
        Color(0xFFFFC76A), Color(0xFFFF5268),
        Color(0xFFFFF0FC), Color(0xFFC09AB9),
        Color(0xFF2D0928), Color(0xFF563451),
        Color(0xFFF6DFF0), Triple(0.17f, 0.05f, 0.16f)
    )

    WorkbenchTheme.MINT_OSCILLATOR -> ThemePalette(
        Color(0xFF142522), Color(0xFF060B0A),
        Color(0xFF213B35), Color(0xFF0D1B18),
        Color(0xFF040806), Color(0xFF416D61),
        Color(0xFF91F2C5), Color(0xFF8ACBD0),
        Color(0xFFFFD27A), Color(0xFFFF6872),
        Color(0xFFEFFFF7), Color(0xFF9BBDB0),
        Color(0xFF102B20), Color(0xFF34564A),
        Color(0xFFDDF5E9), Triple(0.06f, 0.16f, 0.12f)
    )

    WorkbenchTheme.VOLCANIC_ASH -> ThemePalette(
        Color(0xFF261711), Color(0xFF0B0706),
        Color(0xFF3B2720), Color(0xFF1A100D),
        Color(0xFF070403), Color(0xFF70483A),
        Color(0xFFFF824F), Color(0xFFD5A28A),
        Color(0xFFFFC45C), Color(0xFFFF4E43),
        Color(0xFFFFF1E9), Color(0xFFBDA093),
        Color(0xFF351207), Color(0xFF583A30),
        Color(0xFFF5DED2), Triple(0.19f, 0.08f, 0.04f)
    )

    WorkbenchTheme.ROYAL_INDIGO -> ThemePalette(
        Color(0xFF171B35), Color(0xFF070914),
        Color(0xFF252D50), Color(0xFF10152B),
        Color(0xFF040611), Color(0xFF485887),
        Color(0xFF8DA7FF), Color(0xFFC1C8F5),
        Color(0xFFFFD17B), Color(0xFFFF6878),
        Color(0xFFF0F2FF), Color(0xFFA0A9CC),
        Color(0xFF151D43), Color(0xFF3B4569),
        Color(0xFFE0E6FF), Triple(0.08f, 0.09f, 0.20f)
    )
}
