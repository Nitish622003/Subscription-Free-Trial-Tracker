package com.app.myapplication.ui.design.theme

/**
 * Curated palettes for the eight rebuilt themes. Every theme has an independently
 * art-directed light and dark set (not an inverted copy), including its own aurora
 * stops, category colors and chart ramp. Values are packed ARGB [Long]s.
 */
internal fun paletteFor(theme: AppThemeId, dark: Boolean): ThemeTokens =
    when (theme) {
        AppThemeId.SAGE -> if (dark) SAGE_DARK else SAGE_LIGHT
        AppThemeId.OCEAN -> if (dark) OCEAN_DARK else OCEAN_LIGHT
        AppThemeId.CLAY -> if (dark) CLAY_DARK else CLAY_LIGHT
        AppThemeId.FOREST -> if (dark) FOREST_DARK else FOREST_LIGHT
        AppThemeId.SAND -> if (dark) SAND_DARK else SAND_LIGHT
        AppThemeId.MIDNIGHT -> if (dark) MIDNIGHT_DARK else MIDNIGHT_LIGHT
        AppThemeId.ROSE -> if (dark) ROSE_DARK else ROSE_LIGHT
        AppThemeId.MONO -> if (dark) MONO_DARK else MONO_LIGHT
        AppThemeId.CUPERTINO -> if (dark) CUPERTINO_DARK else CUPERTINO_LIGHT
    }

// ---------------------------------------------------------------------------
// Aurora Mint (sage) — Aurora Glass flagship: ivory / obsidian + mint-cyan
// ---------------------------------------------------------------------------
private val SAGE_LIGHT = ThemeSpec(
    background = 0xFFF3F7F3, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE9F2EC, inset = 0xFFE2EDE6,
    ink = 0xFF0B1A14, muted = 0xFF53695F, outline = 0xFFC3D5CA,
    primary = 0xFF0E8F6E, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFC6F2E0, onPrimaryContainer = 0xFF03382A,
    secondary = 0xFF2C9C8F, tertiary = 0xFF4C7AFF,
    heroStart = 0xFF0A3D32, heroEnd = 0xFF0F8A6C, onHero = 0xFFF1FFFA, onHeroMuted = 0xFFB6DDD0,
    auroraA = 0xFF6EE7C8, auroraB = 0xFF38BDF8, auroraC = 0xFFA7F3D0, auroraD = 0xFFC4B5FD,
    catTrial = 0xFFD98200, catWarranty = 0xFF3B7FE8, catInsurance = 0xFF8B5CF6, catOther = 0xFF64748B,
    chart = listOf(0xFF0E8F6E, 0xFF2C9C8F, 0xFF4C7AFF, 0xFFE09A2B, 0xFFD95C7A),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.56f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.50f
).toTokens(false)

private val SAGE_DARK = ThemeSpec(
    background = 0xFF06110D, surface = 0xFF0D1C16, surfaceHigh = 0xFF13271F, inset = 0xFF0A1712,
    ink = 0xFFE9F5EF, muted = 0xFF92ADA1, outline = 0xFF233C33,
    primary = 0xFF4BE3B8, onPrimary = 0xFF04241B, primaryContainer = 0xFF104838, onPrimaryContainer = 0xFFB8F5DF,
    secondary = 0xFF5CD6E8, tertiary = 0xFFA5B4FC,
    heroStart = 0xFF0A2C24, heroEnd = 0xFF115F4D, onHero = 0xFFECFFF8, onHeroMuted = 0xFF9CCDBD,
    auroraA = 0xFF2DD4BF, auroraB = 0xFF22D3EE, auroraC = 0xFF34D399, auroraD = 0xFF818CF8,
    catTrial = 0xFFF2B24C, catWarranty = 0xFF7AB0FF, catInsurance = 0xFFB79CFF, catOther = 0xFF9AA8A0,
    chart = listOf(0xFF4BE3B8, 0xFF5CD6E8, 0xFFA5B4FC, 0xFFF2B24C, 0xFFF58BA5),
    glassTint = 0xFF0E1F19, glassAlpha = 0.46f, glassBorder = 0xFF9AF5DC, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.62f
).toTokens(true)

// ---------------------------------------------------------------------------
// Cobalt Current (ocean) — Electric Cobalt: midnight blue + electric azure
// ---------------------------------------------------------------------------
private val OCEAN_LIGHT = ThemeSpec(
    background = 0xFFF1F5FF, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE6EDFF, inset = 0xFFDBE5FB,
    ink = 0xFF08142E, muted = 0xFF4C5E82, outline = 0xFFC0CFEC,
    primary = 0xFF1D4ED8, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFD2E0FF, onPrimaryContainer = 0xFF0A1F5C,
    secondary = 0xFF0891B2, tertiary = 0xFF7C3AED,
    heroStart = 0xFF0A1F5C, heroEnd = 0xFF1D4ED8, onHero = 0xFFF5F8FF, onHeroMuted = 0xFFB7C8F5,
    auroraA = 0xFF38BDF8, auroraB = 0xFF6366F1, auroraC = 0xFF22D3EE, auroraD = 0xFFA78BFA,
    catTrial = 0xFFD97706, catWarranty = 0xFF2563EB, catInsurance = 0xFF7C3AED, catOther = 0xFF64748B,
    chart = listOf(0xFF1D4ED8, 0xFF0891B2, 0xFF7C3AED, 0xFF06B6D4, 0xFFE08A1E),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.55f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.58f
).toTokens(false)

private val OCEAN_DARK = ThemeSpec(
    background = 0xFF040A1B, surface = 0xFF0A1630, surfaceHigh = 0xFF112247, inset = 0xFF071125,
    ink = 0xFFE6EEFF, muted = 0xFF8DA4CF, outline = 0xFF21355F,
    primary = 0xFF6D9BFF, onPrimary = 0xFF04102E, primaryContainer = 0xFF17357A, onPrimaryContainer = 0xFFCFE0FF,
    secondary = 0xFF38D3F0, tertiary = 0xFFA78BFA,
    heroStart = 0xFF0D2366, heroEnd = 0xFF1E52E0, onHero = 0xFFF2F6FF, onHeroMuted = 0xFFA9C0F5,
    auroraA = 0xFF2563EB, auroraB = 0xFF06B6D4, auroraC = 0xFF7C3AED, auroraD = 0xFF38BDF8,
    catTrial = 0xFFF2B24C, catWarranty = 0xFF6D9BFF, catInsurance = 0xFFB79CFF, catOther = 0xFF95A6C6,
    chart = listOf(0xFF6D9BFF, 0xFF38D3F0, 0xFFA78BFA, 0xFF22D3EE, 0xFFF2B24C),
    glassTint = 0xFF0B1630, glassAlpha = 0.46f, glassBorder = 0xFF7FA5FF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.70f
).toTokens(true)

// ---------------------------------------------------------------------------
// Ember Clay (clay) — Porcelain Editorial: ivory paper + terracotta + serif
// ---------------------------------------------------------------------------
private val CLAY_LIGHT = ThemeSpec(
    background = 0xFFFAF5EE, surface = 0xFFFFFDF9, surfaceHigh = 0xFFF3EADF, inset = 0xFFEFE4D6,
    ink = 0xFF221A15, muted = 0xFF6C5C50, outline = 0xFFD7C8B8,
    primary = 0xFFB4492A, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFF7D8CB, onPrimaryContainer = 0xFF4A1608,
    secondary = 0xFF8A6B4F, tertiary = 0xFF3F6B57,
    heroStart = 0xFF3A1D12, heroEnd = 0xFFAE4728, onHero = 0xFFFFF7F1, onHeroMuted = 0xFFEBC8B9,
    auroraA = 0xFFE9A178, auroraB = 0xFFD97757, auroraC = 0xFFF2C9A8, auroraD = 0xFFB7C4A3,
    catTrial = 0xFFC2751A, catWarranty = 0xFF4D6E8F, catInsurance = 0xFF7A5C8E, catOther = 0xFF7A6A5E,
    chart = listOf(0xFFB4492A, 0xFF3F6B57, 0xFFC68A2E, 0xFF7A5C8E, 0xFF4D6E8F),
    glassTint = 0xFFFFFDF9, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.34f
).toTokens(false)

private val CLAY_DARK = ThemeSpec(
    background = 0xFF1A110C, surface = 0xFF261812, surfaceHigh = 0xFF322117, inset = 0xFF21150F,
    ink = 0xFFF7ECE2, muted = 0xFFBBA08F, outline = 0xFF4A3325,
    primary = 0xFFEE8B62, onPrimary = 0xFF3A1508, primaryContainer = 0xFF5C2A17, onPrimaryContainer = 0xFFFFD9C9,
    secondary = 0xFFD9B08C, tertiary = 0xFFA8C3A0,
    heroStart = 0xFF2A1810, heroEnd = 0xFF7C3721, onHero = 0xFFFFF4EC, onHeroMuted = 0xFFD6AE9A,
    auroraA = 0xFFC2683F, auroraB = 0xFF8E4A2E, auroraC = 0xFFD9A16B, auroraD = 0xFF6E8B74,
    catTrial = 0xFFE8A85A, catWarranty = 0xFF8FB2D6, catInsurance = 0xFFC6A2DD, catOther = 0xFFB8A292,
    chart = listOf(0xFFEE8B62, 0xFFA8C3A0, 0xFFE0B25C, 0xFFC6A2DD, 0xFF8FB2D6),
    glassTint = 0xFF261812, glassAlpha = 0.52f, glassBorder = 0xFFF2B594, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.42f
).toTokens(true)

// ---------------------------------------------------------------------------
// Alpine Glass (forest) — Aurora Glass: deep pine + celadon + warm brass
// ---------------------------------------------------------------------------
private val FOREST_LIGHT = ThemeSpec(
    background = 0xFFF1F6F1, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE4EEE5, inset = 0xFFDCE9DE,
    ink = 0xFF0F1E16, muted = 0xFF50655A, outline = 0xFFBCCFC2,
    primary = 0xFF1F6B4A, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFCCEAD7, onPrimaryContainer = 0xFF092E1F,
    secondary = 0xFF5E8C6A, tertiary = 0xFFA57A2E,
    heroStart = 0xFF113326, heroEnd = 0xFF2A7A57, onHero = 0xFFF2FBF5, onHeroMuted = 0xFFB6D8C3,
    auroraA = 0xFF7ED9A7, auroraB = 0xFF4FB3A8, auroraC = 0xFFC8E6B8, auroraD = 0xFFE3C07A,
    catTrial = 0xFFB87714, catWarranty = 0xFF3B7EA1, catInsurance = 0xFF7B61A8, catOther = 0xFF5F7268,
    chart = listOf(0xFF1F6B4A, 0xFF5E8C6A, 0xFFA57A2E, 0xFF2F8A86, 0xFF7B61A8),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.56f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.46f
).toTokens(false)

private val FOREST_DARK = ThemeSpec(
    background = 0xFF07130E, surface = 0xFF0D1F17, surfaceHigh = 0xFF142B20, inset = 0xFF0A1913,
    ink = 0xFFE6F3EA, muted = 0xFF8EAA99, outline = 0xFF213D2F,
    primary = 0xFF6BD3A3, onPrimary = 0xFF05251A, primaryContainer = 0xFF1A4A37, onPrimaryContainer = 0xFFC4F2DB,
    secondary = 0xFF9BC4A6, tertiary = 0xFFDFB86A,
    heroStart = 0xFF0C2A1E, heroEnd = 0xFF1C6045, onHero = 0xFFEEFBF3, onHeroMuted = 0xFF9CC7B1,
    auroraA = 0xFF2FA373, auroraB = 0xFF3E8E8A, auroraC = 0xFF6FBF8E, auroraD = 0xFFC9A45C,
    catTrial = 0xFFF0BE6A, catWarranty = 0xFF7FB8DA, catInsurance = 0xFFB8A2E4, catOther = 0xFF9DB3A5,
    chart = listOf(0xFF6BD3A3, 0xFF9BC4A6, 0xFFDFB86A, 0xFF54B8B4, 0xFFB8A2E4),
    glassTint = 0xFF0D1F17, glassAlpha = 0.46f, glassBorder = 0xFF8FE0BE, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.52f
).toTokens(true)

// ---------------------------------------------------------------------------
// Solar Sand (sand) — Porcelain Editorial: bone + amber + olive-black
// ---------------------------------------------------------------------------
private val SAND_LIGHT = ThemeSpec(
    background = 0xFFFBF6E9, surface = 0xFFFFFDF6, surfaceHigh = 0xFFF4ECD8, inset = 0xFFEFE5CC,
    ink = 0xFF221D0D, muted = 0xFF6C6145, outline = 0xFFD9CBA7,
    primary = 0xFFAE7810, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFF8E2B3, onPrimaryContainer = 0xFF3D2A02,
    secondary = 0xFF6B7A3A, tertiary = 0xFF9A4A2E,
    heroStart = 0xFF392B0B, heroEnd = 0xFFA76F12, onHero = 0xFFFFF9E8, onHeroMuted = 0xFFE6CF9E,
    auroraA = 0xFFF2C14E, auroraB = 0xFFE89B4C, auroraC = 0xFFD9D48A, auroraD = 0xFFC97B5A,
    catTrial = 0xFFC47A10, catWarranty = 0xFF4E7A8A, catInsurance = 0xFF8D5C7A, catOther = 0xFF7C7058,
    chart = listOf(0xFFAE7810, 0xFF6B7A3A, 0xFF9A4A2E, 0xFF4E7A8A, 0xFF8D5C7A),
    glassTint = 0xFFFFFDF6, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.34f
).toTokens(false)

private val SAND_DARK = ThemeSpec(
    background = 0xFF1A150A, surface = 0xFF251E10, surfaceHigh = 0xFF322816, inset = 0xFF20190C,
    ink = 0xFFF7EED9, muted = 0xFFBCAA84, outline = 0xFF4A3D23,
    primary = 0xFFF0B743, onPrimary = 0xFF3A2800, primaryContainer = 0xFF5C4514, onPrimaryContainer = 0xFFFFE0A3,
    secondary = 0xFFB9C17A, tertiary = 0xFFE08B66,
    heroStart = 0xFF2C220C, heroEnd = 0xFF7C5A16, onHero = 0xFFFFF9EA, onHeroMuted = 0xFFD8C296,
    auroraA = 0xFFC9963A, auroraB = 0xFFA86A2E, auroraC = 0xFF9AA062, auroraD = 0xFFB56B4E,
    catTrial = 0xFFF0B743, catWarranty = 0xFF88B3CC, catInsurance = 0xFFC99BB8, catOther = 0xFFB8A98B,
    chart = listOf(0xFFF0B743, 0xFFB9C17A, 0xFFE08B66, 0xFF88B3CC, 0xFFC99BB8),
    glassTint = 0xFF251E10, glassAlpha = 0.52f, glassBorder = 0xFFEBC980, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.42f
).toTokens(true)

// ---------------------------------------------------------------------------
// Violet Nebula (midnight) — Electric Cobalt: ink + violet + fuchsia
// ---------------------------------------------------------------------------
private val MIDNIGHT_LIGHT = ThemeSpec(
    background = 0xFFF5F2FD, surface = 0xFFFFFFFF, surfaceHigh = 0xFFECE6FA, inset = 0xFFE3DAF7,
    ink = 0xFF1A0F33, muted = 0xFF5B4E80, outline = 0xFFCBBDEA,
    primary = 0xFF6D28D9, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFE3D3FF, onPrimaryContainer = 0xFF260A5E,
    secondary = 0xFFC026D3, tertiary = 0xFF2563EB,
    heroStart = 0xFF2A0E63, heroEnd = 0xFF6D28D9, onHero = 0xFFF8F4FF, onHeroMuted = 0xFFCDB8F5,
    auroraA = 0xFFA855F7, auroraB = 0xFFEC4899, auroraC = 0xFF818CF8, auroraD = 0xFF22D3EE,
    catTrial = 0xFFD97706, catWarranty = 0xFF3B82F6, catInsurance = 0xFFA855F7, catOther = 0xFF6B6480,
    chart = listOf(0xFF6D28D9, 0xFFC026D3, 0xFF4F46E5, 0xFF0891B2, 0xFFE08A1E),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.55f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.58f
).toTokens(false)

private val MIDNIGHT_DARK = ThemeSpec(
    background = 0xFF0A0615, surface = 0xFF140D28, surfaceHigh = 0xFF1E143A, inset = 0xFF100920,
    ink = 0xFFEFE7FF, muted = 0xFFA292C9, outline = 0xFF34245E,
    primary = 0xFFB794FF, onPrimary = 0xFF230A55, primaryContainer = 0xFF3E2387, onPrimaryContainer = 0xFFE4D4FF,
    secondary = 0xFFF472D0, tertiary = 0xFF7EA6FF,
    heroStart = 0xFF1F0E4F, heroEnd = 0xFF5B21B6, onHero = 0xFFF8F4FF, onHeroMuted = 0xFFBFA8F0,
    auroraA = 0xFF7C3AED, auroraB = 0xFFDB2777, auroraC = 0xFF4F46E5, auroraD = 0xFF06B6D4,
    catTrial = 0xFFF2B24C, catWarranty = 0xFF7EA6FF, catInsurance = 0xFFC28BFF, catOther = 0xFFA79BCB,
    chart = listOf(0xFFB794FF, 0xFFF472D0, 0xFF7EA6FF, 0xFF38D3F0, 0xFFF2B24C),
    glassTint = 0xFF140D28, glassAlpha = 0.46f, glassBorder = 0xFFC4A8FF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.70f
).toTokens(true)

// ---------------------------------------------------------------------------
// Rosé Quartz (rose) — Editorial Glass: blush + rose/plum + soft glass
// ---------------------------------------------------------------------------
private val ROSE_LIGHT = ThemeSpec(
    background = 0xFFFBF2F4, surface = 0xFFFFFCFD, surfaceHigh = 0xFFF7E6EB, inset = 0xFFF2DCE3,
    ink = 0xFF2A1620, muted = 0xFF745965, outline = 0xFFDEC1CC,
    primary = 0xFFB23A6B, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFF9D2E0, onPrimaryContainer = 0xFF4E0F2B,
    secondary = 0xFF8A4F86, tertiary = 0xFFC88A6E,
    heroStart = 0xFF3D1630, heroEnd = 0xFFB23A6B, onHero = 0xFFFFF6FA, onHeroMuted = 0xFFEBC2D3,
    auroraA = 0xFFF4A6C1, auroraB = 0xFFD18BC9, auroraC = 0xFFF7C9B8, auroraD = 0xFFC9B6F0,
    catTrial = 0xFFC97A3A, catWarranty = 0xFF6B7FC4, catInsurance = 0xFFA45BA8, catOther = 0xFF7C6570,
    chart = listOf(0xFFB23A6B, 0xFF8A4F86, 0xFFC88A6E, 0xFF6B7FC4, 0xFF6E9A7A),
    glassTint = 0xFFFFFCFD, glassAlpha = 0.62f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.40f
).toTokens(false)

private val ROSE_DARK = ThemeSpec(
    background = 0xFF190D14, surface = 0xFF25131D, surfaceHigh = 0xFF331B28, inset = 0xFF1F1019,
    ink = 0xFFFAE9F1, muted = 0xFFC2A0B0, outline = 0xFF4B2A3A,
    primary = 0xFFF58BB4, onPrimary = 0xFF431026, primaryContainer = 0xFF5F2140, onPrimaryContainer = 0xFFFFD4E3,
    secondary = 0xFFD3A0CF, tertiary = 0xFFF0B598,
    heroStart = 0xFF2E1324, heroEnd = 0xFF7D2C50, onHero = 0xFFFFF5FA, onHeroMuted = 0xFFDDB6C8,
    auroraA = 0xFFC75B93, auroraB = 0xFF8B5CA8, auroraC = 0xFFD99480, auroraD = 0xFF8E7DD6,
    catTrial = 0xFFF0B07A, catWarranty = 0xFF9EB0F0, catInsurance = 0xFFD99BE0, catOther = 0xFFBAA0AE,
    chart = listOf(0xFFF58BB4, 0xFFD3A0CF, 0xFFF0B598, 0xFF9EB0F0, 0xFFA8D3B5),
    glassTint = 0xFF25131D, glassAlpha = 0.52f, glassBorder = 0xFFF7B3CE, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.50f
).toTokens(true)

// ---------------------------------------------------------------------------
// Mono Ink (mono) — Editorial Mono: paper white / ink black + one sharp accent
// ---------------------------------------------------------------------------
private val MONO_LIGHT = ThemeSpec(
    background = 0xFFF6F6F4, surface = 0xFFFFFFFF, surfaceHigh = 0xFFEDEDEA, inset = 0xFFE6E6E2,
    ink = 0xFF111111, muted = 0xFF5B5B57, outline = 0xFFCCCCC7,
    primary = 0xFF111111, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFE2E2DE, onPrimaryContainer = 0xFF111111,
    secondary = 0xFF4A4A47, tertiary = 0xFFFF5A36,
    heroStart = 0xFF0E0E0E, heroEnd = 0xFF2C2C2C, onHero = 0xFFFAFAF8, onHeroMuted = 0xFFB4B4AE,
    auroraA = 0xFFD9D9D4, auroraB = 0xFFFFFFFF, auroraC = 0xFFBDBDB6, auroraD = 0xFFE8E8E4,
    catTrial = 0xFFB45309, catWarranty = 0xFF3F3F46, catInsurance = 0xFF71717A, catOther = 0xFF52525B,
    chart = listOf(0xFF111111, 0xFF52525B, 0xFFA1A1AA, 0xFFD4D4D8, 0xFFFF5A36),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.64f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.18f
).toTokens(false)

private val MONO_DARK = ThemeSpec(
    background = 0xFF0A0A0A, surface = 0xFF141414, surfaceHigh = 0xFF1E1E1E, inset = 0xFF101010,
    ink = 0xFFF5F5F3, muted = 0xFFA3A39D, outline = 0xFF333330,
    primary = 0xFFF5F5F3, onPrimary = 0xFF0A0A0A, primaryContainer = 0xFF2C2C2A, onPrimaryContainer = 0xFFF5F5F3,
    secondary = 0xFFB8B8B2, tertiary = 0xFFFF7A5A,
    heroStart = 0xFF0F0F0F, heroEnd = 0xFF2A2A2A, onHero = 0xFFFAFAF8, onHeroMuted = 0xFFA8A8A2,
    auroraA = 0xFF3A3A38, auroraB = 0xFF55554F, auroraC = 0xFF262624, auroraD = 0xFF6E6E66,
    catTrial = 0xFFE0A35A, catWarranty = 0xFFA0A0AA, catInsurance = 0xFFC0C0C8, catOther = 0xFF8A8A84,
    chart = listOf(0xFFF5F5F3, 0xFFB8B8B2, 0xFF7A7A74, 0xFF4A4A46, 0xFFFF7A5A),
    glassTint = 0xFF141414, glassAlpha = 0.55f, glassBorder = 0xFF8C8C85, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.22f
).toTokens(true)

// ---------------------------------------------------------------------------
// Cupertino (cupertino) — SYSTEM_GLASS: grouped iOS-style surfaces + system blue.
// Values follow Apple's published HIG reference colours (June 2025 update:
// system blue #0088FF light / #0091FF dark) and semantic grouped backgrounds.
// ---------------------------------------------------------------------------
private val CUPERTINO_LIGHT = ThemeSpec(
    background = 0xFFF2F2F7, surface = 0xFFFFFFFF, surfaceHigh = 0xFFE5E5EA, inset = 0xFFE5E5EA,
    ink = 0xFF000000, muted = 0xFF8E8E93, outline = 0xFFC6C6C8,
    primary = 0xFF0088FF, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFFD6EBFF, onPrimaryContainer = 0xFF003A66,
    secondary = 0xFF5856D6, tertiary = 0xFF34C759,
    heroStart = 0xFFFFFFFF, heroEnd = 0xFFF0F4FA, onHero = 0xFF000000, onHeroMuted = 0xFF6E6E73,
    auroraA = 0xFFAFD8FF, auroraB = 0xFFD6D4FF, auroraC = 0xFFD9F2D9, auroraD = 0xFFFFE3D1,
    catTrial = 0xFFFF9500, catWarranty = 0xFF0088FF, catInsurance = 0xFFAF52DE, catOther = 0xFF8E8E93,
    chart = listOf(0xFF0088FF, 0xFF34C759, 0xFFFF9500, 0xFFAF52DE, 0xFFFF2D55),
    glassTint = 0xFFFFFFFF, glassAlpha = 0.82f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.22f
).toTokens(false)

private val CUPERTINO_DARK = ThemeSpec(
    background = 0xFF000000, surface = 0xFF1C1C1E, surfaceHigh = 0xFF2C2C2E, inset = 0xFF1C1C1E,
    ink = 0xFFFFFFFF, muted = 0xFF98989F, outline = 0xFF38383A,
    primary = 0xFF0091FF, onPrimary = 0xFFFFFFFF, primaryContainer = 0xFF0A3A66, onPrimaryContainer = 0xFFB8DCFF,
    secondary = 0xFF5E5CE6, tertiary = 0xFF30D158,
    heroStart = 0xFF1C1C1E, heroEnd = 0xFF2C2C2E, onHero = 0xFFFFFFFF, onHeroMuted = 0xFF98989F,
    auroraA = 0xFF1C3A5E, auroraB = 0xFF2A2A4A, auroraC = 0xFF1C3A24, auroraD = 0xFF3A2A1E,
    catTrial = 0xFFFF9F0A, catWarranty = 0xFF0A84FF, catInsurance = 0xFFBF5AF2, catOther = 0xFF8E8E93,
    chart = listOf(0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFBF5AF2, 0xFFFF375F),
    glassTint = 0xFF1C1C1E, glassAlpha = 0.80f, glassBorder = 0xFFFFFFFF, glassHighlight = 0xFFFFFFFF,
    auroraIntensity = 0.18f
).toTokens(true)

// ---------------------------------------------------------------------------
// Accent Swap tones — curated per light/dark for contrast (never auto-derived)
// ---------------------------------------------------------------------------
internal fun accentTones(accent: AccentId): AccentTones? = when (accent) {
    AccentId.DEFAULT -> null
    AccentId.MINT -> AccentTones(
        light = AccentMode(0xFF0E8F6E, 0xFFFFFFFF, 0xFFC6F2E0, 0xFF03382A, 0xFF2C9C8F, 0xFF4C7AFF, 0xFF0A3D32, 0xFF0F8A6C, 0xFFF1FFFA, 0xFF5CF0C5),
        dark = AccentMode(0xFF52E5BC, 0xFF04241B, 0xFF104838, 0xFFB8F5DF, 0xFF5CD6E8, 0xFFA5B4FC, 0xFF0A2C24, 0xFF115F4D, 0xFFECFFF8, 0xFF34D399)
    )
    AccentId.CYAN -> AccentTones(
        light = AccentMode(0xFF0A7E9E, 0xFFFFFFFF, 0xFFC4ECF8, 0xFF03313F, 0xFF0E93A8, 0xFF5B6CFF, 0xFF083C4F, 0xFF0A7E9E, 0xFFF0FCFF, 0xFF22D3EE),
        dark = AccentMode(0xFF45D8F2, 0xFF032530, 0xFF0E4A5E, 0xFFB9EFFB, 0xFF5AD0E6, 0xFF9AB0FF, 0xFF082F40, 0xFF0E5A70, 0xFFEBFCFF, 0xFF06B6D4)
    )
    AccentId.COBALT -> AccentTones(
        light = AccentMode(0xFF1D4ED8, 0xFFFFFFFF, 0xFFD2E0FF, 0xFF0A1F5C, 0xFF0891B2, 0xFF7C3AED, 0xFF0A1F5C, 0xFF1D4ED8, 0xFFF5F8FF, 0xFF60A5FA),
        dark = AccentMode(0xFF6D9BFF, 0xFF04102E, 0xFF17357A, 0xFFCFE0FF, 0xFF38D3F0, 0xFFA78BFA, 0xFF0D2366, 0xFF1E52E0, 0xFFF2F6FF, 0xFF38BDF8)
    )
    AccentId.VIOLET -> AccentTones(
        light = AccentMode(0xFF6D28D9, 0xFFFFFFFF, 0xFFE3D3FF, 0xFF260A5E, 0xFFA21CAF, 0xFF2563EB, 0xFF2A0E63, 0xFF6D28D9, 0xFFF8F4FF, 0xFFA855F7),
        dark = AccentMode(0xFFB794FF, 0xFF230A55, 0xFF3E2387, 0xFFE4D4FF, 0xFFE879E8, 0xFF7EA6FF, 0xFF1F0E4F, 0xFF5B21B6, 0xFFF8F4FF, 0xFFC084FC)
    )
    AccentId.MAGENTA -> AccentTones(
        light = AccentMode(0xFFA61E78, 0xFFFFFFFF, 0xFFFBCFE9, 0xFF43072F, 0xFF7E3AA8, 0xFFD4502E, 0xFF450B31, 0xFFA61E78, 0xFFFFF3FA, 0xFFF472B6),
        dark = AccentMode(0xFFF472B6, 0xFF450B31, 0xFF5E1650, 0xFFFFD3EC, 0xFFD99BFF, 0xFFFF9A80, 0xFF3D0D2D, 0xFF861657, 0xFFFFF3FA, 0xFFEC4899)
    )
    AccentId.ROSE -> AccentTones(
        light = AccentMode(0xFFB8325F, 0xFFFFFFFF, 0xFFFAD3DF, 0xFF4C0D24, 0xFFA14C88, 0xFFC77B5C, 0xFF431427, 0xFFB8325F, 0xFFFFF5F8, 0xFFFB7185),
        dark = AccentMode(0xFFFB8FB0, 0xFF4A1028, 0xFF641F3E, 0xFFFFD6E2, 0xFFE2A4D4, 0xFFF0B598, 0xFF3A1124, 0xFF7E2547, 0xFFFFF5F8, 0xFFF472B6)
    )
    AccentId.CORAL -> AccentTones(
        light = AccentMode(0xFFC2412D, 0xFFFFFFFF, 0xFFFFD9CF, 0xFF4D0F05, 0xFFD4652F, 0xFF2F7D7A, 0xFF4A140B, 0xFFC2412D, 0xFFFFF6F2, 0xFFFF8A65),
        dark = AccentMode(0xFFFF8F73, 0xFF4A140B, 0xFF6B2214, 0xFFFFD9CF, 0xFFF2A36B, 0xFF6FC7C1, 0xFF3D110A, 0xFF8E2C1E, 0xFFFFF6F2, 0xFFFF7A59)
    )
    AccentId.AMBER -> AccentTones(
        light = AccentMode(0xFFA6690A, 0xFFFFFFFF, 0xFFFCE3AE, 0xFF3A2500, 0xFFB5851A, 0xFF3D7A5A, 0xFF3E2804, 0xFFA6690A, 0xFFFFF8E8, 0xFFFBBF24),
        dark = AccentMode(0xFFF5B942, 0xFF3A2500, 0xFF5A3B08, 0xFFFFE2A8, 0xFFE0B356, 0xFF7CC7A0, 0xFF332105, 0xFF7A5210, 0xFFFFF8E8, 0xFFF59E0B)
    )
    AccentId.LIME -> AccentTones(
        light = AccentMode(0xFF4A7C12, 0xFFFFFFFF, 0xFFDCEFB8, 0xFF1A2E03, 0xFF6E9A1E, 0xFF0E8F86, 0xFF223A06, 0xFF4A7C12, 0xFFF7FFE9, 0xFFA3E635),
        dark = AccentMode(0xFFB4E85A, 0xFF1A2E03, 0xFF34520F, 0xFFE2F7BE, 0xFF9ED05A, 0xFF4FE0D0, 0xFF1B2E08, 0xFF436F14, 0xFFF7FFE9, 0xFFA3E635)
    )
    AccentId.MONO -> AccentTones(
        light = AccentMode(0xFF1A1A1A, 0xFFFFFFFF, 0xFFE5E5E2, 0xFF111111, 0xFF4A4A46, 0xFFFF5A36, 0xFF111111, 0xFF333333, 0xFFFAFAF8, 0xFFD4D4D0),
        dark = AccentMode(0xFFF2F2EE, 0xFF111111, 0xFF30302D, 0xFFF2F2EE, 0xFFB8B8B2, 0xFFFF7A5A, 0xFF141414, 0xFF3A3A38, 0xFFFAFAF8, 0xFFA3A39D)
    )
}
