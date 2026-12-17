package com.pennywiseai.tracker.ui.components.mascot

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.cos
import kotlin.math.sin

/**
 * The silhouettes the mascot can take. The owl is the assistant; the others are what it
 * becomes for a moment: a coin for income, a receipt for an expense or card purchase, a
 * wallet for a transfer, a jar for an investment, a message bubble for an SMS scan. A
 * chat reply takes its topic's: a pie for categories, bars for a month comparison. An
 * empty screen takes its subject's: a jar for goals, a bell for bills and subscriptions, a
 * wallet for accounts, a gauge for budgets, a bubble for messages. A shield is a backup
 * kept safe.
 */
enum class MascotShape { Owl, Coin, Receipt, Wallet, Jar, Bubble, Pie, Bars, Bell, Gauge, Shield }

/**
 * Where a shape's pill eyes sit in the 0..100 box: the centre between them, the gap
 * between their centres, and a size factor.
 */
internal data class EyeSpec(val x: Float, val y: Float, val spacing: Float, val scale: Float)

/** The owl's line art: two eye rings that meet over the beak, in a round face, in box units. */
internal object OwlEye {
    const val LEFT_X = 36f
    const val RIGHT_X = 64f
    const val Y = 54f
    const val RING_R = 13.5f

    /** How far the face reaches past its path; the rings cut out are a touch finer, the beak finer still. */
    const val LINE = 5f
    const val RING_LINE = 4.5f
    const val BEAK_LINE = 3f
}

/** A shape's paths, built once per drawing cache. */
internal class MascotGeometry(
    val body: Path,
    /** The pill eyes of the two-tone (24/32dp) drawing. */
    val eyes: EyeSpec,
    /** The point the head tilts and hops about: where it stands. */
    val pivot: Offset,
    /** An object's markings, drawn over its body at [detailAlpha], at the detailed size only. */
    val details: Path? = null,
    val detailAlpha: Float = DETAIL_ALPHA,
    /**
     * Where a morph sees the outline from (MascotMorph.kt), when the middle of its bounds
     * won't do: a pie's falls in the gap by its pulled slice, so the pie's own centre.
     */
    val core: Offset? = null,
)

/** How faintly an object's markings sit over its body. */
private const val DETAIL_ALPHA = 0.32f

/**
 * A shape's paths; [value] is its figure where it has one, 0..1: a [MascotShape.Pie]'s
 * slice share, how full a [MascotShape.Jar] is, how much of a [MascotShape.Gauge] is used.
 */
internal fun MascotShape.geometry(value: Float = 0f): MascotGeometry = when (this) {
    MascotShape.Owl -> MascotGeometry(
        // A solid round face with soft-tipped ears. Its eye rings and diamond beak are cut
        // out of it, and so are the pill eyes inside the rings (Mascot.kt).
        // ic_notification.xml is the same drawing.
        // LosandWin: el búho es ahora el animal elegido en Ajustes (MascotPet.kt). Sin
        // anillos: solo nariz, boca y demás rasgos se recortan de la cara (owlBeak); los
        // ojos de píldora siguen igual.
        body = Path.combine(PathOperation.Difference, petFace(), owlBeak()),
        eyes = EyeSpec(x = 50f, y = OwlEye.Y, spacing = OwlEye.RIGHT_X - OwlEye.LEFT_X, scale = 1.1f),
        pivot = STANDING,
    )
    MascotShape.Coin -> MascotGeometry(
        body = Path().apply { addOval(circle(50f, 52f, 38f)) },
        eyes = EyeSpec(x = 50f, y = 48f, spacing = 20f, scale = 1f),
        pivot = STANDING,
        // The milled rim.
        details = Path().apply {
            addOval(circle(50f, 52f, 32.5f))
            addOval(circle(50f, 52f, 29.5f))
            fillType = PathFillType.EvenOdd
        },
    )
    // A till slip with a torn edge.
    MascotShape.Receipt -> MascotGeometry(
        body = svgPath(
            "M28 14 H72 Q76 14 76 18 V80 L71.7 74 L67.3 80 L63 74 L58.7 80 L54.3 74 L50 80 " +
                "L45.7 74 L41.3 80 L37 74 L32.7 80 L28.3 74 L24 80 V18 Q24 14 28 14 Z"
        ),
        eyes = EyeSpec(x = 50f, y = 36f, spacing = 16f, scale = 0.9f),
        pivot = STANDING,
        details = union(roundRect(36f, 52f, 28f, 3.5f, 2f), roundRect(36f, 60f, 18f, 3.5f, 2f)),
    )
    MascotShape.Wallet -> MascotGeometry(
        body = union(roundRect(12f, 27f, 72f, 56f, 11f), roundRect(60f, 43f, 30f, 24f, 9f)),
        eyes = EyeSpec(x = 38f, y = 54f, spacing = 16f, scale = 0.95f),
        pivot = STANDING,
        details = Path().apply { addOval(circle(75f, 55f, 4f)) },
    )
    // Lid, neck and a round-shouldered jar, filled from the bottom as far as it is full.
    MascotShape.Jar -> MascotGeometry(
        body = union(roundRect(33f, 9f, 34f, 10f, 4f), roundRect(38f, 17f, 24f, 10f, 2f), roundRect(20f, 25f, 60f, 66f, 17f)),
        eyes = EyeSpec(x = 50f, y = 50f, spacing = 18f, scale = 1f),
        pivot = STANDING,
        details = jarFillTop(value).takeIf { it < JAR_BOTTOM }?.let { top ->
            Path.combine(
                PathOperation.Intersect,
                roundRect(20f, 25f, 60f, 66f, 17f),
                Path().apply { addRect(Rect(20f, top, 80f, JAR_BOTTOM)) },
            )
        },
        detailAlpha = JAR_FILL_ALPHA,
    )
    MascotShape.Bubble -> MascotGeometry(
        body = union(roundRect(12f, 16f, 76f, 56f, 18f), svgPath("M27 68 L22 88 L45 68 Z")),
        eyes = EyeSpec(x = 50f, y = 43f, spacing = 18f, scale = 1f),
        pivot = STANDING,
    )
    MascotShape.Pie -> pie(value)
    // Three rising bars that overlap into one stepped outline; the eyes sit on the middle one.
    MascotShape.Bars -> MascotGeometry(
        body = union(roundRect(14f, 52f, 25f, 38f, 7f), roundRect(37.5f, 32f, 25f, 58f, 7f), roundRect(61f, 16f, 25f, 74f, 7f)),
        eyes = EyeSpec(x = 50f, y = 50f, spacing = 12f, scale = 0.75f),
        pivot = STANDING,
    )
    // A handbell with its clapper below; it swings from the handle.
    MascotShape.Bell -> MascotGeometry(
        body = union(
            svgPath("M50 15 C33 15 26 30 26 46 V65 L16 77 Q15 80 19 80 H81 Q85 80 84 77 L74 65 V46 C74 30 67 15 50 15 Z"),
            Path().apply { addOval(circle(50f, 12f, 5f)) },
            Path().apply { addOval(circle(50f, 85f, 7f)) },
        ),
        eyes = EyeSpec(x = 50f, y = 50f, spacing = 16f, scale = 0.95f),
        pivot = Offset(50f, 8f),
    )
    // A half-dial on a base; the needle sweeps from left (nothing used) to right (all of it).
    MascotShape.Gauge -> MascotGeometry(
        body = svgPath("M12 76 A38 38 0 0 1 88 76 V82 Q88 88 82 88 H18 Q12 88 12 82 Z"),
        eyes = EyeSpec(x = 50f, y = 52f, spacing = 20f, scale = 0.95f),
        pivot = STANDING,
        details = needle(gaugeNeedleTip(value)),
        detailAlpha = NEEDLE_ALPHA,
    )
    // A heater shield: a gently peaked top, straight shoulders, curving to a rounded point.
    MascotShape.Shield -> MascotGeometry(
        body = svgPath(
            "M50 9 C59 15 70 18 81 18 Q85 18 85 22 V44 C85 66 70 82 52 91 Q50 92 48 91 " +
                "C30 82 15 66 15 44 V22 Q15 18 19 18 C30 18 41 15 50 9 Z"
        ),
        eyes = EyeSpec(x = 50f, y = 42f, spacing = 18f, scale = 1f),
        pivot = STANDING,
        // An inner rim, one band in from the edge.
        details = Path.combine(
            PathOperation.Difference,
            svgPath(
                "M50 16 C58 21 68 24 78 24 V44 C78 62 66 76 50 84 C34 76 22 62 22 44 V24 C32 24 42 21 50 16 Z"
            ),
            svgPath(
                "M50 20 C57 24 66 27 74 27 V44 C74 60 64 72 50 79 C36 72 26 60 26 44 V27 C34 27 43 24 50 20 Z"
            ),
        ),
    )
}

/** Where a [MascotShape.Jar]'s contents reach for a fill of 0..1: the jar's bottom when empty. */
internal fun jarFillTop(fill: Float): Float = JAR_BOTTOM - JAR_DEPTH * fill.coerceIn(0f, 1f)

private const val JAR_BOTTOM = 91f
private const val JAR_DEPTH = 66f
private const val JAR_FILL_ALPHA = 0.22f

/** The tip of a [MascotShape.Gauge]'s needle for a share used of 0..1: left at none, up at half, right at all. */
internal fun gaugeNeedleTip(used: Float): Offset {
    val tip = polar(180f + 180f * used.coerceIn(0f, 1f), NEEDLE_LENGTH)
    return GAUGE_HUB + tip
}

/** A round-ended needle from the hub to [tip], with the hub's cap. */
private fun needle(tip: Offset): Path {
    val along = tip - GAUGE_HUB
    val side = Offset(-along.y, along.x) * (NEEDLE_WIDTH / 2 / along.getDistance())
    return union(
        Path().apply {
            moveTo(GAUGE_HUB.x + side.x, GAUGE_HUB.y + side.y)
            lineTo(tip.x + side.x, tip.y + side.y)
            lineTo(tip.x - side.x, tip.y - side.y)
            lineTo(GAUGE_HUB.x - side.x, GAUGE_HUB.y - side.y)
            close()
        },
        Path().apply { addOval(circle(tip.x, tip.y, NEEDLE_WIDTH / 2)) },
        Path().apply { addOval(circle(GAUGE_HUB.x, GAUGE_HUB.y, GAUGE_HUB_R)) },
    )
}

private val GAUGE_HUB = Offset(50f, 78f)
private const val GAUGE_HUB_R = 3.4f
private const val NEEDLE_LENGTH = 15f
private const val NEEDLE_WIDTH = 3.2f
private const val NEEDLE_ALPHA = 0.55f

/**
 * A pie with its first slice, [share] of it from twelve o'clock clockwise, pulled out
 * along its middle. The eyes sit on the rest, toward its middle, so however big the
 * slice it never takes an eye.
 */
private fun pie(share: Float): MascotGeometry {
    val sweep = 360f * share.coerceIn(PIE_MIN_SHARE, PIE_MAX_SHARE)
    val start = -90f
    val pull = polar(start + sweep / 2, PIE_PULL)
    val eyes = polar(start + sweep + (360f - sweep) / 2, PIE_EYES_OUT)
    val c = Offset(50f, 54f)
    return MascotGeometry(
        body = Path().apply {
            moveTo(c.x, c.y)
            arcTo(circle(c.x, c.y, PIE_R), start + sweep, 360f - sweep, forceMoveTo = false)
            close()
            moveTo(c.x + pull.x, c.y + pull.y)
            arcTo(circle(c.x + pull.x, c.y + pull.y, PIE_R), start, sweep, forceMoveTo = false)
            close()
        },
        eyes = EyeSpec(x = c.x + eyes.x, y = c.y + eyes.y, spacing = 16f, scale = 0.9f),
        pivot = STANDING,
        core = c,
    )
}

/** The slice is drawn at least this big, to read as a slice, and at most half the pie. */
private const val PIE_MIN_SHARE = 0.05f
private const val PIE_MAX_SHARE = 0.5f
private const val PIE_R = 36f
private const val PIE_PULL = 6f

/** How far from the pie's centre the eyes sit, along the middle of the rest of it. */
private const val PIE_EYES_OUT = 14f

/** A point [r] from the origin at [degrees], clockwise from three o'clock (y down). */
private fun polar(degrees: Float, r: Float): Offset {
    val a = Math.toRadians(degrees.toDouble())
    return Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
}

/** Where every shape stands, so they all tilt and hop about the same point. */
private val STANDING = Offset(50f, 88f)

internal fun circle(x: Float, y: Float, r: Float) = Rect(Offset(x, y), r)

private fun roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) =
    Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(r))) }

/** One outline for overlapping parts, whatever way each one winds. */
private fun union(vararg parts: Path): Path = parts.reduce { a, b -> Path.combine(PathOperation.Union, a, b) }

private fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()

// LosandWin: las caras de cada animal (caja 0..100, de pie en y=88, ojos en y=54).
private const val OWL_FACE =
    "M50 30 C58 30 64 31 69 33 L80 13 Q83 9 84 15 L86 38 C88 43 89 48 89 55 C89 75 72 89 50 89 " +
        "C28 89 11 75 11 55 C11 48 12 43 14 38 L16 15 Q17 9 20 13 L31 33 C36 31 42 30 50 30 Z"
private const val OWL_BEAK = "M46 64 L54 64 L50 69 Z"
private const val CAT_MOUTH = "M50 69 Q47 74 43 71 M50 69 Q53 74 57 71"
private const val CAT_WHISKERS =
    "M19 63 L35 66 M18 70 L35 70 M20 77 L35 74 M81 63 L65 66 M82 70 L65 70 M80 77 L65 74"

// Lobo: orejas en punta, mechones de pelo en las mejillas y barbilla redondeada.
private const val WOLF_FACE =
    "M50 30 C56 30 61 31 65 32 L74 12 Q77 7 80 12 L84 36 C88 42 90 48 90 54 L95 60 L88 62 L92 68 " +
        "L84 69 C80 78 68 86 56 90 Q50 92 44 90 C32 86 20 78 16 69 L8 68 L12 62 L5 60 L10 54 " +
        "C10 48 12 42 16 36 L20 12 Q23 7 26 12 L35 32 C39 31 44 30 50 30 Z"
private const val WOLF_NOSE = "M44 70 Q50 67 56 70 L50 76 Z"
// Boca, interior de las orejas y la "V" de la frente.
private const val WOLF_LINES =
    "M50 76 L50 79 M50 79 Q46 83 42 80 M50 79 Q54 83 58 80 M24 17 L30 31 M76 17 L70 31 M44 42 L50 47 L56 42"

// Hámster: cara ancha y redonda con orejitas redondas y cachetes.
private const val HAMSTER_FACE =
    "M50 26 C71 26 91 39 91 59 C91 77 73 89 50 89 C27 89 9 77 9 59 C9 39 29 26 50 26 Z"
private const val HAMSTER_NOSE = "M47 66 L53 66 L50 69 Z"
private const val HAMSTER_LINES = "M50 69 L50 72 M50 72 Q47 75 45 73 M50 72 Q53 75 55 73"

// Perro salchicha: cabeza alargada con hocico y orejas largas caídas a los lados.
private const val DACHS_HEAD =
    "M50 22 C66 22 76 32 77 48 C78 60 72 70 64 76 L60 86 Q50 92 40 86 L36 76 C28 70 22 60 23 48 " +
        "C24 32 34 22 50 22 Z"
private const val DACHS_EARS =
    "M27 30 C15 32 7 50 9 68 C10 77 18 79 22 72 C26 61 29 46 30 34 Z " +
        "M73 30 C85 32 93 50 91 68 C90 77 82 79 78 72 C74 61 71 46 70 34 Z"
private const val DACHS_NOSE = "M44 75 Q50 70 56 75 Q50 81 44 75 Z"
private const val DACHS_LINES = "M50 80 L50 84 M29 34 C28 47 26 61 22 72 M71 34 C72 47 74 61 78 72"

// Caballero (mascota por defecto): yelmo con visera en "V", nervio central y respiraderos.
private const val KNIGHT_HELM =
    "M50 23 C66 23 76 34 77 49 L76 68 Q74 76 66 81 L50 92 L34 81 Q26 76 24 68 L23 49 C24 34 34 23 50 23 Z"
private const val KNIGHT_LINES =
    "M28 41 L50 47 L72 41 M50 25 L50 40 M50 63 L50 84 M39 70 L39 76 M44 72 L44 79 M61 70 L61 76 " +
        "M56 72 L56 79 M25 48 L25 66 M75 48 L75 66"

// Ángel: carita de pelo largo con las puntas redondeadas, diadema con joya, alitas y aureola.
private const val ANGEL_HEAD =
    "M50 22 C72 22 83 36 83 56 C83 70 85 79 82 86 C78 92 71 89 67 83 Q60 91 50 93 Q40 91 33 83 " +
        "C29 89 22 92 18 86 C15 79 17 70 17 56 C17 36 28 22 50 22 Z"
private const val ANGEL_HORNS =
    "M33 33 C25 29 22 23 23 14 C28 22 34 25 43 27 Z M67 33 C75 29 78 23 77 14 C72 22 66 25 57 27 Z"
private const val ANGEL_HALO = "M29 9 C29 1 71 1 71 9 C71 17 29 17 29 9 Z"
private const val ANGEL_LINES =
    "M27 45 C26 64 34 77 50 86 C66 77 74 64 73 45 M27 45 Q40 43 50 33 Q60 43 73 45 M21 65 Q22 76 22 83 " +
        "M79 65 Q78 76 78 83 M30 48 Q36 44.5 43 47.5 M70 48 Q64 44.5 57 47.5 M50 63 L48.5 68 L51 68"
private const val ANGEL_FILLS = "M44 76 Q47 73 50 74.8 Q53 73 56 76 Q50 81 44 76 Z M50 25 L54 31 L50 37 L46 31 Z"

/** La cara del animal elegido, con el borde redondeado. */
internal fun petFace(): Path {
    val face = when (MascotSkin.pet) {
        MascotPet.Knight -> svgPath(KNIGHT_HELM)
        MascotPet.Angel -> union(
            svgPath(ANGEL_HEAD),
            svgPath(ANGEL_HORNS),
            stroked(svgPath(ANGEL_HALO), 4f),
        )
        MascotPet.Cat -> svgPath(OWL_FACE)
        MascotPet.Wolf -> svgPath(WOLF_FACE)
        MascotPet.Hamster -> union(
            svgPath(HAMSTER_FACE),
            Path().apply { addOval(circle(27f, 30f, 10f)) },
            Path().apply { addOval(circle(73f, 30f, 10f)) },
        )
        MascotPet.Dachshund -> union(svgPath(DACHS_HEAD), svgPath(DACHS_EARS))
    }
    return union(face, stroked(face, OwlEye.LINE))
}

/** Lo que se recorta de la cara del animal elegido: nariz y líneas (boca, bigotes, orejas). */
internal fun owlBeak(): Path = when (MascotSkin.pet) {
    MascotPet.Knight -> stroked(svgPath(KNIGHT_LINES), 2.5f)
    MascotPet.Angel -> union(stroked(svgPath(ANGEL_LINES), 2.3f), svgPath(ANGEL_FILLS))
    MascotPet.Cat -> union(
        svgPath(OWL_BEAK),
        stroked(svgPath(OWL_BEAK), OwlEye.BEAK_LINE),
        stroked(svgPath(CAT_MOUTH), 2.5f),
        stroked(svgPath(CAT_WHISKERS), 2.5f),
    )
    MascotPet.Wolf -> union(
        svgPath(WOLF_NOSE),
        stroked(svgPath(WOLF_NOSE), OwlEye.BEAK_LINE),
        stroked(svgPath(WOLF_LINES), 2.5f),
    )
    MascotPet.Hamster -> union(
        svgPath(HAMSTER_NOSE),
        stroked(svgPath(HAMSTER_NOSE), OwlEye.BEAK_LINE),
        stroked(svgPath(HAMSTER_LINES), 2.5f),
        // Los cachetes.
        stroked(Path().apply { addOval(circle(23f, 69f, 6f)) }, 2f),
        stroked(Path().apply { addOval(circle(77f, 69f, 6f)) }, 2f),
    )
    MascotPet.Dachshund -> union(
        svgPath(DACHS_NOSE),
        stroked(svgPath(DACHS_NOSE), OwlEye.BEAK_LINE),
        stroked(svgPath(DACHS_LINES), 2.5f),
    )
}

/** The middle of [owlBeak]: it grows from here as a morph becomes the owl. */
internal val OWL_BEAK_CENTER = Offset(50f, 68f)

/** [line] stroked [width] wide with round ends and joins, as a filled outline. */
private fun stroked(line: Path, width: Float): Path {
    val out = android.graphics.Path()
    android.graphics.Paint().apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = width
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }.getFillPath(line.asAndroidPath(), out)
    return out.asComposePath()
}
