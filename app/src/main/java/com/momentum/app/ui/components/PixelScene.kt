package com.momentum.app.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.momentum.app.engine.Sky
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.util.TimeOfDay
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Colors of the landscape for one time of day. */
private class ScenePalette(
    val sky: List<Color>,
    val orb: Color,
    val orbGlow: Color,
    val cloud: Color,
    val farHill: Color,
    val nearHill: Color,
    val grass: Color,
    val tree: Color,
    val trunk: Color,
    /** How visible the stars are, 0 (day) to 1 (night). */
    val stars: Float,
)

// Pastel, but with colour in it: clear blues by day, peach at sunrise, lavender into coral at
// sunset, and indigo into plum at night rather than grey. Day and evening skies stay light
// enough for dark text over them; only the night scene is dark enough to need light text.
private fun paletteFor(time: TimeOfDay) = when (time) {
    TimeOfDay.MORNING -> ScenePalette(
        sky = listOf(Color(0xFFB5DEFF), Color(0xFFD3EAFF), Color(0xFFFFE2C6), Color(0xFFFFCFAB)),
        orb = Color(0xFFFFC466), orbGlow = Color(0xFFFFE2A6), cloud = Color(0xFFFFFFFF),
        farHill = Color(0xFFA6DDBA), nearHill = Color(0xFF7CCB9A), grass = Color(0xFF9ADC8E),
        tree = Color(0xFF4BA678), trunk = Color(0xFFA9765B), stars = 0f,
    )
    TimeOfDay.AFTERNOON -> ScenePalette(
        sky = listOf(Color(0xFF8CCFFF), Color(0xFFA6DBFF), Color(0xFFC4E8FF), Color(0xFFE0F4FF)),
        orb = Color(0xFFFFD65C), orbGlow = Color(0xFFFFEB9E), cloud = Color(0xFFFFFFFF),
        farHill = Color(0xFF9CDDB0), nearHill = Color(0xFF6CC88D), grass = Color(0xFF8DDA7E),
        tree = Color(0xFF3C9E6C), trunk = Color(0xFFA9765B), stars = 0f,
    )
    TimeOfDay.EVENING -> ScenePalette(
        sky = listOf(Color(0xFFB7A4F0), Color(0xFFEFA6CF), Color(0xFFFFB398), Color(0xFFFFCF88)),
        orb = Color(0xFFFF9A66), orbGlow = Color(0xFFFFC499), cloud = Color(0xFFFFE2EA),
        farHill = Color(0xFFB298DA), nearHill = Color(0xFF7CBF9E), grass = Color(0xFF93D09A),
        tree = Color(0xFF4B9A80), trunk = Color(0xFF93695C), stars = 0f,
    )
    TimeOfDay.NIGHT -> ScenePalette(
        sky = listOf(Color(0xFF2D2A70), Color(0xFF453A92), Color(0xFF6B50AC), Color(0xFF9B64B4)),
        orb = Color(0xFFFFF4C2), orbGlow = Color(0xFF8E7ED8), cloud = Color(0xFF7466BE),
        farHill = Color(0xFF4B4CA0), nearHill = Color(0xFF3D7BA0), grass = Color(0xFF4EA39B),
        tree = Color(0xFF2B4E7C), trunk = Color(0xFF23375C), stars = 1f,
    )
}

private fun mix(a: ScenePalette, b: ScenePalette, t: Float) = ScenePalette(
    sky = a.sky.indices.map { lerp(a.sky[it], b.sky[it], t) },
    orb = lerp(a.orb, b.orb, t), orbGlow = lerp(a.orbGlow, b.orbGlow, t), cloud = lerp(a.cloud, b.cloud, t),
    farHill = lerp(a.farHill, b.farHill, t), nearHill = lerp(a.nearHill, b.nearHill, t),
    grass = lerp(a.grass, b.grass, t), tree = lerp(a.tree, b.tree, t), trunk = lerp(a.trunk, b.trunk, t),
    stars = a.stars + (b.stars - a.stars) * t,
)

/** Hour at which each part of the day begins, in order; night runs past midnight to 29 (5am). */
private val PART_STARTS = listOf(
    TimeOfDay.MORNING to 5f, TimeOfDay.AFTERNOON to 12f, TimeOfDay.EVENING to 17f, TimeOfDay.NIGHT to 21f,
)
private const val BLEND_HOURS = 0.75f

/**
 * The colours for a moment of the day. Each part of the day has its own palette; for the
 * forty-five minutes either side of a change the two neighbours are mixed, meeting half-way
 * at the change itself, so the scene drifts from one into the next instead of switching.
 *
 * @param hour Clock time as hours, 0 to 24.
 */
private fun paletteAt(hour: Float): ScenePalette {
    val h = if (hour < 5f) hour + 24f else hour // night continues past midnight
    val index = PART_STARTS.indexOfLast { h >= it.second }
    val (part, start) = PART_STARTS[index]
    val end = if (index == PART_STARTS.lastIndex) 29f else PART_STARTS[index + 1].second
    val own = paletteFor(part)
    val sinceStart = h - start
    val untilEnd = end - h
    return when {
        sinceStart < BLEND_HOURS -> {
            val previous = paletteFor(PART_STARTS[(index + PART_STARTS.size - 1) % PART_STARTS.size].first)
            mix(previous, own, 0.5f + 0.5f * sinceStart / BLEND_HOURS)
        }
        untilEnd < BLEND_HOURS -> {
            val next = paletteFor(PART_STARTS[(index + 1) % PART_STARTS.size].first)
            mix(own, next, 0.5f * (1f - untilEnd / BLEND_HOURS))
        }
        else -> own
    }
}

/** A clock time that stands for a part of the day, used when the scene is shown out of hours. */
private fun typicalHour(time: TimeOfDay) = when (time) {
    TimeOfDay.MORNING -> 8.5f
    TimeOfDay.AFTERNOON -> 14.5f
    TimeOfDay.EVENING -> 19f
    TimeOfDay.NIGHT -> 23.5f
}

/** True when text drawn over the top of the scene should be light. */
fun TimeOfDay.sceneIsDark(): Boolean = this == TimeOfDay.NIGHT

/** A star: where it sits on the grid, and how its twinkle is timed. */
private class Star(val x: Int, val y: Int, val speed: Float, val phase: Float, val big: Boolean)

// Fixed positions, kept out of the top-left where the home header draws the date and greeting.
private val STARS = listOf(
    Star(54, 4, 1.3f, 0.0f, true), Star(59, 1, 0.9f, 1.7f, false), Star(76, 17, 1.1f, 3.1f, false),
    Star(8, 18, 0.8f, 4.2f, false), Star(21, 20, 1.5f, 2.4f, true), Star(33, 17, 1.0f, 5.3f, false),
    Star(46, 19, 0.7f, 0.9f, false), Star(51, 12, 1.2f, 3.8f, false), Star(77, 22, 1.4f, 1.2f, false),
    Star(3, 22, 0.9f, 2.9f, false), Star(41, 6, 1.1f, 4.9f, false), Star(69, 6, 0.8f, 0.4f, true),
)

private val PARTY = listOf(
    Color(0xFFE8607A), Color(0xFFF2B544), Color(0xFF8FD881), Color(0xFF7FC4F0), Color(0xFFA98BE8), Color(0xFFFFFEF8),
)
private val RAINBOW = listOf(Color(0xFFE8607A), Color(0xFFF6D860), Color(0xFF8FD881), Color(0xFF7FC4F0))
private const val CELEBRATION_SECONDS = 6f
private const val INTRO_SECONDS = 1.6f

/** What the sky does when the day's last item is cleared; it depends on the time of day. */
private enum class Celebration { RAINBOW_AND_BALLOONS, LANTERNS, FIREWORKS }

/**
 * A small, quiet pixel-art landscape that follows the clock: banded sky, sun or moon, two
 * clouds, two ridges of hills, a cottage and a few trees. It is drawn on a coarse grid so
 * every shape has visible square pixels. Purely decorative, so it carries no semantics.
 *
 * It is kept sparse on purpose: it sits behind the date and greeting, and a few things moving
 * gently read as charming where many read as noise.
 *
 * What moves:
 * - the sun crosses the sky from left to right between six and six; the moon takes over at
 *   night, showing tonight's phase lit from the side that matches the hemisphere;
 * - the colours of each part of the day blend into the next around the change;
 * - stars twinkle and now and then one falls; two clouds drift; two birds cross by day; a
 *   couple of fireflies blink after dark; the cottage window lights up and its chimney
 *   smokes; the treetops stir;
 * - when the scene appears, the sun or moon rises into place and the stars come out;
 * - when [celebrate] changes, the sky celebrates: a rainbow, a few balloons and a little
 *   confetti by day, sky lanterns at dusk, fireworks around the moon at night.
 *
 * Everything moves in whole pixels at about fifteen frames a second, each visit starts the
 * drifting things somewhere different, and nothing moves when the system's animations are off.
 *
 * @param timeOfDay The part of the day to show. When it is not the current one (a preview), a
 *   typical time for that part is used instead of the clock.
 * @param columns Grid width in pixels; fewer columns means chunkier pixels.
 * @param dimmed Lays a dusk tint over the scene so it does not glare on a dark screen.
 * @param animated False draws one still frame (previews, screenshots).
 * @param celebrate Bump this number to set off a celebration.
 * @param moonPhase 0 new, 0.5 full; defaults to tonight's.
 */
@Composable
fun PixelScene(
    timeOfDay: TimeOfDay,
    modifier: Modifier = Modifier,
    columns: Int = 80,
    dimmed: Boolean = false,
    animated: Boolean = true,
    celebrate: Int = 0,
    moonPhase: Double = remember { Sky.moonPhase(LocalDate.now()) },
) {
    val context = LocalContext.current
    val moves = animated && remember { !MomentumMotion.isReducedMotion(context) }
    val southern = remember { Sky.isSouthern() }
    // Where the drifting things start, so the scene is not identical on every visit.
    val offset = remember { Random.nextFloat() * 200f }

    // Seconds since the scene appeared, and the clock as hours. Updated about fifteen times a
    // second: pixel art does not need more, and the header is not redrawn on every frame.
    var seconds by remember { mutableFloatStateOf(0f) }
    fun clockHour(): Float =
        if (timeOfDay == TimeOfDay.current()) LocalTime.now().let { it.hour + it.minute / 60f + it.second / 3600f }
        else typicalHour(timeOfDay)
    var hour by remember(timeOfDay) { mutableFloatStateOf(clockHour()) }
    LaunchedEffect(moves, timeOfDay) {
        if (!moves) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (true) {
            withFrameMillis { seconds = (it - start) / 1000f }
            hour = clockHour()
            delay(60)
        }
    }

    // When the celebration was last set off, on the same clock as [seconds]. The first value
    // of [celebrate] is where we start from, not a reason to celebrate.
    var showStart by remember { mutableFloatStateOf(-1000f) }
    var seenCelebrate by remember { mutableIntStateOf(celebrate) }
    LaunchedEffect(celebrate) {
        if (celebrate != seenCelebrate) {
            seenCelebrate = celebrate
            if (moves) showStart = seconds
        }
    }

    val palette = paletteAt(hour)

    Canvas(modifier) {
        val t = seconds
        val life = t + offset // for things that loop, so they start somewhere new each time
        val px = size.width / columns
        val rows = ceil(size.height / px).toInt()
        // 0 to 1 over the first moments: the sun or moon rises into place, the stars come out.
        val intro = if (moves) (t / INTRO_SECONDS).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) } else 1f
        val night = palette.stars
        val day = 1f - night

        fun cell(x: Int, y: Int, color: Color, w: Int = 1, h: Int = 1) {
            if (y >= rows || x >= columns || x + w <= 0 || y + h <= 0) return
            // Slight overdraw hides hairline seams between cells.
            drawRect(color, Offset(x * px, y * px), Size(w * px + 0.6f, h * px + 0.6f))
        }

        val show = t - showStart
        val celebrating = show in 0f..CELEBRATION_SECONDS
        val celebration = when {
            night > 0.6f -> Celebration.FIREWORKS
            hour >= 17f && hour < 21f -> Celebration.LANTERNS
            else -> Celebration.RAINBOW_AND_BALLOONS
        }

        drawSky(palette, rows, px)

        // ── Stars: each fades in and out on its own rhythm; the big ones flare into a plus ──
        if (night > 0.02f) {
            val starColor = Color(0xFFFFF6C8)
            STARS.forEachIndexed { index, star ->
                // They come out one after another as the scene opens.
                val out = ((intro * 1.6f) - index / STARS.size.toFloat() * 0.6f).coerceIn(0f, 1f)
                val glow = 0.5f + 0.5f * sin(life * star.speed + star.phase)
                cell(star.x, star.y, starColor.copy(alpha = (0.35f + 0.65f * glow) * night * out))
                if (star.big && glow > 0.86f) {
                    val arm = starColor.copy(alpha = (glow - 0.86f) * 5f * night * out)
                    cell(star.x - 1, star.y, arm); cell(star.x + 1, star.y, arm)
                    cell(star.x, star.y - 1, arm); cell(star.x, star.y + 1, arm)
                }
            }
            // A shooting star every twenty seconds or so, top right to lower left.
            val cycle = life % 21f
            if (cycle < 0.9f && night > 0.9f) {
                val headX = (70 - cycle * 34f).roundToInt()
                val headY = (3 + cycle * 13f).roundToInt()
                for (k in 0..3) cell(headX + k * 2, headY - k, starColor.copy(alpha = (1f - k * 0.27f) * (1f - cycle)))
            }
        }

        // ── Rainbow (a daytime celebration): sweeps in from the left, holds, then fades ──
        if (celebrating && celebration == Celebration.RAINBOW_AND_BALLOONS) {
            val reveal = (show / 1.1f).coerceIn(0f, 1f)
            val fade = ((CELEBRATION_SECONDS - show) / 1.4f).coerceIn(0f, 1f)
            // Sized to arch over the hills on the right and stay below the date line.
            val cx = columns * 0.62f
            val cy = rows * 0.92f
            RAINBOW.forEachIndexed { band, color ->
                val radius = 24f - band
                val drawn = HashSet<Int>()
                // Step along the arc finely enough that no cell is skipped.
                var a = PI.toFloat()
                val end = PI.toFloat() * (1f + reveal)
                while (a <= end) {
                    val x = (cx + cos(a) * radius).roundToInt()
                    val y = (cy + sin(a) * radius * 0.92f).roundToInt()
                    if (drawn.add(x * 1000 + y)) cell(x, y, color.copy(alpha = 0.85f * fade))
                    a += 0.02f
                }
            }
        }

        // ── Sun and moon, each on its own arc across the sky ──
        // Both rise at the left, peak in the middle and set at the right. The arc keeps clear
        // of the greeting on the left and the settings button in the top right corner.
        val r = 5
        // A pixel disc reads as round when its edge is taken half a pixel out (r squared plus
        // r): the rows then step 5, 7, 9, 11 wide. Cut at r squared exactly it has three equal
        // rows down each side and a lone pixel at each extreme, which looks like a square.
        val disc = r * r + r
        val glowRing = (r + 1) * (r + 1) + (r + 1)
        fun arc(progress: Float): Pair<Int, Int> {
            val x = columns * (0.42f + 0.46f * progress)
            val y = rows * (0.66f - 0.40f * sin(progress * PI.toFloat())) + (1f - intro) * 6f
            return x.roundToInt() to y.roundToInt()
        }
        // The sun is up from six to six; the moon from six in the evening to six in the morning.
        val sunProgress = (hour - 6f) / 12f
        val moonProgress = ((hour + 6f) % 24f) / 12f
        var moonAt: Pair<Int, Int>? = null
        if (sunProgress in 0f..1f) {
            val (cx, cy) = arc(sunProgress)
            // A pixel disc with a one-pixel glow ring that breathes slowly.
            val glowAlpha = 0.75f + 0.25f * sin(life * 0.8f)
            for (dy in -r - 1..r + 1) for (dx in -r - 1..r + 1) {
                val d = dx * dx + dy * dy
                when {
                    d <= disc -> cell(cx + dx, cy + dy, palette.orb)
                    d <= glowRing -> cell(cx + dx, cy + dy, palette.orbGlow.copy(alpha = glowAlpha))
                }
            }
        }
        if (moonProgress in 0f..1f) {
            val (cx, cy) = arc(moonProgress)
            moonAt = cx to cy
            // The lit side: right while waxing in the northern hemisphere, mirrored in the south.
            val waxing = moonPhase < 0.5
            val edge = cos(2 * PI * moonPhase).toFloat() // 1 new, 0 quarter, -1 full
            val lit = Color(0xFFFBF3D0)
            // The unlit part shows as a faint disc against the sky, as earthshine does.
            val dark = lerp(palette.sky[1], lit, 0.16f)
            for (dy in -r..r) for (dx in -r..r) {
                if (dx * dx + dy * dy > disc) continue
                val half = sqrt((disc - dy * dy).toFloat())
                val mirrored = if (southern) -dx else dx
                val isLit = if (waxing) mirrored >= half * edge else mirrored <= -half * edge
                cell(cx + dx, cy + dy, if (isLit) lit else dark)
            }
        }

        // ── Clouds: stacked runs of pixels with a shaded underside, drifting right ──
        val cloudShade = lerp(palette.cloud, palette.sky.last(), 0.35f)
        fun cloud(startX: Int, y: Int, speed: Float, big: Boolean) {
            val span = columns + 18
            val x = floor((startX + life * speed) % span).toInt() - 15
            if (big) {
                cell(x + 4, y - 1, palette.cloud, w = 4)
                cell(x + 2, y, palette.cloud, w = 9)
                cell(x, y + 1, palette.cloud, w = 13)
                cell(x + 1, y + 2, cloudShade, w = 11)
            } else {
                cell(x + 2, y, palette.cloud, w = 4)
                cell(x, y + 1, palette.cloud, w = 8)
                cell(x + 1, y + 2, cloudShade, w = 6)
            }
        }
        // Kept below the top third, which the home header uses for the date and greeting.
        cloud(44, (rows * 0.50f).roundToInt(), speed = 0.55f, big = true)
        cloud(62, (rows * 0.42f).roundToInt(), speed = 0.35f, big = false)

        // ── Birds by day ──
        if (night < 0.5f) {
            val birdColor = lerp(palette.tree, Color(0xFF172E42), 0.45f)
            val wingsUp = (life * 4f).toInt() % 2 == 0
            fun bird(x: Int, y: Int) {
                cell(x, y, birdColor)
                // Wings up make a "v"; wings down, an arch with the body at the top.
                val wing = if (wingsUp) y - 1 else y + 1
                cell(x - 1, wing, birdColor); cell(x + 1, wing, birdColor)
            }
            // Two of them, high in the sky above the date, where there is nothing to fly through.
            val span = columns + 60f
            // They keep to the top three rows: the date begins on the fifth.
            listOf(Triple(0f, 1.4f, 0.0f), Triple(9f, 1f, 1.4f)).forEach { (lag, row, bob) ->
                bird(floor((life * 4.2f - lag) % span).toInt() - 6, (row + 0.4f * sin(life * 1.1f + bob)).roundToInt())
            }
        }

        // ── Far ridge, then the near ridge with a lighter strip of grass along its top ──
        for (x in 0 until columns) {
            val far = (rows * 0.62f + sin(x * 0.11f) * 3f + sin(x * 0.045f + 1.2f) * 4f).roundToInt()
            cell(x, far, palette.farHill, h = rows - far)
        }
        val nearTop = IntArray(columns) { x ->
            (rows * 0.78f + sin(x * 0.085f + 2.1f) * 3f + sin(x * 0.2f) * 1.4f).roundToInt()
        }
        for (x in 0 until columns) {
            cell(x, nearTop[x], palette.grass)
            cell(x, nearTop[x] + 1, palette.nearHill, h = rows - nearTop[x])
        }

        // ── A cottage: its window is lit after dark, and the chimney always smokes ──
        val houseX = columns - 21
        val houseGround = nearTop[houseX + 2] + 1
        val wall = lerp(palette.cloud, palette.trunk, 0.12f)
        val roof = lerp(Color(0xFFE2788A), palette.farHill, 0.25f + 0.35f * night)
        cell(houseX, houseGround - 3, wall, w = 5, h = 3)
        cell(houseX - 1, houseGround - 4, roof, w = 7)
        cell(houseX, houseGround - 5, roof, w = 5)
        cell(houseX + 1, houseGround - 6, roof, w = 3)
        cell(houseX + 3, houseGround - 7, palette.trunk, h = 2) // chimney
        val lamp = if (hour >= 17.5f || hour < 6f) 1f else 0f
        cell(houseX + 1, houseGround - 2, lerp(palette.trunk, Color(0xFFFFE9A6), lamp)) // window
        cell(houseX + 3, houseGround - 2, palette.trunk, h = 2) // door
        if (lamp > 0f) cell(houseX + 1, houseGround - 1, Color(0xFFFFE9A6).copy(alpha = 0.25f)) // light spilling out
        // Smoke: three puffs rising, drifting right and thinning out.
        for (k in 0 until 3) {
            val puff = ((life * 0.55f + k / 3f) % 1f)
            val sx = houseX + 3 + (puff * 3f + sin(life + k) * 0.6f).roundToInt()
            val sy = houseGround - 8 - (puff * 6f).roundToInt()
            cell(sx, sy, palette.cloud.copy(alpha = 0.55f * (1f - puff)), w = if (puff > 0.5f) 2 else 1)
        }

        // ── Trees standing on the near ridge; the tip of each stirs in the breeze ──
        fun tree(x: Int, tall: Boolean, gust: Float) {
            val ground = nearTop[x.coerceIn(0, columns - 1)]
            val trunkH = if (tall) 3 else 2
            cell(x, ground - trunkH, palette.trunk, h = trunkH)
            val top = ground - trunkH
            val lean = if (sin(life * 0.9f + gust) > 0.72f) 1 else 0
            cell(x - 2, top - 2, palette.tree, w = 5, h = 2)
            cell(x - 1 + lean, top - 4, palette.tree, w = 3, h = 2)
            if (tall) cell(x + lean, top - 5, palette.tree)
        }
        tree(8, tall = true, gust = 0f)
        tree(14, tall = false, gust = 1.1f)
        tree(columns - 6, tall = true, gust = 3.4f)

        // ── Fireflies after dark: a few warm dots blinking above the grass ──
        if (hour >= 17f || hour < 5f) {
            listOf(Triple(24, 2.1f, 0.3f), Triple(46, 1.6f, 2.2f)).forEach { (x, speed, phase) ->
                val blink = sin(life * speed + phase)
                if (blink > 0.35f) {
                    val drift = (sin(life * 0.6f + phase) * 1.5f).roundToInt()
                    val y = nearTop[x] - 3 - (blink * 1.5f).roundToInt()
                    cell(x + drift, y, Color(0xFFFFE9A6).copy(alpha = (blink - 0.35f) * 1.5f))
                }
            }
        }

        // ── Celebrations, in front of everything ──
        if (celebrating) when (celebration) {
            Celebration.RAINBOW_AND_BALLOONS -> {
                // Balloons let go from the hill, each with a highlight and a trailing string.
                listOf(44, 56, 68).forEachIndexed { index, startX ->
                    val age = show - index * 0.3f
                    if (age <= 0f) return@forEachIndexed
                    val x = startX + (sin(age * 2.2f + index) * 1.4f).roundToInt()
                    val y = (rows * 0.80f - age * 7f).roundToInt()
                    val color = PARTY[index % 5]
                    cell(x, y, color, w = 3, h = 3)
                    cell(x, y, lerp(color, Color(0xFFFFFFFF), 0.5f))
                    cell(x + 1, y + 3, color)
                    cell(x + 1 + (if ((age * 4f).toInt() % 2 == 0) 0 else 1), y + 4, palette.trunk.copy(alpha = 0.7f))
                    cell(x + 1, y + 5, palette.trunk.copy(alpha = 0.5f))
                }
                // Confetti drifting down across the right of the sky.
                for (k in 0 until 12) {
                    val age = show - (k % 7) * 0.18f
                    if (age <= 0f) continue
                    val x = 32 + (k * 37) % 46 + (sin(age * 3f + k) * 1.5f).roundToInt()
                    val y = (-2 + age * (6f + k % 4)).roundToInt()
                    val fade = ((CELEBRATION_SECONDS - show) / 1.2f).coerceIn(0f, 1f)
                    if (y < rows) cell(x, y, PARTY[k % PARTY.size].copy(alpha = fade))
                }
            }
            Celebration.LANTERNS -> {
                // Sky lanterns rise slowly from the hill, sway, and fade as they climb.
                listOf(38, 48, 57, 66, 74).forEachIndexed { index, startX ->
                    val age = show - index * 0.4f
                    if (age <= 0f) return@forEachIndexed
                    val x = startX + (sin(age * 1.3f + index * 1.7f) * 1.6f).roundToInt()
                    val y = (rows * 0.78f - age * 4.6f).roundToInt()
                    val fade = (y / (rows * 0.25f)).coerceIn(0f, 1f) * ((CELEBRATION_SECONDS - show) / 1.2f).coerceIn(0f, 1f)
                    val flicker = 0.8f + 0.2f * sin(life * 9f + index)
                    cell(x, y, Color(0xFFFFE2A0).copy(alpha = fade), w = 2)
                    cell(x, y + 1, Color(0xFFF6A541).copy(alpha = fade), w = 2)
                    cell(x, y + 2, Color(0xFFFFD27A).copy(alpha = 0.45f * fade * flicker), w = 2)
                }
            }
            Celebration.FIREWORKS -> {
                // Bursts gather around the moon: a rocket climbs, a double ring of sparks
                // spreads, sags and fades, and a few embers crackle where it was.
                val (mx, my) = moonAt ?: ((columns * 0.62f).roundToInt() to (rows * 0.3f).roundToInt())
                listOf(-13 to 2, 12 to 4, -6 to 9, 16 to -3).forEachIndexed { index, (dx, dy) ->
                    val fx = (mx + dx).coerceIn(34, columns - 5)
                    val burstY = (my + dy).coerceIn(4, (rows * 0.58f).roundToInt())
                    val color = PARTY[index % 5]
                    val age = show - index * 0.8f
                    val rise = 0.35f
                    if (age in 0f..rise) {
                        val y = (rows * 0.78f + (burstY - rows * 0.78f) * (age / rise)).roundToInt()
                        cell(fx, y, color)
                        cell(fx, y + 1, color.copy(alpha = 0.5f))
                    } else if (age > rise && age < rise + 1.7f) {
                        val p = (age - rise) / 1.7f
                        val spread = 9f * (1f - (1f - p) * (1f - p)) // fast at first, then slowing
                        for (k in 0 until 16) {
                            val angle = (2 * PI * k / 16).toFloat()
                            val radius = if (k % 2 == 0) spread else spread * 0.55f
                            val x = (fx + cos(angle) * radius).roundToInt()
                            val y = (burstY + sin(angle) * radius * 0.85f + p * p * 4f).roundToInt()
                            cell(x, y, (if (k % 3 == 0) Color(0xFFFFFEF8) else color).copy(alpha = 1f - p))
                        }
                        if (p < 0.25f) cell(fx, burstY, Color(0xFFFFFEF8).copy(alpha = 1f - p * 4f))
                        // Embers: a few sparks that blink where the burst was.
                        if (p > 0.45f) for (k in 0 until 4) {
                            if (sin(life * 22f + k * 2.3f + index) > 0.3f) {
                                cell(fx + (k * 5) % 7 - 3, burstY + (k * 3) % 5 - 1 + (p * 3f).roundToInt(), color.copy(alpha = (1f - p) * 0.9f))
                            }
                        }
                    }
                }
            }
        }

        if (dimmed) drawRect(Color(0xFF0E1B24).copy(alpha = 0.42f))
    }
}

private fun DrawScope.drawSky(palette: ScenePalette, rows: Int, px: Float) {
    val bands = palette.sky.size
    for (i in 0 until bands) {
        val top = rows * i / bands
        val bottom = rows * (i + 1) / bands
        drawRect(palette.sky[i], Offset(0f, top * px), Size(size.width, (bottom - top) * px + 0.6f))
    }
}
