package com.tokimusic.desktop.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Cover-derived colours, ported verbatim from Android ui/theme/CoverColors.kt
 * (0141 port). Every function here is the Android pure function with the same
 * constants; only the pixel source differs (Skia instead of Coil/Bitmap —
 * see CoverImageLoader in ui/components/Common.kt, which rasterises the
 * cover to 48x48 exactly like Android's extractCoverColors).
 */
data class CoverColors(val top: Color, val bottom: Color) {
    fun toBrush(): Brush = Brush.verticalGradient(listOf(top, bottom))

    fun colorAt(fraction: Float): Color = lerp(top, bottom, fraction.coerceIn(0f, 1f))

    fun isLight(): Boolean = top.relativeLuminance() > 0.35
    fun onCoverText(): Color = if (isLight()) Color(0xFF1C1C1E) else Color.White
    fun onCoverTextDim(): Color = onCoverText().copy(alpha = 0.7f)

    fun onCoverTextAt(fraction: Float): Color =
        if (colorAt(fraction).relativeLuminance() > 0.35) Color(0xFF1C1C1E) else Color.White

    fun onCoverTextDimAt(fraction: Float): Color = onCoverTextAt(fraction).copy(alpha = 0.7f)

    fun playButtonBg(): Color =
        if (isLight()) lerp(top, Color.Black, 0.65f) else lerp(top, Color.White, 0.75f)

    fun playButtonIcon(): Color = if (isLight()) Color.White else Color.Black

    fun onCoverButtonBg(): Color =
        if (isLight()) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.14f)
}

fun Color.relativeLuminance(): Double {
    fun lin(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.04045) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * lin(red) + 0.7152 * lin(green) + 0.0722 * lin(blue)
}

fun miniPlayerGlassVeil(top: Color, bottom: Color, lightMode: Boolean = false): Color {
    var l = (top.relativeLuminance() + bottom.relativeLuminance()) / 2.0
    if (lightMode) l = maxOf(l, 0.85)
    val f = ((l - 0.04) / (0.65 - 0.04)).coerceIn(0.0, 1.0).toFloat()
    val base = lerp(Color.White, Color(0xFF2C2C2E), f)
    return base.copy(alpha = 0.25f + (0.35f - 0.25f) * f)
}

fun detailGradientColorAt(top: Color, bottom: Color, gradientBottom: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return if (f <= 0.5f) {
        lerp(top, bottom, f / 0.5f)
    } else {
        lerp(bottom, gradientBottom, (f - 0.5f) / 0.5f)
    }
}

fun moreSheetGlassVeil(top: Color, bottom: Color, lightMode: Boolean): Color {
    val base = lerp(top, bottom, 0.5f)
    return if (lightMode) {
        lerp(base, Color.White, 0.62f).copy(alpha = 0.78f)
    } else {
        lerp(base, Color.Black, 0.45f).copy(alpha = 0.78f)
    }
}

fun glassFallbackColor(veil: Color, base: Color): Color {
    val a = veil.alpha
    return Color(
        red = veil.red * a + base.red * (1f - a),
        green = veil.green * a + base.green * (1f - a),
        blue = veil.blue * a + base.blue * (1f - a),
        alpha = 1f,
    )
}

fun moreSheetGlassFallback(top: Color, bottom: Color, lightMode: Boolean): Color =
    glassFallbackColor(moreSheetGlassVeil(top, bottom, lightMode), lerp(top, bottom, 0.5f))

fun coverBottomFadeColor(top: Color, bottom: Color, lightMode: Boolean): Color {
    val base = lerp(top, bottom, 0.5f)
    return if (lightMode) {
        lerp(base, Color.White, 0.35f).copy(alpha = 0.85f)
    } else {
        lerp(base, Color.Black, 0.45f).copy(alpha = 0.85f)
    }
}

fun settingsSheetGlassVeil(coverColors: CoverColors?, lightMode: Boolean): Color? {
    val c = coverColors ?: return null
    if (lightMode) return moreSheetGlassVeil(c.top, c.bottom, lightMode = true)
    val mid = lerp(c.top, c.bottom, 0.5f)
    val darkened = lerp(mid, Color.Black, 0.2f)
    return lerp(darkened, Color(0xFF2C2C2E), 0.5f).copy(alpha = TokiGlassParams.veilAlpha)
}

/** The settings overlay's solid fallback: veil composited over the mid colour
 *  (Android uses the veil over live blur; desktop has no backdrop sampling, so
 *  the settled-glass colour is this composite — same recipe as
 *  moreSheetGlassFallback). */
fun settingsSheetGlassFallback(coverColors: CoverColors?, lightMode: Boolean): Color? {
    val c = coverColors ?: return null
    val veil = settingsSheetGlassVeil(c, lightMode) ?: return null
    return glassFallbackColor(veil, lerp(c.top, c.bottom, 0.5f))
}

val CoverColorsFallback: CoverColors = CoverColors(TokiWarmTop, TokiWarmBottom)

/**
 * 详情页封面主题色板（Android CoverColors.detailCoverTheme 纯函数逐值
 * 移植）：封面种子色 -> CIELCh 色相/色度 -> 按 Material 色调体系在
 * 固定明度档（tone = L*）生成角色色，色度按角色封顶（容器克制、
 * accent 放开）。歌单/歌手/专辑详情的返回、收藏/关注、播放行、标题、
 * 列表行与 MiniPlayer 主题色玻璃共用这一板。
 */
data class DetailCoverTheme(
    val container: Color,
    val containerStrong: Color,
    val onContainer: Color,
    val title: Color,
    val titleDim: Color,
    val accent: Color,
    val accentOn: Color,
)

fun detailCoverTheme(top: Color, bottom: Color, lightMode: Boolean): DetailCoverTheme {
    val seed = lerp(top, bottom, 0.5f)
    val (hue, chroma) = seedHueChroma(seed)
    fun tone(t: Float, chromaCap: Float): Color =
        lchToColor(t, minOf(chroma, chromaCap), hue)
    // 2026-12-12 第 7 项主题色加强后的色度上限与明度档（Android 同值）。
    return if (lightMode) {
        DetailCoverTheme(
            container = tone(86f, 54f),
            containerStrong = tone(74f, 62f),
            onContainer = tone(12f, 48f),
            title = tone(94f, 44f),
            titleDim = tone(94f, 44f).copy(alpha = 0.78f),
            accent = tone(40f, 90f),
            accentOn = tone(100f, 8f),
        )
    } else {
        DetailCoverTheme(
            container = tone(34f, 54f),
            containerStrong = tone(44f, 62f),
            onContainer = tone(92f, 44f),
            title = tone(90f, 44f),
            titleDim = tone(90f, 44f).copy(alpha = 0.78f),
            accent = tone(80f, 90f),
            accentOn = tone(18f, 56f),
        )
    }
}

/** sRGB -> CIELCh 色相（度）与色度（D65）。 */
internal fun seedHueChroma(color: Color): Pair<Float, Float> {
    fun lin(v: Float): Float = if (v <= 0.04045f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val r = lin(color.red); val g = lin(color.green); val b = lin(color.blue)
    val x = (0.4124f * r + 0.3576f * g + 0.1805f * b) / 0.95047f
    val y = 0.2126f * r + 0.7152f * g + 0.0722f * b
    val z = (0.0193f * r + 0.1192f * g + 0.9505f * b) / 1.08883f
    fun f(t: Float): Float = if (t > 0.008856f) Math.cbrt(t.toDouble()).toFloat() else 7.787f * t + 16f / 116f
    val fx = f(x); val fy = f(y); val fz = f(z)
    val l = 116f * fy - 16f
    val a = 500f * (fx - fy)
    val bb = 200f * (fy - fz)
    val chroma = kotlin.math.sqrt(a * a + bb * bb)
    var hue = Math.toDegrees(kotlin.math.atan2(bb.toDouble(), a.toDouble())).toFloat()
    if (hue < 0f) hue += 360f
    return hue to if (l < 2f || l > 98f) 0f else chroma
}

/** CIELCh（tone=L*、色度、色相）-> sRGB，越界通道钳制。 */
internal fun lchToColor(tone: Float, chroma: Float, hueDeg: Float): Color {
    val hRad = Math.toRadians(hueDeg.toDouble())
    val a = (chroma * kotlin.math.cos(hRad)).toFloat()
    val b = (chroma * kotlin.math.sin(hRad)).toFloat()
    val fy = (tone + 16f) / 116f
    val fx = fy + a / 500f
    val fz = fy - b / 200f
    fun inv(f: Float): Float {
        val cube = f * f * f
        return if (cube > 0.008856f) cube else (f - 16f / 116f) / 7.787f
    }
    val x = inv(fx) * 0.95047f
    val y = if (tone > 903.3f * 0.008856f) Math.pow((tone + 16.0) / 116.0, 3.0).toFloat() else tone / 903.3f
    val z = inv(fz) * 1.08883f
    val rLin = 3.2406f * x - 1.5372f * y - 0.4986f * z
    val gLin = -0.9689f * x + 1.8758f * y + 0.0415f * z
    val bLin = 0.0557f * x - 0.2040f * y + 1.0570f * z
    fun enc(v: Float): Float {
        val c = v.coerceIn(0f, 1f)
        return if (c <= 0.0031308f) 12.92f * c else 1.055f * Math.pow(c.toDouble(), 1.0 / 2.4).toFloat() - 0.055f
    }
    return Color(enc(rLin), enc(gLin), enc(bLin))
}

/**
 * 详情页主题色（Android detailCoverThemeFor，批次 A 第 3 项）：恒有
 * 主题色，不再有「无主题色」页面。无封面 / 取色回退暖棕 / 灰度封面
 * 时按同一份 coverColors 生成色板（与页面渐变同源）；明度档严格按
 * 模式分系（浅色淡系 / 深色暗系），不按封面亮度串档。
 */
fun detailCoverThemeFor(coverColors: CoverColors, lightMode: Boolean): DetailCoverTheme =
    detailCoverTheme(coverColors.top, coverColors.bottom, lightMode)

internal data class PadDetailPalette(val background: Color, val controls: DetailCoverTheme)

internal fun padDetailPalette(coverColors: CoverColors, lightMode: Boolean): PadDetailPalette {
    val (hue, chroma) = seedHueChroma(lerp(coverColors.top, coverColors.bottom, 0.5f))
    val background = lchToColor(if (lightMode) 94f else 17f, minOf(chroma, 28f), hue)
    val controls = detailCoverThemeFor(coverColors, lightMode)
    return PadDetailPalette(background, controls.copy(
        title = controls.onContainer,
        titleDim = controls.onContainer.copy(alpha = 0.78f),
    ))
}

/**
 * 两档面板按钮主题（Android sheetButtonTheme，批次 B 第 7/8 项）：
 * 面板恒黑底，按钮恒取封面色深色系，与应用深浅模式无关；无封面
 * 语境（「我的」无当前歌曲）给全局中性深色，不硬套无关色相。
 */
fun sheetButtonTheme(coverColors: CoverColors?): DetailCoverTheme =
    if (coverColors != null) {
        detailCoverTheme(coverColors.top, coverColors.bottom, lightMode = false)
    } else {
        DetailCoverTheme(
            container = Color(0xFF2C2C2E),
            containerStrong = Color(0xFF3D3D4E),
            onContainer = Color.White,
            title = Color.White,
            titleDim = Color.White.copy(alpha = 0.78f),
            accent = TokiPlayKey,
            accentOn = TokiPlayKeyIcon,
        )
    }

fun coverGradientFromPixels(pixels: IntArray): Pair<Int, Int> {
    if (pixels.isEmpty()) return fallbackPair()
    var rSum = 0L; var gSum = 0L; var bSum = 0L; var n = 0L
    for (p in pixels) {
        if ((p ushr 24) < 0x10) continue
        rSum += (p shr 16) and 0xFF; gSum += (p shr 8) and 0xFF; bSum += p and 0xFF; n++
    }
    if (n == 0L) return fallbackPair()
    val r = rSum.toDouble() / n / 255.0
    val g = gSum.toDouble() / n / 255.0
    val b = bSum.toDouble() / n / 255.0
    val max = maxOf(r, g, b); val min = minOf(r, g, b)
    if (max - min < 0.05 || max < 0.03) return fallbackPair()
    // 2026-12-12 第 7 项主题色加强：饱和外推 1.35、最亮通道目标
    // 0.58、下端压暗 0.52（与 Android coverGradientFromPixels 同值）。
    val mean = (r + g + b) / 3.0
    fun sat(v: Double): Double = (mean + (v - mean) * 1.35).coerceIn(0.0, 1.0)
    val rs = sat(r); val gs = sat(g); val bs = sat(b)
    val maxS = maxOf(rs, gs, bs)
    val scale = (0.58 / maxS).coerceIn(0.5, 3.0)
    fun pack(rv: Double, gv: Double, bv: Double): Int {
        val ri = (rv * 255.0).toInt().coerceIn(0, 255)
        val gi = (gv * 255.0).toInt().coerceIn(0, 255)
        val bi = (bv * 255.0).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
    }
    val top = pack(rs * scale, gs * scale, bs * scale)
    val bottom = pack(rs * scale * 0.52, gs * scale * 0.52, bs * scale * 0.52)
    return top to bottom
}

private fun fallbackPair(): Pair<Int, Int> =
    (TokiWarmTop.toArgbInt() to TokiWarmBottom.toArgbInt())

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255f).toInt().coerceIn(0, 255)
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

fun coverColorsFromPixels(pixels: IntArray): CoverColors {
    val (top, bottom) = coverGradientFromPixels(pixels)
    return CoverColors(Color(top), Color(bottom))
}
