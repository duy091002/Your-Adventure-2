package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.example.data.ElementType
import com.example.engine.ElementBurstKind
import com.example.engine.ElementSpellBurst
import com.example.engine.ElementZone
import com.example.engine.EnemyEntity
import com.example.engine.MeteorSnapshot
import com.example.engine.MocGreatTreeEntity
import com.example.engine.MocSummonSnapshot
import com.example.engine.PlayerState
import com.example.engine.ProjectileEntity
import com.example.engine.RainZoneEntity
import com.example.engine.TornadoEntity
import com.example.engine.TsunamiWaveEntity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Bộ vẽ hoạt họa 2D Ngũ Hành thủ công (60 FPS, thuần Compose Canvas):
 * Học và tái tạo trực tiếp từ 5 phong cách mỹ thuật người dùng gửi:
 * - HỎA: Quả cầu lửa cel-shaded nhiều lớp (đuôi lửa cam uốn lượn, lõi vàng, đốm sáng trắng nhấp nháy).
 * - THỦY: Sóng thần pixel viền xanh đen đậm, dải ngọc lam-lam đậm-trắng bọt sóng, giọt nước & cá nhỏ.
 * - KIM (Gió/Khí): Dải lụa gió xoáy kép mềm mại, khói mảnh uốn lượn, vòng lốc đồng tâm phát sáng.
 * - MỘC: Dây leo đậu thần bện nhiều sợi viền xanh đậm, lá tim có gân, tua xoắn ốc trói mục tiêu.
 * - THỔ: Gai đá nhọn 4 tông nâu vút lên từ đất nứt, cột nham thạch / cột đá tia trắng, cầu đá bọc vòng sét xanh.
 * Hỗ trợ ghép lớp tự động cho TOÀN BỘ 10 phản ứng 2 hệ và 10 phản ứng 3 hệ!
 */

// ── Color Palettes derived directly from the 5 reference artworks ─────────────
private val FireOuter = Color(0xFFFF4D00)
private val FireMid = Color(0xFFFF8C00)
private val FireGold = Color(0xFFFFD426)
private val FireCore = Color(0xFFFFFBE6)
private val FireDark = Color(0xFF7A1208)

private val WaterOutline = Color(0xFF071A4A)
private val WaterDeep = Color(0xFF0E49B5)
private val WaterMid = Color(0xFF0A84C6)
private val WaterTeal = Color(0xFF2CC5C9)
private val WaterFoam = Color(0xFFC9F6FF)

private val WindWisp = Color(0xFFD6F7FF)
private val WindMid = Color(0xFF8BE9FD)
private val WindMist = Color(0xFF42A5B5)

private val VineOutline = Color(0xFF172A0B)
private val VineShadow = Color(0xFF3E6B1A)
private val VineMid = Color(0xFF6DA528)
private val VineLight = Color(0xFFA9DC45)
private val LeafDark = Color(0xFF2E5914)
private val LeafMid = Color(0xFF568B22)

// ── Mokuton (Mộc Độn) Palette from user reference artworks ────────────────────
private val BarkInk = Color(0xFF1A0E08)
private val BarkShadow = Color(0xFF3E2213)
private val BarkMid = Color(0xFF6B3F22)
private val BarkWarm = Color(0xFF9E6636)
private val BarkHighlight = Color(0xFFDAA962)

private val RootInk = Color(0xFF161C16)
private val RootShadow = Color(0xFF354036)
private val RootMid = Color(0xFF526153)
private val RootHighlight = Color(0xFF7D8E7A)

private val LotusOuter = Color(0xFFB56450)
private val LotusMid = Color(0xFFE0926B)
private val LotusTip = Color(0xFFF6C69C)
private val LotusCore = Color(0xFFFFE77D)
private val PollenMist = Color(0xFFD1CA58)
private val PollenGlow = Color(0xFF969F34)

private val FoliageDark = Color(0xFF264E12)
private val FoliageMid = Color(0xFF59A022)
private val FoliageBright = Color(0xFF9CE33A)
private val FoliageSpec = Color(0xFFDCFF82)
private val MokutonAura = Color(0xFFD2F5DC)

private val RockOutline = Color(0xFF241512)
private val RockDark = Color(0xFF4A2E26)
private val RockMid = Color(0xFF7D5441)
private val RockLight = Color(0xFFB88768)
private val RockRim = Color(0xFFE0B490)
private val LavaRed = Color(0xFFC62417)
private val LavaOrange = Color(0xFFFF7A14)
private val LavaYellow = Color(0xFFFFEC5C)
private val EarthArcCyan = Color(0xFF2EF2FF)

// ── Shinsu Senju & Chibaku Tensei (Hệ Thổ) Palette from user references ─────
private val SenjuInk = Color(0xFF23130A)
private val SenjuBackdrop = Color(0xFF0C1A24)
private val SenjuShadow = Color(0xFFB56E2C)
private val SenjuOchre = Color(0xFFE09747)
private val SenjuGold = Color(0xFFF3B86A)
private val SenjuRim = Color(0xFFFFD89B)

private val PlanetInk = Color(0xFF251A22)
private val PlanetDark = Color(0xFF473742)
private val PlanetMid = Color(0xFF7D6257)
private val PlanetOchre = Color(0xFFB9956A)
private val PlanetCream = Color(0xFFEAD4A8)
private val DustCream = Color(0xFFF5E6C2)
private val DustWarm = Color(0xFFD6BE8F)

// ── 1. Projectiles: Hand-crafted 2D Animated Elemental Projectiles ────────────

internal fun DrawScope.drawElementProjectile2D(p: ProjectileEntity, time: Float): Boolean {
    val elem = p.element ?: return false
    val angleDeg = Math.toDegrees(atan2(p.vy.toDouble(), p.vx.toDouble())).toFloat()
    val r = p.radius
    when (elem) {
        ElementType.HOA -> drawCelShadedFireball(p.x, p.y, angleDeg, r * 1.45f, time + p.x * 0.01f)
        ElementType.THUY -> drawStylizedWaveProjectile(p.x, p.y, angleDeg, r * 1.65f, time + p.y * 0.01f)
        ElementType.KIM -> drawWindSwirlCrescent(p.x, p.y, angleDeg, r * 1.85f, time + p.x * 0.015f)
        ElementType.MOC -> drawBraidedVineLance(p.x, p.y, angleDeg, r * 1.75f, time + p.x * 0.02f)
        ElementType.THO -> drawFacetedBoulder(p.x, p.y, r * 1.35f, time * 7f + p.x * 0.05f, magma = false)
        ElementType.LOI -> drawLightningProjectile2D(p.x, p.y, angleDeg, r * 1.7f, time + p.x * 0.02f)
    }
    return true
}

private fun DrawScope.drawLightningProjectile2D(cx: Float, cy: Float, angleDeg: Float, r: Float, time: Float) {
    val jitter = sin(time * 38f) * r * 0.25f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFE9D5FF).copy(alpha = 0.65f), Color(0xFFA855F7).copy(alpha = 0.35f), Color.Transparent),
            center = Offset(cx, cy), radius = r * 1.8f
        ),
        radius = r * 1.8f, center = Offset(cx, cy)
    )
    rotate(angleDeg, pivot = Offset(cx, cy)) {
        val bolt = Path().apply {
            moveTo(cx + r * 1.1f, cy)
            lineTo(cx + r * 0.25f, cy - r * 0.36f + jitter)
            lineTo(cx + r * 0.05f, cy + r * 0.22f - jitter * 0.6f)
            lineTo(cx - r * 1.25f, cy + jitter * 0.4f)
        }
        drawPath(bolt, color = Color(0xFFA855F7), style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(bolt, color = Color.White, style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawCelShadedFireball(cx: Float, cy: Float, angleDeg: Float, r: Float, time: Float) {
    val flicker = sin(time * 28f)
    val flicker2 = cos(time * 22f + 1.3f)

    // Subtle warm outer glow so cel-shaded flame pops against dark map
    drawCircle(
        brush = Brush.radialGradient(
            listOf(FireGold.copy(alpha = 0.42f), FireOuter.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.85f
        ),
        radius = r * 1.85f,
        center = Offset(cx, cy)
    )

    rotate(angleDeg, pivot = Offset(cx, cy)) {
        // Outer dynamic teardrop flame body with jagged licking tail tongues (Fireball ref)
        val tailLen = r * (2.6f + 0.45f * flicker)
        val outerPath = Path().apply {
            moveTo(cx + r * 1.05f, cy)
            cubicTo(cx + r * 1.05f, cy - r * 0.96f, cx + r * 0.05f, cy - r * 1.12f, cx - r * 0.55f, cy - r * 0.85f)
            // Upper curling flame crest
            lineTo(cx - r * 0.95f, cy - r * (1.18f + 0.16f * flicker2))
            lineTo(cx - r * 0.82f, cy - r * 0.56f)
            lineTo(cx - r * (1.58f + 0.22f * flicker), cy - r * 0.72f)
            lineTo(cx - r * 1.25f, cy - r * 0.26f)
            // Main sweeping flame tail tip
            lineTo(cx - tailLen, cy + r * 0.14f * flicker2)
            lineTo(cx - r * 1.55f, cy + r * 0.40f)
            lineTo(cx - r * (1.95f + 0.25f * flicker2), cy + r * 0.68f)
            lineTo(cx - r * 1.0f, cy + r * 0.58f)
            lineTo(cx - r * 0.95f, cy + r * 0.92f)
            cubicTo(cx - r * 0.25f, cy + r * 1.08f, cx + r * 1.05f, cy + r * 0.96f, cx + r * 1.05f, cy)
            close()
        }
        drawPath(outerPath, color = FireDark, style = Stroke(width = 4.2f, join = StrokeJoin.Round))
        drawPath(outerPath, color = FireOuter)

        // Detached floating flame wisp behind upper ridge
        val wispX = cx - r * (1.18f + 0.18f * abs(flicker2))
        val wispY = cy - r * 0.92f
        drawPath(
            Path().apply {
                moveTo(wispX + r * 0.3f, wispY + r * 0.12f)
                quadraticTo(wispX - r * 0.1f, wispY - r * 0.28f, wispX - r * 0.42f, wispY - r * 0.05f)
                quadraticTo(wispX - r * 0.05f, wispY + r * 0.05f, wispX + r * 0.3f, wispY + r * 0.12f)
                close()
            },
            color = FireMid
        )

        // Mid cel-shaded golden swirl tongue
        val midPath = Path().apply {
            moveTo(cx + r * 0.82f, cy)
            cubicTo(cx + r * 0.80f, cy - r * 0.68f, cx - r * 0.05f, cy - r * 0.72f, cx - r * 0.42f, cy - r * 0.38f)
            lineTo(cx - r * (1.35f + 0.24f * flicker2), cy - r * 0.06f)
            lineTo(cx - r * 0.76f, cy + r * 0.22f)
            lineTo(cx - r * 1.05f, cy + r * 0.42f)
            cubicTo(cx - r * 0.20f, cy + r * 0.78f, cx + r * 0.82f, cy + r * 0.68f, cx + r * 0.82f, cy)
            close()
        }
        drawPath(midPath, color = FireGold)

        // Stepped bright pixel-block white-hot core (signature motif from the GIF ref!)
        val step = (r * 0.28f).coerceAtLeast(3.5f)
        val bx = cx + r * 0.18f
        val by = cy - r * 0.06f + flicker * 1.8f
        drawRect(color = FireGold, topLeft = Offset(bx - step * 1.6f, by - step * 1.2f), size = Size(step * 1.4f, step * 1.4f))
        drawRect(color = FireCore, topLeft = Offset(bx - step * 0.4f, by - step * 0.9f), size = Size(step * 1.6f, step * 1.4f))
        drawRect(color = Color.White, topLeft = Offset(bx + step * 0.2f, by + step * 0.1f), size = Size(step * 1.15f, step * 1.15f))
        drawRect(color = FireCore.copy(alpha = 0.85f), topLeft = Offset(bx - step * 1.2f, by + step * 0.3f), size = Size(step * 0.95f, step * 0.95f))
        // Flickering hot ember pixel behind core
        drawRect(
            color = FireGold,
            topLeft = Offset(cx - r * (0.95f + 0.15f * abs(flicker)), cy - step * 0.4f + flicker2 * 4f),
            size = Size(step * 0.85f, step * 0.85f)
        )
    }
}

private fun DrawScope.drawStylizedWaveProjectile(cx: Float, cy: Float, angleDeg: Float, r: Float, time: Float) {
    val bob = sin(time * 16f) * 2.5f
    rotate(angleDeg, pivot = Offset(cx, cy)) {
        // Dark-outlined curling wave crest (vibrant-pixelated-graphic ref!)
        val waveBody = Path().apply {
            moveTo(cx - r * 1.35f, cy + r * 0.55f)
            quadraticTo(cx - r * 0.35f, cy + r * 0.25f, cx + r * 0.05f, cy - r * 0.35f)
            cubicTo(cx + r * 0.35f, cy - r * 0.95f, cx + r * 1.05f, cy - r * 0.82f, cx + r * 0.92f, cy - r * 0.18f)
            cubicTo(cx + r * 0.82f, cy + r * 0.25f, cx + r * 0.45f, cy - r * 0.05f, cx + r * 0.42f, cy + r * 0.20f)
            cubicTo(cx + r * 0.38f, cy + r * 0.58f, cx - r * 0.15f, cy + r * 0.72f, cx - r * 1.35f, cy + r * 0.55f)
            close()
        }
        drawPath(waveBody, color = WaterDeep)
        drawPath(waveBody, color = WaterOutline, style = Stroke(width = 4.5f, join = StrokeJoin.Round))

        // Mid teal ribbon band
        val tealBand = Path().apply {
            moveTo(cx - r * 1.05f, cy + r * 0.48f)
            quadraticTo(cx - r * 0.20f, cy + r * 0.12f, cx + r * 0.18f, cy - r * 0.42f)
            cubicTo(cx + r * 0.42f, cy - r * 0.75f, cx + r * 0.82f, cy - r * 0.65f, cx + r * 0.70f, cy - r * 0.24f)
            quadraticTo(cx + r * 0.20f, cy + r * 0.02f, cx - r * 1.05f, cy + r * 0.48f)
            close()
        }
        drawPath(tealBand, color = WaterTeal)

        // Bright foamy curling crest cap
        val foam = Path().apply {
            moveTo(cx + r * 0.08f, cy - r * 0.42f)
            cubicTo(cx + r * 0.35f, cy - r * 0.98f, cx + r * 1.05f, cy - r * 0.86f, cx + r * 0.98f, cy - r * 0.20f)
            quadraticTo(cx + r * 0.82f, cy + r * 0.02f, cx + r * 0.62f, cy - r * 0.26f)
            quadraticTo(cx + r * 0.42f, cy - r * 0.58f, cx + r * 0.08f, cy - r * 0.42f)
            close()
        }
        drawPath(foam, color = WaterFoam)
        drawPath(foam, color = WaterOutline, style = Stroke(width = 2.6f, join = StrokeJoin.Round))

        // Outlined splash droplets popping off crest
        val drops = listOf(
            Offset(cx + r * 1.18f, cy - r * 0.48f + bob) to r * 0.16f,
            Offset(cx + r * 1.08f, cy + r * 0.10f - bob) to r * 0.13f,
            Offset(cx + r * 0.65f, cy - r * 0.98f + bob * 0.6f) to r * 0.12f,
            Offset(cx - r * 0.10f, cy - r * 0.68f - bob * 0.7f) to r * 0.11f
        )
        drops.forEach { (pt, dr) ->
            drawCircle(color = WaterFoam, radius = dr, center = pt)
            drawCircle(color = WaterOutline, radius = dr, center = pt, style = Stroke(width = 2.0f))
        }
    }
}

private fun DrawScope.drawWindSwirlCrescent(cx: Float, cy: Float, angleDeg: Float, r: Float, time: Float) {
    val sway = sin(time * 18f) * 3f
    rotate(angleDeg, pivot = Offset(cx, cy)) {
        // Outer translucent smoky wind trail ribbon (monochrome swirls ref!)
        val outerRibbon = Path().apply {
            moveTo(cx - r * 1.45f, cy + sway * 0.4f)
            cubicTo(cx - r * 0.55f, cy - r * 0.85f, cx + r * 0.55f, cy - r * 0.65f, cx + r * 0.95f, cy)
            cubicTo(cx + r * 0.55f, cy + r * 0.65f, cx - r * 0.55f, cy + r * 0.85f, cx - r * 1.45f, cy + sway * 0.4f)
        }
        drawPath(outerRibbon, color = WindMist.copy(alpha = 0.42f), style = Stroke(width = 11f, cap = StrokeCap.Round))
        drawPath(outerRibbon, color = WindMid.copy(alpha = 0.72f), style = Stroke(width = 5.5f, cap = StrokeCap.Round))

        // Crisp curved silky blade S-wisp
        val blade = Path().apply {
            moveTo(cx - r * 0.85f, cy - r * 0.52f)
            cubicTo(cx + r * 0.15f, cy - r * 0.95f, cx + r * 0.95f, cy - r * 0.25f, cx + r * 0.85f, cy + r * 0.05f)
            cubicTo(cx + r * 0.95f, cy + r * 0.30f, cx + r * 0.15f, cy + r * 0.95f, cx - r * 0.85f, cy + r * 0.52f)
            cubicTo(cx + r * 0.05f, cy + r * 0.48f, cx + r * 0.48f, cy + r * 0.14f, cx + r * 0.48f, cy)
            cubicTo(cx + r * 0.48f, cy - r * 0.14f, cx + r * 0.05f, cy - r * 0.48f, cx - r * 0.85f, cy - r * 0.52f)
            close()
        }
        drawPath(blade, color = WindWisp.copy(alpha = 0.92f))
        drawPath(
            Path().apply {
                moveTo(cx - r * 0.65f, cy - r * 0.50f)
                quadraticTo(cx + r * 0.42f, cy - r * 0.35f, cx + r * 0.68f, cy)
                quadraticTo(cx + r * 0.42f, cy + r * 0.35f, cx - r * 0.65f, cy + r * 0.50f)
            },
            color = Color.White,
            style = Stroke(width = 3.0f, cap = StrokeCap.Round)
        )

        // Small curling eddy loop trailing behind
        val swirlC = Offset(cx - r * 0.72f, cy + sway * 0.5f)
        drawArc(
            color = Color.White.copy(alpha = 0.75f),
            startAngle = (time * 360f) % 360f,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(swirlC.x - r * 0.30f, swirlC.y - r * 0.30f),
            size = Size(r * 0.60f, r * 0.60f),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawBraidedVineLance(cx: Float, cy: Float, angleDeg: Float, r: Float, time: Float) {
    val wriggle = sin(time * 16f) * r * 0.20f
    // Subtle pollen & chartreuse glow wake behind the flying Mokuton root lance
    drawCircle(
        brush = Brush.radialGradient(
            listOf(PollenMist.copy(alpha = 0.34f), FoliageMid.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.9f
        ),
        radius = r * 1.9f,
        center = Offset(cx, cy)
    )
    rotate(angleDeg, pivot = Offset(cx, cy)) {
        // Core gnarled slate-olive root spear
        val oliveCore = Path().apply {
            moveTo(cx - r * 1.65f, cy + wriggle * 0.4f)
            cubicTo(cx - r * 0.7f, cy - r * 0.22f, cx + r * 0.15f, cy + r * 0.20f, cx + r * 1.28f, cy)
        }
        drawPath(oliveCore, color = RootInk, style = Stroke(width = 13f, cap = StrokeCap.Round))
        drawPath(oliveCore, color = RootMid, style = Stroke(width = 8.4f, cap = StrokeCap.Round))
        drawPath(oliveCore, color = RootHighlight, style = Stroke(width = 2.6f, cap = StrokeCap.Round))

        // Twin spiraling chestnut-and-gold hardwood strands (Mokuton no Tenzo style!)
        val backStrand = Path().apply {
            moveTo(cx - r * 1.48f, cy - wriggle)
            cubicTo(cx - r * 0.62f, cy + r * 0.56f, cx + r * 0.10f, cy - r * 0.54f, cx + r * 1.12f, cy)
        }
        val frontStrand = Path().apply {
            moveTo(cx - r * 1.48f, cy + wriggle)
            cubicTo(cx - r * 0.62f, cy - r * 0.56f, cx + r * 0.10f, cy + r * 0.54f, cx + r * 1.18f, cy)
        }
        drawPath(backStrand, color = BarkInk, style = Stroke(width = 12f, cap = StrokeCap.Round))
        drawPath(backStrand, color = BarkShadow, style = Stroke(width = 7.8f, cap = StrokeCap.Round))
        drawPath(backStrand, color = BarkWarm, style = Stroke(width = 3.2f, cap = StrokeCap.Round))

        drawPath(frontStrand, color = BarkInk, style = Stroke(width = 12.5f, cap = StrokeCap.Round))
        drawPath(frontStrand, color = BarkMid, style = Stroke(width = 8.2f, cap = StrokeCap.Round))
        drawPath(frontStrand, color = BarkHighlight, style = Stroke(width = 2.9f, cap = StrokeCap.Round))

        // Dappled bright green foliage tufts clinging to the twisted wood
        drawDappledFoliageCluster(cx - r * 0.42f, cy - r * 0.36f, scale = 0.44f, time = time, fade = 1f)
        drawDappledFoliageCluster(cx + r * 0.14f, cy + r * 0.34f, scale = 0.40f, time = time + 1.1f, fade = 1f)

        // Forked woody claw spear tip with glowing golden lotus bud core
        val clawTop = Path().apply {
            moveTo(cx + r * 0.72f, cy - r * 0.08f)
            quadraticTo(cx + r * 1.05f, cy - r * 0.36f, cx + r * 1.32f, cy - r * 0.18f)
        }
        val clawBot = Path().apply {
            moveTo(cx + r * 0.72f, cy + r * 0.08f)
            quadraticTo(cx + r * 1.05f, cy + r * 0.36f, cx + r * 1.32f, cy + r * 0.18f)
        }
        drawPath(clawTop, color = BarkInk, style = Stroke(width = 6f, cap = StrokeCap.Round))
        drawPath(clawTop, color = BarkWarm, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
        drawPath(clawBot, color = BarkInk, style = Stroke(width = 6f, cap = StrokeCap.Round))
        drawPath(clawBot, color = BarkWarm, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
        drawCircle(color = BarkInk, radius = r * 0.24f, center = Offset(cx + r * 1.12f, cy))
        drawCircle(color = LotusCore, radius = r * 0.15f, center = Offset(cx + r * 1.12f, cy))
    }
}

private fun DrawScope.drawFacetedBoulder(cx: Float, cy: Float, r: Float, spinRad: Float, magma: Boolean) {
    rotate(Math.toDegrees(spinRad.toDouble()).toFloat(), pivot = Offset(cx, cy)) {
        val rock = Path().apply {
            moveTo(cx + r * 0.95f, cy - r * 0.18f)
            lineTo(cx + r * 0.42f, cy - r * 0.92f)
            lineTo(cx - r * 0.48f, cy - r * 0.80f)
            lineTo(cx - r * 0.98f, cy + r * 0.05f)
            lineTo(cx - r * 0.58f, cy + r * 0.88f)
            lineTo(cx + r * 0.50f, cy + r * 0.78f)
            close()
        }
        drawPath(rock, color = RockDark)
        // Upper lit facet
        val topFacet = Path().apply {
            moveTo(cx + r * 0.95f, cy - r * 0.18f)
            lineTo(cx + r * 0.42f, cy - r * 0.92f)
            lineTo(cx - r * 0.48f, cy - r * 0.80f)
            lineTo(cx - r * 0.12f, cy - r * 0.05f)
            close()
        }
        drawPath(topFacet, color = RockLight)
        // Bright rim highlight
        drawLine(RockRim, Offset(cx + r * 0.42f, cy - r * 0.92f), Offset(cx - r * 0.48f, cy - r * 0.80f), strokeWidth = 3.2f)
        // Glowing fissure cracks
        val crackCol = if (magma) LavaOrange else RockRim.copy(alpha = 0.7f)
        drawLine(crackCol, Offset(cx - r * 0.35f, cy - r * 0.1f), Offset(cx + r * 0.15f, cy + r * 0.18f), strokeWidth = 2.8f)
        drawLine(if (magma) LavaYellow else Color.White.copy(alpha = 0.45f), Offset(cx + r * 0.15f, cy + r * 0.18f), Offset(cx + r * 0.52f, cy + r * 0.55f), strokeWidth = 2.0f)
        drawPath(rock, color = RockOutline, style = Stroke(width = 3.8f, join = StrokeJoin.Round))
    }
}

// ── 2. Persistent Multi-Element Animated Zones (All 10+10 Combos!) ───────────

internal fun DrawScope.drawElementZone2D(z: ElementZone, time: Float) {
    val fade = (z.life / z.maxLife).coerceIn(0f, 1f)
    val elems = z.elements.ifEmpty { inferElementsFromName(z.name) }
    val hasKim = ElementType.KIM in elems
    val hasMoc = ElementType.MOC in elems
    val hasThuy = ElementType.THUY in elems
    val hasHoa = ElementType.HOA in elems
    val hasTho = ElementType.THO in elems
    val hasLoi = ElementType.LOI in elems
    val isSteam = (hasThuy && hasHoa) || z.name.contains("Hơi") || z.name.contains("Tro")
    val isMud = (hasThuy && hasTho) || z.name.contains("Bùn") || z.name.contains("Đầm Lầy")
    val isLava = (hasHoa && hasTho) || z.name.contains("Nham") || z.name.contains("Than") || z.name.contains("Suối Lửa")
    val isStorm = hasLoi || z.name.contains("Lôi Bão") || z.name.contains("Bão Tố") || elems.size >= 3

    val cx = z.x
    val cy = z.y
    val r = z.radius
    val phase = time + z.id * 0.9f

    // Base glowing aura pool
    drawCircle(
        brush = Brush.radialGradient(
            listOf(z.color.copy(alpha = 0.36f * fade), z.color.copy(alpha = 0.14f * fade), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.15f
        ),
        radius = r * 1.15f,
        center = Offset(cx, cy)
    )

    // Layer A: THỔ / MUD / LAVA base ring
    if (hasTho || isMud || isLava) {
        val poolCol = when {
            isLava -> LavaRed
            isMud -> Color(0xFF4E342E)
            else -> RockDark
        }
        val rimCol = when {
            isLava -> LavaOrange
            isMud -> Color(0xFF8D6E63)
            else -> RockMid
        }
        drawCircle(color = poolCol.copy(alpha = 0.56f * fade), radius = r * 0.90f, center = Offset(cx, cy))
        drawCircle(color = rimCol.copy(alpha = 0.85f * fade), radius = r * 0.90f, center = Offset(cx, cy), style = Stroke(width = 6f))
        if (isLava) {
            // Bubbling glowing lava veins
            for (i in 0 until 6) {
                val a = i * 1.05f + phase * 0.2f
                val bx = cx + cos(a) * r * (0.28f + (i % 3) * 0.19f)
                val by = cy + sin(a) * r * (0.24f + (i % 2) * 0.24f)
                val br = (8f + 5f * abs(sin(phase * 4f + i * 2f))) * fade
                drawCircle(color = LavaOrange.copy(alpha = 0.82f * fade), radius = br, center = Offset(bx, by))
                drawCircle(color = LavaYellow.copy(alpha = 0.90f * fade), radius = br * 0.45f, center = Offset(bx, by))
            }
        }
        // Erupting perimeter rock spikes (Earth ref!)
        drawEarthSpikesArc(cx, cy, r * 0.72f, 6, phase, fade, magma = isLava)
    }

    // Layer B: THỦY stylized dark-outlined curling wave arcs & droplets
    if (hasThuy) {
        rotate(degrees = phase * 48f, pivot = Offset(cx, cy)) {
            for (i in 0 until 3) {
                val start = i * 120f
                val rectSize = Size(r * 1.82f, r * 1.82f)
                val topLeft = Offset(cx - r * 0.91f, cy - r * 0.91f)
                drawArc(WaterOutline.copy(alpha = 0.85f * fade), start, 78f, false, topLeft, rectSize, style = Stroke(width = 18f, cap = StrokeCap.Round))
                drawArc(WaterDeep.copy(alpha = 0.9f * fade), start, 74f, false, topLeft, rectSize, style = Stroke(width = 12f, cap = StrokeCap.Round))
                drawArc(WaterTeal.copy(alpha = 0.95f * fade), start + 6f, 56f, false, topLeft, rectSize, style = Stroke(width = 7f, cap = StrokeCap.Round))
                drawArc(WaterFoam.copy(alpha = fade), start + 18f, 30f, false, topLeft, rectSize, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
            }
        }
        // Bobbing outlined water droplets
        for (i in 0 until 6) {
            val a = phase * 1.5f + i * 1.05f
            val dx = cx + cos(a) * r * 0.62f
            val dy = cy + sin(a) * r * 0.62f + sin(phase * 7f + i) * 5f
            drawCircle(color = WaterFoam.copy(alpha = 0.9f * fade), radius = 6f, center = Offset(dx, dy))
            drawCircle(color = WaterOutline.copy(alpha = 0.85f * fade), radius = 6f, center = Offset(dx, dy), style = Stroke(width = 2f))
        }
    }

    // Layer C: MỘC braided beanstalk vine wreath + veined leaves + spiral tendrils
    if (hasMoc) {
        drawBraidedVineRing(cx, cy, r * 0.88f, phase, fade, leafCount = if (elems.size >= 3) 8 else 6)
    }

    // Layer D: HỎA stylized glowing cel-shaded flame sheets + charred grass blades (matching reference screenshots!)
    if (hasHoa) {
        drawFireGrassPatch2D(cx, cy, r, phase, fade, dense = elems.size >= 3)
    }

    // Layer E: KIM silky layered monochrome/cyan swirling wind ribbons
    if (hasKim) {
        drawWindVortexRings(cx, cy, r * 0.92f, phase, fade, accent = if (hasHoa) FireGold else WindMid)
    }

    // Layer F: Billowing white anime steam clouds (Hơi Nước / Chưng Hơi Lâm / Tro Lửa)
    if (isSteam) {
        for (i in 0 until 5) {
            val a = phase * 0.9f + i * 1.25f
            val sx = cx + cos(a) * r * 0.42f
            val sy = cy + sin(a) * r * 0.34f - (abs(sin(phase * 2.5f + i)) * 18f)
            val sr = (20f + 10f * sin(phase * 3f + i)) * fade
            drawCircle(color = Color.White.copy(alpha = 0.42f * fade), radius = sr, center = Offset(sx, sy))
            drawCircle(color = Color(0xFFCFD8DC).copy(alpha = 0.32f * fade), radius = sr, center = Offset(sx, sy), style = Stroke(width = 2f))
        }
    }

    // Layer G: Central crackling earth/energy orb (center motif from Earth ref!) for 3-element & storm zones
    if (isStorm) {
        drawCracklingOrb(cx, cy, r * 0.30f, z.color, phase, fade)
    }
}

// ── 3. One-Shot Dramatic 2D Spell Bursts (All 5 Base + 20 Reactions!) ────────

internal fun DrawScope.drawElementBurst2D(b: ElementSpellBurst, time: Float) {
    val progress = (1f - b.life / b.maxLife).coerceIn(0f, 1f)
    val fade = (b.life / b.maxLife).coerceIn(0f, 1f)
    val r = b.radius * (0.35f + 0.72f * progress)

    when (b.kind) {
        ElementBurstKind.FIRE_JET -> {
            // Sweeping fan of 3 cel-shaded fireballs shooting forward!
            rotate(Math.toDegrees(b.angleRad.toDouble()).toFloat(), pivot = Offset(b.x, b.y)) {
                val dist = b.radius * (0.2f + 0.85f * progress)
                drawCelShadedFireball(b.x + dist, b.y, 0f, (24f + 10f * fade), time * 1.4f + b.seed)
                drawCelShadedFireball(b.x + dist * 0.82f, b.y - 34f * progress, -14f, 18f * fade, time * 1.6f + b.seed + 1f)
                drawCelShadedFireball(b.x + dist * 0.82f, b.y + 34f * progress, 14f, 18f * fade, time * 1.6f + b.seed + 2f)
            }
        }
        ElementBurstKind.WATER_WAVE -> {
            // Giant curling stylized pixel tsunami wave arc + bouncing droplets + tiny leaping fish silhouette!
            drawGiantWaterWaveBurst(b.x, b.y, b.angleRad, r, progress, fade)
        }
        ElementBurstKind.WIND_SWIRL -> {
            drawWindVortexRings(b.x, b.y, r * 1.15f, time * 1.4f + b.seed, fade, accent = b.primaryColor)
        }
        ElementBurstKind.VINE_SNARE -> {
            // Deep Forest Emergence: gnarled olive roots gripping outward + twisted hardwood ring + blooming toxic lotus!
            drawPollenMistCloud(b.x, b.y, r * 1.05f, time + b.seed, fade * 0.9f, count = 7)
            for (i in 0 until 6) {
                val a = (i / 6f) * (PI * 2f).toFloat() + b.seed * 0.35f
                drawGnarledForestRoot(
                    b.x, b.y + 4f, a,
                    length = r * (0.72f + (i % 2) * 0.32f),
                    thickness = 12f * (0.65f + fade * 0.35f),
                    time = time + i,
                    fade = fade
                )
            }
            drawBraidedVineRing(b.x, b.y, r * 0.86f, time + b.seed, fade, leafCount = 8)
            drawMokutonLotus(
                b.x, b.y - 10f - progress * 8f,
                size = 22f + progress * 16f,
                openProgress = (0.35f + progress * 0.65f).coerceIn(0f, 1f),
                time = time + b.seed,
                fade = fade
            )
        }
        ElementBurstKind.EARTH_SPIKES -> {
            // Diagonal row of shaded jagged rock spikes bursting out + stone impact pillar!
            drawEarthSpikesBurst(b.x, b.y, r, progress, fade, magma = false)
        }
        ElementBurstKind.LAVA_PILLAR -> {
            // Fiery magma pillar shooting upward from dark cracked rubble (Earth ref right motif!)
            drawEarthSpikesBurst(b.x, b.y, r * 0.9f, progress, fade, magma = true)
            drawVerticalPillar(b.x, b.y, width = r * 0.34f, height = r * 1.75f * (0.4f + 0.6f * sin(progress * PI.toFloat())), isLava = true, fade = fade, time = time)
        }
        ElementBurstKind.STONE_PILLAR -> {
            // Tan stone beam pillar + blazing white ground impact rays (Earth ref left motif!)
            drawVerticalPillar(b.x, b.y, width = r * 0.28f, height = r * 1.85f * (0.45f + 0.55f * sin(progress * PI.toFloat())), isLava = false, fade = fade, time = time)
        }
        ElementBurstKind.CRACKLING_ORB -> {
            // Floating earth/storm core wrapped in perpendicular white orbital rings & cyan electric arcs (Earth ref center!)
            drawCracklingOrb(b.x, b.y - 16f, r * 0.58f, b.primaryColor, time * 1.6f + b.seed, fade)
        }
        ElementBurstKind.STEAM_BILLOW -> {
            for (i in 0 until 8) {
                val a = (i / 8f) * (PI * 2f).toFloat() + b.seed * 0.3f
                val d = r * (0.28f + 0.55f * progress)
                val sx = b.x + cos(a) * d
                val sy = b.y + sin(a) * d - progress * 28f
                val sr = (22f + 22f * progress) * fade
                drawCircle(color = Color.White.copy(alpha = 0.65f * fade), radius = sr, center = Offset(sx, sy))
                drawCircle(color = Color(0xFFB0BEC5).copy(alpha = 0.55f * fade), radius = sr, center = Offset(sx, sy), style = Stroke(width = 2.6f))
            }
        }
        ElementBurstKind.MUD_ERUPTION -> {
            for (i in 0 until 9) {
                val a = (i / 9f) * (PI * 2f).toFloat() + b.seed * 0.4f
                val d = r * (0.22f + 0.72f * progress)
                val mx = b.x + cos(a) * d
                val my = b.y + sin(a) * d - sin(progress * PI.toFloat()) * 24f
                drawCircle(color = Color(0xFF5D4037).copy(alpha = 0.88f * fade), radius = (11f + (i % 3) * 4f) * fade, center = Offset(mx, my))
                drawCircle(color = RockOutline.copy(alpha = 0.82f * fade), radius = (11f + (i % 3) * 4f) * fade, center = Offset(mx, my), style = Stroke(width = 2.4f))
            }
            drawEarthSpikesBurst(b.x, b.y, r * 0.82f, progress, fade, magma = false)
        }
        ElementBurstKind.TORNADO_CYCLONE -> {
            // Tall stacked swirling wind cyclone rings rising from ground
            val rings = 5
            for (i in 0 until rings) {
                val yOff = -i * 22f * (0.5f + 0.5f * progress)
                val rx = r * (0.34f + i * 0.14f)
                val ry = rx * 0.36f
                rotate(degrees = (if (i % 2 == 0) 1f else -1f) * time * 260f + i * 35f, pivot = Offset(b.x, b.y + yOff)) {
                    drawOval(
                        color = b.primaryColor.copy(alpha = 0.48f * fade),
                        topLeft = Offset(b.x - rx, b.y + yOff - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 9f * fade)
                    )
                    drawOval(
                        color = Color.White.copy(alpha = 0.85f * fade),
                        topLeft = Offset(b.x - rx * 0.94f, b.y + yOff - ry * 0.94f),
                        size = Size(rx * 1.88f, ry * 1.88f),
                        style = Stroke(width = 3.2f * fade)
                    )
                }
            }
        }
        ElementBurstKind.STORM_TEMPEST -> {
            // Ultimate composite: Giant wave crest + cyclone ribbons + crackling energy orb!
            drawGiantWaterWaveBurst(b.x, b.y, b.angleRad, r * 0.95f, progress, fade)
            drawWindVortexRings(b.x, b.y, r * 1.15f, time * 1.8f + b.seed, fade, accent = b.secondaryColor)
            drawCracklingOrb(b.x, b.y - 12f, r * 0.38f, b.primaryColor, time * 2f, fade)
        }
        ElementBurstKind.WIND_SPHERE_BLAST -> {
            drawWindSphereBlast2D(b.x, b.y, b.angleRad, b.radius, progress, fade, time + b.seed)
        }
        ElementBurstKind.WATER_CONE_BLAST -> {
            drawWaterConeBlast2D(b.x, b.y, b.angleRad, b.radius, progress, fade, time + b.seed)
        }
        ElementBurstKind.WATER_CRYSTAL_LAUNCH -> {
            drawWaterCrystalLaunch2D(b.x, b.y, b.radius, progress, fade, time + b.seed)
        }
        ElementBurstKind.TSUNAMI_CRASH -> {
            drawTsunamiCrashBurst2D(b.x, b.y, b.angleRad, b.radius, progress, fade, time + b.seed)
        }
        ElementBurstKind.HOA_BOI_RE -> {
            // Charred Mokuton roots erupting in flames + scorched lotus petals & spreading fire ring (Hỏa Bồi Rễ!)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(FireGold.copy(alpha = 0.58f * fade), FireOuter.copy(alpha = 0.38f * fade), Color.Transparent),
                    center = Offset(b.x, b.y),
                    radius = r * (0.45f + progress * 0.78f)
                ),
                radius = r * (0.45f + progress * 0.78f),
                center = Offset(b.x, b.y)
            )
            for (i in 0 until 6) {
                val a = (i / 6f) * (PI * 2f).toFloat() + b.seed * 0.5f
                drawGnarledForestRoot(b.x, b.y + 4f, a, r * (0.58f + progress * 0.42f), 11f * fade, time + i, fade, charred = true)
            }
            drawBraidedVineRing(b.x, b.y, r * (0.35f + progress * 0.56f), time * 2.2f + b.seed, fade * 0.92f, leafCount = 6, charred = true)
            for (i in 0 until 8) {
                val a = (i / 8f) * (PI * 2f).toFloat() + progress * 0.8f
                val d = r * (0.25f + progress * 0.68f)
                drawUprightCelFlame(
                    b.x + cos(a) * d,
                    b.y + sin(a) * d * 0.78f,
                    21f * (1f - progress * 0.3f),
                    50f * (1f - progress * 0.35f),
                    time + i * 0.6f,
                    alpha = fade
                )
            }
            drawMokutonLotus(b.x, b.y - 12f, 24f + progress * 14f, openProgress = 1f, time = time, fade = fade * 0.88f, blazing = true)
        }
        ElementBurstKind.MOC_MERGE -> {
            // Grand Mokuton no Tenzo fusion: spiraling hardwood trunks + giant blooming lotus + golden pollen aura!
            drawPollenMistCloud(b.x, b.y, r * 1.12f, time * 1.2f, fade, count = 9)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(LotusCore.copy(alpha = 0.62f * fade), FoliageBright.copy(alpha = 0.36f * fade), Color.Transparent),
                    center = Offset(b.x, b.y),
                    radius = r * (0.40f + progress * 0.80f)
                ),
                radius = r * (0.40f + progress * 0.80f),
                center = Offset(b.x, b.y)
            )
            // 4 massive spiraling hardwood trunks curving upward like a sacred canopy
            for (side in -1..1 step 2) {
                drawSpiralingHardwoodCurve(
                    p0 = Offset(b.x + side * 12f, b.y + 18f),
                    p1 = Offset(b.x + side * r * (0.36f + progress * 0.25f), b.y - r * 0.16f),
                    p2 = Offset(b.x + side * r * (0.68f + progress * 0.22f), b.y - r * 0.58f),
                    p3 = Offset(b.x + side * r * (0.88f + progress * 0.26f), b.y - r * 0.92f),
                    baseWidth = 24f * (0.6f + fade * 0.4f),
                    tipWidth = 7f,
                    fade = fade
                )
                drawDappledFoliageCluster(
                    b.x + side * r * (0.72f + progress * 0.20f),
                    b.y - r * 0.72f,
                    scale = 0.95f * fade,
                    time = time + side,
                    fade = fade
                )
            }
            drawBraidedVineRing(b.x, b.y, r * (0.30f + progress * 0.68f), time * 2.4f, fade, leafCount = 8)
            drawMokutonLotus(b.x, b.y - 24f - progress * 14f, size = 32f + progress * 22f, openProgress = (0.3f + progress * 0.7f).coerceIn(0f, 1f), time = time, fade = fade)
            drawCircle(
                color = LotusCore.copy(alpha = 0.88f * fade),
                radius = r * (0.24f + progress * 0.58f),
                center = Offset(b.x, b.y),
                style = Stroke(width = 6f * fade)
            )
        }
        ElementBurstKind.METEOR_IMPACT -> {
            // Chibaku Tensei impact: billowing cream-gold dust plume inside jagged hatched crater ridges
            drawOval(
                brush = Brush.radialGradient(
                    listOf(DustCream.copy(alpha = 0.56f * fade), PlanetOchre.copy(alpha = 0.34f * fade), Color.Transparent),
                    center = Offset(b.x, b.y),
                    radius = r * (0.48f + progress * 0.72f)
                ),
                topLeft = Offset(b.x - r * (0.48f + progress * 0.72f), b.y - r * (0.30f + progress * 0.44f)),
                size = Size(r * 2f * (0.48f + progress * 0.72f), r * 2f * (0.30f + progress * 0.44f))
            )
            // Expanding golden-ochre shockwave ring
            drawOval(
                color = PlanetInk.copy(alpha = 0.72f * fade),
                topLeft = Offset(b.x - r * (0.42f + progress * 0.68f), b.y - r * (0.24f + progress * 0.38f)),
                size = Size(r * 2f * (0.42f + progress * 0.68f), r * 2f * (0.24f + progress * 0.38f)),
                style = Stroke(width = 7f * fade)
            )
            drawOval(
                color = DustCream.copy(alpha = 0.90f * fade),
                topLeft = Offset(b.x - r * (0.42f + progress * 0.68f), b.y - r * (0.24f + progress * 0.38f)),
                size = Size(r * 2f * (0.42f + progress * 0.68f), r * 2f * (0.24f + progress * 0.38f)),
                style = Stroke(width = 3.2f * fade)
            )
            // Jagged ink-hatched crater ridges + billowing cream dust plume erupting straight up
            drawCraterDustPlume(b.x, b.y, r, progress, fade, b.seed.toFloat())
            // Scattered fractured planetoid chunks blasted outward
            for (i in 0 until 7) {
                val a = (i / 7f) * (PI * 2f).toFloat() + b.seed
                val d = r * (0.22f + progress * 0.80f)
                val cx = b.x + cos(a) * d
                val cy = b.y + sin(a) * d * 0.56f - sin(progress * PI.toFloat()) * (56f + (i % 3) * 18f)
                val s = (9f + (i % 3) * 3.5f) * (1f - progress * 0.28f)
                drawChibakuDebrisChunk(cx, cy, s, time * 7f + i * 1.4f, fade)
            }
        }
        ElementBurstKind.HOA_THAN_SLAM -> {
            // Shinsu Senju slam: golden-ochre palm shockwaves + ink-hatched rock crater + billowing cream dust
            val ringW = r * (0.38f + progress * 0.72f)
            val ringH = r * (0.22f + progress * 0.42f)
            drawOval(
                brush = Brush.radialGradient(
                    listOf(SenjuRim.copy(alpha = 0.64f * fade), SenjuOchre.copy(alpha = 0.38f * fade), Color.Transparent),
                    center = Offset(b.x, b.y),
                    radius = ringW * 1.05f
                ),
                topLeft = Offset(b.x - ringW * 1.05f, b.y - ringH * 1.25f),
                size = Size(ringW * 2.1f, ringH * 2.5f)
            )
            // Outer ink-outlined ochre slam ring
            drawOval(
                color = SenjuInk.copy(alpha = 0.82f * fade),
                topLeft = Offset(b.x - ringW, b.y - ringH),
                size = Size(ringW * 2f, ringH * 2f),
                style = Stroke(width = 8.5f * fade)
            )
            drawOval(
                color = SenjuGold.copy(alpha = 0.94f * fade),
                topLeft = Offset(b.x - ringW, b.y - ringH),
                size = Size(ringW * 2f, ringH * 2f),
                style = Stroke(width = 4.2f * fade)
            )
            // 4 colossal golden-ochre Senju open-palm strikes slamming outward!
            for (i in 0 until 4) {
                val a = (i / 4f) * (PI * 2f).toFloat() + b.seed * 0.5f + PI.toFloat() * 0.25f
                val dist = r * (0.26f + progress * 0.52f)
                val px = b.x + cos(a) * dist
                val py = b.y + sin(a) * dist * 0.56f - 10f * fade
                val deg = Math.toDegrees(a.toDouble()).toFloat()
                drawSenjuPalmStrike(px, py, deg, size = (28f + progress * 16f) * (0.72f + fade * 0.35f), alpha = fade * 0.92f)
            }
            // Billowing dust plume + ink-hatched stone spikes erupting around the slam
            drawCraterDustPlume(b.x, b.y + 4f, r * 0.86f, progress, fade * 0.9f, b.seed + 1.2f)
            for (i in 0 until 8) {
                val a = (i / 8f) * (PI * 2f).toFloat()
                val d = r * (0.30f + progress * 0.58f)
                val sx = b.x + cos(a) * d
                val sy = b.y + sin(a) * d * 0.60f
                val h = (38f + (i % 2) * 14f) * fade
                val w = 10f + (i % 3) * 2.5f
                val spike = Path().apply {
                    moveTo(sx - w, sy + 6f)
                    lineTo(sx - w * 0.22f, sy - h * 0.65f)
                    lineTo(sx, sy - h)
                    lineTo(sx + w * 0.35f, sy - h * 0.52f)
                    lineTo(sx + w, sy + 6f)
                    close()
                }
                drawPath(spike, color = if (i % 2 == 0) SenjuOchre else PlanetMid)
                drawPath(
                    Path().apply {
                        moveTo(sx, sy - h)
                        lineTo(sx + w * 0.35f, sy - h * 0.52f)
                        lineTo(sx + w, sy + 6f)
                        lineTo(sx + 1f, sy + 6f)
                        close()
                    },
                    color = SenjuShadow.copy(alpha = 0.72f * fade)
                )
                drawLine(SenjuInk.copy(alpha = 0.8f * fade), Offset(sx - w * 0.45f, sy - h * 0.2f), Offset(sx + w * 0.42f, sy - h * 0.44f), strokeWidth = 1.6f)
                drawPath(spike, color = SenjuInk.copy(alpha = 0.92f * fade), style = Stroke(width = 2.2f, join = StrokeJoin.Round))
            }
            // Colossal golden-ochre Senju statue arm & fist crashing down from above!
            val fistDrop = (1f - progress * progress).coerceIn(0f, 1f)
            val fistY = b.y - 24f - fistDrop * 240f
            val armTopY = fistY - 220f
            drawLine(
                color = SenjuInk.copy(alpha = fade * 0.9f),
                start = Offset(b.x, armTopY),
                end = Offset(b.x, fistY - 12f),
                strokeWidth = 58f,
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(SenjuShadow.copy(alpha = fade), SenjuGold.copy(alpha = fade), SenjuRim.copy(alpha = fade)),
                    startX = b.x - 26f,
                    endX = b.x + 26f
                ),
                start = Offset(b.x, armTopY),
                end = Offset(b.x, fistY - 12f),
                strokeWidth = 48f,
                cap = StrokeCap.Round
            )
            drawSenjuPalmStrike(b.x, fistY, 90f, size = 108f * (0.86f + fade * 0.18f), alpha = fade)
        }
        ElementBurstKind.WIND_VORTEX_BLAST -> {
            val ringR = r * (0.28f + progress * 0.85f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF6EE7B7).copy(alpha = 0.42f * fade), Color(0xFF10B981).copy(alpha = 0.22f * fade), Color.Transparent),
                    center = Offset(b.x, b.y), radius = ringR * 1.1f
                ),
                radius = ringR * 1.1f, center = Offset(b.x, b.y)
            )
            drawCircle(color = Color(0xFF2EE6A6).copy(alpha = 0.92f * fade), radius = ringR, center = Offset(b.x, b.y), style = Stroke(width = 14f * fade))
            drawCircle(color = Color.White.copy(alpha = 0.90f * fade), radius = ringR * 0.92f, center = Offset(b.x, b.y), style = Stroke(width = 4.2f * fade))
            for (i in 0 until 10) {
                val a = (i / 10f) * (PI * 2f).toFloat() + progress * 1.4f
                val x1 = b.x + cos(a) * ringR * 0.72f
                val y1 = b.y + sin(a) * ringR * 0.72f
                val x2 = b.x + cos(a) * ringR * 1.08f
                val y2 = b.y + sin(a) * ringR * 1.08f
                drawLine(Color(0xFFA7F3D0).copy(alpha = fade), Offset(x1, y1), Offset(x2, y2), strokeWidth = 3.5f * fade, cap = StrokeCap.Round)
            }
        }
        ElementBurstKind.LOI_ELECTROCUTE -> {
            val ringR = r * (0.25f + progress * 0.75f)
            drawCircle(color = Color(0xFF67E8F9).copy(alpha = 0.85f * fade), radius = ringR, center = Offset(b.x, b.y), style = Stroke(width = 7f * fade))
            drawCircle(color = Color(0xFFA855F7).copy(alpha = 0.72f * fade), radius = ringR * 0.72f, center = Offset(b.x, b.y), style = Stroke(width = 4.5f * fade))
            for (i in 0 until 6) {
                val a = (i / 6f) * (PI * 2f).toFloat() + b.seed * 0.6f
                val xm = b.x + cos(a + 0.18f) * ringR * 0.56f
                val ym = b.y + sin(a + 0.18f) * ringR * 0.56f
                val x2 = b.x + cos(a) * ringR
                val y2 = b.y + sin(a) * ringR
                drawLine(Color(0xFF67E8F9).copy(alpha = fade), Offset(b.x, b.y), Offset(xm, ym), strokeWidth = 4f * fade, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = fade), Offset(xm, ym), Offset(x2, y2), strokeWidth = 2.2f * fade, cap = StrokeCap.Round)
            }
        }
        ElementBurstKind.LOI_OVERLOAD -> {
            val blastR = r * (0.30f + progress * 0.82f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.75f * fade), Color(0xFFFF6E9C).copy(alpha = 0.55f * fade), Color(0xFFA855F7).copy(alpha = 0.25f * fade), Color.Transparent),
                    center = Offset(b.x, b.y), radius = blastR * 1.15f
                ),
                radius = blastR * 1.15f, center = Offset(b.x, b.y)
            )
            drawCircle(color = Color(0xFFFF6E9C).copy(alpha = 0.92f * fade), radius = blastR, center = Offset(b.x, b.y), style = Stroke(width = 11f * fade))
            drawCircle(color = FireGold.copy(alpha = 0.88f * fade), radius = blastR * 0.76f, center = Offset(b.x, b.y), style = Stroke(width = 5f * fade))
        }
        ElementBurstKind.LOI_CANCEL -> {
            val puffR = r * (0.35f + progress * 0.65f)
            drawCircle(color = Color(0xFF94A3B8).copy(alpha = 0.42f * fade), radius = puffR, center = Offset(b.x, b.y), style = Stroke(width = 4f * fade))
            drawLine(Color(0xFFCBD5E1).copy(alpha = 0.7f * fade), Offset(b.x - 18f, b.y - 18f), Offset(b.x + 18f, b.y + 18f), strokeWidth = 3f * fade, cap = StrokeCap.Round)
            drawLine(Color(0xFFCBD5E1).copy(alpha = 0.7f * fade), Offset(b.x + 18f, b.y - 18f), Offset(b.x - 18f, b.y + 18f), strokeWidth = 3f * fade, cap = StrokeCap.Round)
        }
    }
}

// ── 4. Status Effects Drawn Directly on Enemies ──────────────────────────────

internal fun DrawScope.drawRootedVinesOnEnemy(e: EnemyEntity, time: Float) {
    val hasRootBind = e.rootBindTimer > 0f
    val hasBurnSpread = e.burningSpreadTimer > 0f
    val hasPoison = e.poisonDotTimer > 0f
    if (e.rootTimer <= 0f && !hasRootBind && !hasBurnSpread && !hasPoison) return

    val drawY = e.y - e.airHeight.coerceAtLeast(0f)
    val rx = e.radius * (if (hasRootBind) 1.42f else 1.26f)
    val ry = e.radius * (if (hasRootBind) 0.78f else 0.66f)

    // Drifting chartreuse-gold toxic pollen cloud enveloping poisoned enemies (Deep Forest Bloom!)
    if (hasPoison) {
        drawPollenMistCloud(e.x, drawY + 2f, e.radius * 1.45f, time * 1.3f, fade = 0.78f, count = 4)
    }

    if (e.rootTimer > 0f || hasRootBind) {
        // Gnarled olive ground roots gripping up around the enemy's feet
        if (hasRootBind) {
            drawGnarledForestRoot(e.x - e.radius * 0.6f, drawY + e.radius * 0.35f, -2.5f, e.radius * 0.95f, 8.5f, time, 0.92f, charred = hasBurnSpread)
            drawGnarledForestRoot(e.x + e.radius * 0.6f, drawY + e.radius * 0.35f, -0.6f, e.radius * 0.95f, 8.5f, time + 1.1f, 0.92f, charred = hasBurnSpread)
        }
        val strokeBase = if (hasRootBind) 13.5f else 10.5f
        // Two heavy interwoven Mokuton hardwood coils gripping the enemy
        for (s in -1..1 step 2) {
            val vine = Path().apply {
                moveTo(e.x - rx, drawY + ry * 0.82f * s)
                cubicTo(e.x - rx * 0.22f, drawY - ry * 0.92f * s, e.x + rx * 0.32f, drawY + ry * 0.92f * s, e.x + rx, drawY - ry * 0.52f * s)
            }
            val outlineCol = if (hasBurnSpread) FireDark else BarkInk
            val bodyCol = if (hasBurnSpread) FireOuter else (if (s > 0) BarkMid else RootMid)
            val rimCol = if (hasBurnSpread) FireGold else (if (s > 0) BarkHighlight else RootHighlight)
            drawPath(vine, color = outlineCol, style = Stroke(width = strokeBase, cap = StrokeCap.Round))
            drawPath(vine, color = bodyCol, style = Stroke(width = strokeBase * 0.62f, cap = StrokeCap.Round))
            drawPath(vine, color = rimCol, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
        }
        if (hasRootBind) {
            // Small blooming Mokuton lotus bud sprouting from the binding roots
            drawMokutonLotus(e.x + rx * 0.62f, drawY + ry * 0.25f, size = 14f, openProgress = 0.85f, time = time + e.id, fade = 0.95f, blazing = hasBurnSpread)
            drawDappledFoliageCluster(e.x - rx * 0.72f, drawY - ry * 0.22f, scale = 0.36f, time = time, fade = 0.95f)
        } else {
            drawVeinedLeaf(e.x - rx * 0.82f, drawY - ry * 0.15f, -2.2f, 15f)
        }
    }

    if (hasBurnSpread) {
        // Blazing Hỏa Bồi Rễ flames licking off the enemy / burning hardwood roots
        val flameScale = if (hasRootBind) 1.32f else 0.95f
        drawUprightCelFlame(e.x - e.radius * 0.48f, drawY + 6f, 13f * flameScale, 30f * flameScale, time + 0.3f, alpha = 0.92f)
        drawUprightCelFlame(e.x + e.radius * 0.48f, drawY + 8f, 13f * flameScale, 28f * flameScale, time + 1.4f, alpha = 0.92f)
        if (hasRootBind) {
            drawUprightCelFlame(e.x, drawY - 6f, 15f, 36f, time + 2.1f, alpha = 0.96f)
        }
    }
}

internal fun DrawScope.drawSlowWaterRippleOnEnemy(e: EnemyEntity, time: Float) {
    if (e.slowTimer <= 0f) return
    val ry = e.radius * 0.42f
    val rx = e.radius * (1.15f + 0.14f * sin(time * 6f))
    drawOval(
        color = WaterOutline.copy(alpha = 0.72f),
        topLeft = Offset(e.x - rx, e.y + e.radius * 0.25f - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 5f)
    )
    drawOval(
        color = WaterFoam.copy(alpha = 0.82f),
        topLeft = Offset(e.x - rx * 0.96f, e.y + e.radius * 0.25f - ry * 0.96f),
        size = Size(rx * 1.92f, ry * 1.92f),
        style = Stroke(width = 2.2f)
    )
}

// ── 5. Shared Hand-Crafted 2D Drawing Primitives ─────────────────────────────

private fun DrawScope.drawUprightCelFlame(cx: Float, baseY: Float, width: Float, height: Float, time: Float, alpha: Float = 1f) {
    if (alpha <= 0.01f || width <= 0.5f || height <= 0.5f) return
    val sway = sin(time * 16f) * (width * 0.30f)
    val sway2 = cos(time * 13f + 0.9f) * (width * 0.22f)

    // Soft radiant crimson-orange outer halo
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFF4D00).copy(alpha = 0.44f * alpha), Color(0xFFFF2200).copy(alpha = 0.14f * alpha), Color.Transparent),
            center = Offset(cx, baseY - height * 0.36f),
            radius = maxOf(width * 1.25f, height * 0.72f).coerceAtLeast(1f)
        ),
        topLeft = Offset(cx - width * 1.1f, baseY - height * 1.05f),
        size = Size(width * 2.2f, height * 1.25f)
    )

    // Outer jagged crimson-orange flame sheet with dual flickering tongues
    val outer = Path().apply {
        moveTo(cx - width * 0.58f, baseY + 3f)
        cubicTo(cx - width * 0.85f, baseY - height * 0.45f, cx - width * 0.46f, baseY - height * 0.74f, cx - width * 0.28f + sway2 * 0.7f, baseY - height * 0.78f)
        lineTo(cx - width * 0.12f + sway * 0.4f, baseY - height * 0.54f)
        cubicTo(cx - width * 0.16f, baseY - height * 0.78f, cx + width * 0.04f, baseY - height * 0.92f, cx + sway, baseY - height * 1.08f)
        cubicTo(cx + width * 0.24f, baseY - height * 0.80f, cx + width * 0.38f, baseY - height * 0.68f, cx + width * 0.32f + sway2, baseY - height * 0.72f)
        cubicTo(cx + width * 0.58f, baseY - height * 0.52f, cx + width * 0.82f, baseY - height * 0.36f, cx + width * 0.58f, baseY + 3f)
        quadraticTo(cx, baseY + width * 0.20f, cx - width * 0.58f, baseY + 3f)
        close()
    }
    drawPath(outer, color = Color(0xFFFF3600).copy(alpha = 0.92f * alpha))

    // Bright mid orange-amber sheet
    val mid = Path().apply {
        moveTo(cx - width * 0.40f, baseY + 1f)
        cubicTo(cx - width * 0.58f, baseY - height * 0.36f, cx - width * 0.20f, baseY - height * 0.68f, cx + sway * 0.72f, baseY - height * 0.88f)
        cubicTo(cx + width * 0.30f, baseY - height * 0.62f, cx + width * 0.55f, baseY - height * 0.32f, cx + width * 0.40f, baseY + 1f)
        close()
    }
    drawPath(mid, color = Color(0xFFFF9800).copy(alpha = 0.95f * alpha))

    // Luminous yellow-gold inner tongue
    val gold = Path().apply {
        moveTo(cx - width * 0.25f, baseY)
        cubicTo(cx - width * 0.34f, baseY - height * 0.28f, cx + sway * 0.35f, baseY - height * 0.54f, cx + sway * 0.45f, baseY - height * 0.68f)
        cubicTo(cx + width * 0.28f, baseY - height * 0.42f, cx + width * 0.26f, baseY - height * 0.20f, cx + width * 0.24f, baseY)
        close()
    }
    drawPath(gold, color = Color(0xFFFFE042).copy(alpha = 0.96f * alpha))

    // Incandescent pale yellow-white core
    drawOval(
        color = Color(0xFFFFFBE0).copy(alpha = 0.95f * alpha),
        topLeft = Offset(cx - width * 0.17f, baseY - height * 0.34f),
        size = Size(width * 0.34f, height * 0.32f)
    )
}

private fun DrawScope.drawFireGrassPatch2D(cx: Float, cy: Float, r: Float, time: Float, fade: Float, dense: Boolean) {
    if (fade <= 0.01f || r <= 0.5f) return
    // Warm orange illumination pool across the ground under burning grass
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFB300).copy(alpha = 0.36f * fade), Color(0xFFFF3D00).copy(alpha = 0.24f * fade), Color.Transparent),
            center = Offset(cx, cy),
            radius = (r * 1.25f).coerceAtLeast(1f)
        ),
        radius = r * 1.25f,
        center = Offset(cx, cy)
    )

    // Back row of tall licking stylized flames
    val count = if (dense) 10 else 8
    for (i in 0 until count) {
        val a = (i.toFloat() / count) * (PI * 2f).toFloat() + sin(time * 0.8f + i) * 0.08f
        val dist = r * (0.42f + (i % 3) * 0.22f)
        val fx = cx + cos(a) * dist
        val fy = cy + sin(a) * dist * 0.72f
        val fh = (36f + 24f * abs(sin(time * 9.5f + i * 1.7f))) * fade
        val fw = (22f + (i % 3) * 7f) * fade
        drawUprightCelFlame(fx, fy, width = fw, height = fh, time = time + i * 0.7f, alpha = fade)
    }

    // Center blazing wall flame crest
    drawUprightCelFlame(cx - 12f, cy + 4f, width = 34f * fade, height = (60f + 16f * sin(time * 13f)) * fade, time = time * 1.2f, alpha = fade)
    drawUprightCelFlame(cx + 16f, cy + 10f, width = 28f * fade, height = (52f + 14f * cos(time * 11f)) * fade, time = time * 1.1f + 1f, alpha = fade)

    // Iconic dark charred grass blade silhouettes overlapping the flame base (signature depth from attached screenshots!)
    val grassDark = Color(0xFF281908).copy(alpha = 0.82f * fade)
    val grassEdge = Color(0xFF5A3109).copy(alpha = 0.65f * fade)
    val blades = if (dense) 16 else 12
    for (i in 0 until blades) {
        val bx = cx + sin(i * 2.3f) * r * 0.76f
        val by = cy + cos(i * 1.9f) * r * 0.42f + 8f
        val bh = (18f + (i % 4) * 7f) * fade
        val lean = sin(time * 5.2f + i * 1.3f) * 6f + (i % 2 * 2 - 1) * 5f
        val blade = Path().apply {
            moveTo(bx - 3.6f, by)
            quadraticTo(bx + lean * 0.4f, by - bh * 0.55f, bx + lean, by - bh)
            quadraticTo(bx + lean * 0.4f + 2f, by - bh * 0.5f, bx + 3.6f, by)
            close()
        }
        drawPath(blade, color = grassDark)
        drawLine(grassEdge, Offset(bx + 1f, by - 2f), Offset(bx + lean, by - bh), strokeWidth = 1.1f)
    }

    // Rising bright glowing ember sparks popping out of the fire
    for (s in 0 until 7) {
        val rise = ((time * 1.35f + s * 0.27f) % 1f)
        val sx = cx + sin(s * 3.1f + time * 2.6f) * r * 0.68f
        val sy = cy + 6f - rise * 78f * fade
        val sr = (3.4f + (s % 2) * 1.8f) * (1f - rise * 0.45f) * fade
        drawCircle(color = Color(0xFFFF6D00).copy(alpha = 0.65f * (1f - rise) * fade), radius = sr * 1.8f, center = Offset(sx, sy))
        drawCircle(color = Color(0xFFFFF6B0).copy(alpha = 0.96f * (1f - rise * 0.6f) * fade), radius = sr, center = Offset(sx, sy))
    }
}

internal fun DrawScope.drawFlameBreathCone2D(player: PlayerState, time: Float) {
    if (!player.isBreathingFire) return
    val angleDeg = Math.toDegrees(player.fireBreathAngle.toDouble()).toFloat()
    val ox = player.x
    val oy = player.y - 6f
    val grow = (player.fireBreathHoldSec / 2.6f).coerceIn(0f, 1f)
    val thickness = 1f + grow * 0.72f
    val range = player.fireBreathRange
    val halfSpread = kotlin.math.tan(player.fireBreathHalfAngleRad.toDouble()).toFloat() * range

    rotate(angleDeg, pivot = Offset(ox, oy)) {
        // 1. Wide warm ambient ground glow illuminating the widening cone area
        val glowCone = Path().apply {
            moveTo(ox + 10f, oy)
            lineTo(ox + range * 1.06f, oy - halfSpread * 1.18f)
            quadraticTo(ox + range * 1.18f, oy, ox + range * 1.06f, oy + halfSpread * 1.18f)
            close()
        }
        drawPath(
            glowCone,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFF9800).copy(alpha = 0.45f + grow * 0.14f), Color(0xFFFF3D00).copy(alpha = 0.28f + grow * 0.14f), Color.Transparent),
                startX = ox,
                endX = ox + range * 1.18f
            )
        )

        // 2. Outer roaring jagged crimson-orange flame jet cone
        val f1 = sin(time * 32f) * (14f * thickness)
        val f2 = cos(time * 28f + 1.2f) * (16f * thickness)
        val f3 = sin(time * 24f + 2.4f) * (18f * thickness)
        val outerCone = Path().apply {
            moveTo(ox + 18f, oy - 8f * thickness)
            lineTo(ox + range * 0.36f, oy - halfSpread * 0.46f + f1 * 0.4f)
            lineTo(ox + range * 0.62f, oy - halfSpread * 0.68f - f2 * 0.5f)
            lineTo(ox + range * 0.88f, oy - halfSpread * 0.92f + f3 * 0.5f)
            lineTo(ox + range * 1.04f + f1, oy - halfSpread * 0.35f)
            lineTo(ox + range * 0.94f - f2, oy)
            lineTo(ox + range * 1.06f + f3, oy + halfSpread * 0.36f)
            lineTo(ox + range * 0.86f, oy + halfSpread * 0.90f - f1 * 0.5f)
            lineTo(ox + range * 0.58f, oy + halfSpread * 0.64f + f2 * 0.5f)
            lineTo(ox + range * 0.34f, oy + halfSpread * 0.44f - f3 * 0.4f)
            lineTo(ox + 18f, oy + 8f * thickness)
            close()
        }
        drawPath(
            outerCone,
            brush = Brush.horizontalGradient(
                listOf(Color(0xFFFFD633), Color(0xFFFF6D00), Color(0xFFE62B00).copy(alpha = 0.88f), Color(0xFFBF1600).copy(alpha = 0.15f)),
                startX = ox + 18f,
                endX = ox + range * 1.08f
            )
        )

        // 3. Mid blazing amber-gold flame tongues streaming outward
        val midCone = Path().apply {
            moveTo(ox + 20f, oy - 5f * thickness)
            lineTo(ox + range * 0.42f, oy - halfSpread * 0.34f - f2 * 0.35f)
            lineTo(ox + range * 0.78f + f1 * 0.7f, oy - halfSpread * 0.52f)
            lineTo(ox + range * 0.88f + f3 * 0.6f, oy)
            lineTo(ox + range * 0.76f - f2 * 0.7f, oy + halfSpread * 0.50f)
            lineTo(ox + range * 0.40f, oy + halfSpread * 0.34f + f1 * 0.35f)
            lineTo(ox + 20f, oy + 5f * thickness)
            close()
        }
        drawPath(
            midCone,
            brush = Brush.horizontalGradient(
                listOf(Color(0xFFFFFBE0), Color(0xFFFFDD3A), Color(0xFFFF8C00).copy(alpha = 0.88f), Color.Transparent),
                startX = ox + 20f,
                endX = ox + range * 0.92f
            )
        )

        // 4. White-hot roaring core nozzle jet growing thicker over hold time
        val nozzleH = 44f * thickness
        drawOval(
            brush = Brush.horizontalGradient(
                listOf(Color.White, Color(0xFFFFF6A8), Color(0xFFFFB300).copy(alpha = 0f)),
                startX = ox + 16f,
                endX = ox + range * (0.50f + grow * 0.10f)
            ),
            topLeft = Offset(ox + 16f, oy - nozzleH * 0.5f),
            size = Size(range * 0.44f, nozzleH)
        )

        // 5. Flying stylized licking flame tongues & hot glowing spark streaks growing denser & larger
        val puffCount = 8 + (grow * 6f).toInt()
        for (i in 0 until puffCount) {
            val flow = ((time * 3.8f + i * (1f / puffCount)) % 1f)
            val px = ox + 28f + flow * (range * 0.92f)
            val lane = ((i % 5) - 2) * 0.24f
            val py = oy + lane * flow * halfSpread * 1.65f + sin(time * 24f + i * 1.9f) * (9f * thickness)
            val pr = (13f + flow * (18f + grow * 14f)) * thickness * (1f - flow * 0.45f)
            drawCircle(color = Color(0xFFFF5E00).copy(alpha = 0.78f * (1f - flow * 0.65f)), radius = pr, center = Offset(px, py))
            drawCircle(color = Color(0xFFFFE566).copy(alpha = 0.88f * (1f - flow * 0.72f)), radius = pr * 0.56f, center = Offset(px, py))
            drawCircle(color = Color(0xFFFFFDE6).copy(alpha = 0.90f * (1f - flow * 0.82f)), radius = pr * 0.26f, center = Offset(px, py))
        }
        val streakCount = 10 + (grow * 6f).toInt()
        for (s in 0 until streakCount) {
            val flow = ((time * 4.5f + s * 0.19f) % 1f)
            val sx = ox + 24f + flow * range
            val sy = oy + sin(s * 2.7f) * flow * halfSpread * 0.96f
            drawLine(
                color = Color(0xFFFFF4A8).copy(alpha = 0.92f * (1f - flow)),
                start = Offset(sx - (12f + grow * 8f), sy),
                end = Offset(sx + 6f, sy),
                strokeWidth = (3.2f + grow * 1.4f) * (1f - flow * 0.4f),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawVeinedLeaf(x: Float, y: Float, angleRad: Float, size: Float) {
    withTransform({ rotate(Math.toDegrees(angleRad.toDouble()).toFloat(), pivot = Offset(x, y)) }) {
        val leaf = Path().apply {
            moveTo(x, y)
            cubicTo(x + size * 0.3f, y - size * 0.58f, x + size * 0.95f, y - size * 0.42f, x + size, y)
            cubicTo(x + size * 0.95f, y + size * 0.42f, x + size * 0.3f, y + size * 0.58f, x, y)
            close()
        }
        drawPath(leaf, color = LeafMid)
        drawLine(LeafDark, Offset(x + 2f, y), Offset(x + size * 0.88f, y), strokeWidth = 1.8f)
        drawLine(VineLight.copy(alpha = 0.75f), Offset(x + size * 0.35f, y - 1f), Offset(x + size * 0.58f, y - size * 0.22f), strokeWidth = 1.3f)
        drawPath(leaf, color = VineOutline, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawBraidedVineRing(
    cx: Float,
    cy: Float,
    r: Float,
    time: Float,
    fade: Float,
    leafCount: Int,
    charred: Boolean = false
) {
    // Intertwined Mokuton hardwood + gnarled olive root wreath with golden-ochre spiraling grain!
    val steps = 30
    val p1 = Path()
    val p2 = Path()
    for (i in 0..steps) {
        val a = (i.toFloat() / steps) * (PI * 2f).toFloat()
        val wave = sin(a * 5f + time * 2.4f) * (8.5f + r * 0.02f)
        val r1 = r + wave
        val r2 = r - wave
        val x1 = cx + cos(a) * r1; val y1 = cy + sin(a) * r1
        val x2 = cx + cos(a) * r2; val y2 = cy + sin(a) * r2
        if (i == 0) { p1.moveTo(x1, y1); p2.moveTo(x2, y2) } else { p1.lineTo(x1, y1); p2.lineTo(x2, y2) }
    }
    p1.close(); p2.close()

    // Back gnarled slate-olive root ring
    drawPath(p2, color = (if (charred) FireDark else RootInk).copy(alpha = 0.92f * fade), style = Stroke(width = 14f))
    drawPath(p2, color = (if (charred) Color(0xFF4F2014) else RootMid).copy(alpha = 0.95f * fade), style = Stroke(width = 9f))
    drawPath(p2, color = (if (charred) FireOuter else RootHighlight).copy(alpha = 0.72f * fade), style = Stroke(width = 2.6f))

    // Front spiraling chestnut-and-gold hardwood trunk ring
    drawPath(p1, color = (if (charred) Color(0xFF2B0A04) else BarkInk).copy(alpha = 0.95f * fade), style = Stroke(width = 15f))
    drawPath(p1, color = (if (charred) Color(0xFF7A2810) else BarkMid).copy(alpha = 0.96f * fade), style = Stroke(width = 9.8f))
    drawPath(p1, color = (if (charred) FireGold else BarkHighlight).copy(alpha = 0.92f * fade), style = Stroke(width = 3.2f))

    // Dappled foliage clusters & curling gnarled offshoots framing the hardwood ring
    for (i in 0 until leafCount) {
        val a = (i.toFloat() / leafCount) * (PI * 2f).toFloat() + sin(time * 1.8f + i) * 0.06f
        val lx = cx + cos(a) * (r + 5f)
        val ly = cy + sin(a) * (r + 5f)
        if (charred) {
            if (i % 2 == 0) drawCircle(color = FireOuter.copy(alpha = 0.78f * fade), radius = 6f * fade, center = Offset(lx, ly))
        } else if (i % 2 == 0) {
            drawDappledFoliageCluster(lx, ly, scale = 0.42f * fade, time = time + i, fade = fade)
        } else {
            // Small budding coral lotus node
            drawMokutonLotus(lx, ly, size = 10f * fade, openProgress = 0.75f, time = time + i, fade = fade)
        }
    }
}

// ── Mokuton (Mộc Độn) Hand-Crafted Anime Primitives ──────────────────────────

private fun DrawScope.drawSpiralingHardwoodCurve(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    baseWidth: Float,
    tipWidth: Float,
    fade: Float,
    charred: Boolean = false
) {
    // Draw segmented tapering cubic bezier so hardwood trunk tapers organically from thick root to tip
    val segs = 12
    var prev = p0
    val outCol = (if (charred) Color(0xFF280A04) else BarkInk).copy(alpha = 0.96f * fade)
    val shadowCol = (if (charred) Color(0xFF5A1D0D) else BarkShadow).copy(alpha = 0.96f * fade)
    val midCol = (if (charred) Color(0xFF8C3214) else BarkMid).copy(alpha = 0.96f * fade)
    val specCol = (if (charred) FireGold else BarkHighlight).copy(alpha = 0.90f * fade)

    for (i in 1..segs) {
        val t = i.toFloat() / segs
        val u = 1f - t
        val next = Offset(
            u * u * u * p0.x + 3f * u * u * t * p1.x + 3f * u * t * t * p2.x + t * t * t * p3.x,
            u * u * u * p0.y + 3f * u * u * t * p1.y + 3f * u * t * t * p2.y + t * t * t * p3.y
        )
        val w = baseWidth + (tipWidth - baseWidth) * t
        drawLine(outCol, prev, next, strokeWidth = w + 5.5f, cap = StrokeCap.Round)
        drawLine(shadowCol, prev, next, strokeWidth = w + 1.0f, cap = StrokeCap.Round)
        // Spiral grain highlight shifting across the trunk width
        val dx = next.x - prev.x
        val dy = next.y - prev.y
        val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val twist = sin(t * 9.5f) * (w * 0.24f)
        drawLine(midCol, prev + Offset(nx * twist * 0.4f, ny * twist * 0.4f), next + Offset(nx * twist * 0.4f, ny * twist * 0.4f), strokeWidth = w * 0.72f, cap = StrokeCap.Round)
        drawLine(specCol, prev + Offset(nx * twist, ny * twist), next + Offset(nx * twist, ny * twist), strokeWidth = (w * 0.26f).coerceAtLeast(2.0f), cap = StrokeCap.Round)
        prev = next
    }
}

private fun DrawScope.drawGnarledForestRoot(
    cx: Float,
    cy: Float,
    angleRad: Float,
    length: Float,
    thickness: Float,
    time: Float,
    fade: Float,
    charred: Boolean = false
) {
    val dirX = cos(angleRad)
    val dirY = sin(angleRad)
    val perpX = -dirY
    val perpY = dirX
    val sway = sin(time * 4f + angleRad * 3f) * 6f

    val p0 = Offset(cx, cy)
    val p1 = Offset(cx + dirX * length * 0.36f + perpX * (14f + sway), cy + dirY * length * 0.36f + perpY * (14f + sway))
    val p2 = Offset(cx + dirX * length * 0.70f - perpX * 12f, cy + dirY * length * 0.70f - perpY * 12f)
    val p3 = Offset(cx + dirX * length, cy + dirY * length)

    val mainPath = Path().apply {
        moveTo(p0.x, p0.y)
        cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
    }
    val ink = (if (charred) FireDark else RootInk).copy(alpha = 0.94f * fade)
    val body = (if (charred) Color(0xFF5A2012) else RootMid).copy(alpha = 0.95f * fade)
    val hi = (if (charred) FireOuter else RootHighlight).copy(alpha = 0.78f * fade)

    drawPath(mainPath, color = ink, style = Stroke(width = thickness + 4.5f, cap = StrokeCap.Round))
    drawPath(mainPath, color = body, style = Stroke(width = thickness, cap = StrokeCap.Round))
    drawPath(mainPath, color = hi, style = Stroke(width = (thickness * 0.28f).coerceAtLeast(1.8f), cap = StrokeCap.Round))

    // Forked claw sub-branch curling off near the root tip (Deep Forest Emergence!)
    val forkStart = p2
    val forkAngle = angleRad + (if (sin(angleRad * 5f) >= 0f) 0.58f else -0.58f)
    val forkEnd = Offset(forkStart.x + cos(forkAngle) * length * 0.34f, forkStart.y + sin(forkAngle) * length * 0.34f)
    drawLine(ink, forkStart, forkEnd, strokeWidth = thickness * 0.58f + 3f, cap = StrokeCap.Round)
    drawLine(body, forkStart, forkEnd, strokeWidth = thickness * 0.52f, cap = StrokeCap.Round)
}

private fun DrawScope.drawMokutonLotus(
    cx: Float,
    cy: Float,
    size: Float,
    openProgress: Float,
    time: Float,
    fade: Float,
    blazing: Boolean = false
) {
    val sway = sin(time * 3.2f) * 3f
    val spread = 0.45f + openProgress.coerceIn(0f, 1f) * 0.55f
    val outerCol = (if (blazing) Color(0xFF9C250B) else LotusOuter).copy(alpha = 0.94f * fade)
    val midCol = (if (blazing) FireOuter else LotusMid).copy(alpha = 0.96f * fade)
    val tipCol = (if (blazing) FireGold else LotusTip).copy(alpha = 0.96f * fade)
    val coreCol = (if (blazing) FireCore else LotusCore).copy(alpha = 0.95f * fade)

    // Soft toxic golden-chartreuse glow underneath the blossom
    drawCircle(
        brush = Brush.radialGradient(
            listOf((if (blazing) FireGold else PollenMist).copy(alpha = 0.45f * fade), Color.Transparent),
            center = Offset(cx, cy - size * 0.1f),
            radius = size * 1.45f
        ),
        radius = size * 1.45f,
        center = Offset(cx, cy - size * 0.1f)
    )

    // Outer dusty-coral pointed petals (Deep Forest Bloom right panel!)
    for (i in -2..2) {
        val deg = i * 28f * spread + sway
        rotate(deg, pivot = Offset(cx, cy + size * 0.25f)) {
            val petal = Path().apply {
                moveTo(cx, cy + size * 0.25f)
                cubicTo(cx - size * 0.42f, cy - size * 0.20f, cx - size * 0.30f, cy - size * 0.85f, cx, cy - size * 1.05f)
                cubicTo(cx + size * 0.30f, cy - size * 0.85f, cx + size * 0.42f, cy - size * 0.20f, cx, cy + size * 0.25f)
                close()
            }
            drawPath(petal, color = if (i % 2 == 0) midCol else outerCol)
            drawPath(petal, color = BarkInk.copy(alpha = 0.72f * fade), style = Stroke(width = 1.6f, join = StrokeJoin.Round))
        }
    }

    // Inner bright peach-cream petals curving inward around the golden core
    for (i in -1..1) {
        val deg = i * 20f * spread - sway * 0.5f
        rotate(deg, pivot = Offset(cx, cy + size * 0.22f)) {
            val innerPetal = Path().apply {
                moveTo(cx, cy + size * 0.22f)
                cubicTo(cx - size * 0.28f, cy - size * 0.15f, cx - size * 0.20f, cy - size * 0.62f, cx, cy - size * 0.78f)
                cubicTo(cx + size * 0.20f, cy - size * 0.62f, cx + size * 0.28f, cy - size * 0.15f, cx, cy + size * 0.22f)
                close()
            }
            drawPath(innerPetal, color = tipCol)
            drawPath(innerPetal, color = outerCol.copy(alpha = 0.6f * fade), style = Stroke(width = 1.2f))
        }
    }

    // Glowing golden pollen stamen core
    drawCircle(color = coreCol, radius = size * 0.22f, center = Offset(cx, cy + size * 0.05f))
}

private fun DrawScope.drawDappledFoliageCluster(
    cx: Float,
    cy: Float,
    scale: Float,
    time: Float,
    fade: Float
) {
    // Crisp glowing emerald/chartreuse dappled leaf tufts framing Mokuton trunks (Yamato ref!)
    val rustle = sin(time * 3.8f + cx * 0.02f) * 2.2f * scale
    val puffs = listOf(
        Offset(-14f, 4f) to 13f,
        Offset(14f, 6f) to 12f,
        Offset(0f, -8f) to 15f,
        Offset(-8f, -12f) to 11f,
        Offset(10f, -10f) to 10f
    )
    // Back deep-emerald silhouette
    for ((off, rad) in puffs) {
        drawCircle(
            color = FoliageDark.copy(alpha = 0.90f * fade),
            radius = (rad + 2.5f) * scale,
            center = Offset(cx + off.x * scale + rustle * 0.5f, cy + off.y * scale)
        )
    }
    // Mid bright green leaves
    for ((off, rad) in puffs) {
        drawCircle(
            color = FoliageMid.copy(alpha = 0.94f * fade),
            radius = rad * scale,
            center = Offset(cx + off.x * scale + rustle, cy + off.y * scale - 1.2f * scale)
        )
    }
    // Sunlit chartreuse specular flecks echoing the luminous leaves in Image 2
    drawCircle(color = FoliageBright.copy(alpha = 0.92f * fade), radius = 7.2f * scale, center = Offset(cx - 5f * scale + rustle, cy - 10f * scale))
    drawCircle(color = FoliageBright.copy(alpha = 0.90f * fade), radius = 6.2f * scale, center = Offset(cx + 8f * scale + rustle, cy - 6f * scale))
    drawCircle(color = FoliageSpec.copy(alpha = 0.85f * fade), radius = 3.6f * scale, center = Offset(cx - 4f * scale + rustle, cy - 13f * scale))
}

private fun DrawScope.drawPollenMistCloud(
    cx: Float,
    cy: Float,
    radius: Float,
    time: Float,
    fade: Float,
    count: Int
) {
    for (i in 0 until count) {
        val a = time * 0.65f + i * (PI.toFloat() * 2f / count.coerceAtLeast(1))
        val dist = radius * (0.28f + (i % 3) * 0.22f)
        val px = cx + cos(a) * dist
        val py = cy + sin(a) * dist * 0.62f - abs(sin(time * 1.4f + i)) * 18f
        val pr = (16f + (i % 3) * 8f) * (0.65f + 0.35f * fade)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(PollenMist.copy(alpha = 0.32f * fade), PollenGlow.copy(alpha = 0.16f * fade), Color.Transparent),
                center = Offset(px, py),
                radius = pr * 1.35f
            ),
            radius = pr * 1.35f,
            center = Offset(px, py)
        )
        // Tiny glowing pollen mote floating upward
        val moteY = py - ((time * 28f + i * 19f) % 40f)
        drawCircle(color = LotusCore.copy(alpha = 0.72f * fade), radius = 2.6f, center = Offset(px + sin(time * 3f + i) * 6f, moteY))
    }
}

private fun DrawScope.drawWindVortexRings(cx: Float, cy: Float, r: Float, time: Float, fade: Float, accent: Color) {
    // Layered wispy concentric wind swirls with silky white specular arcs (Wind swirls ref!)
    for (layer in 0..2) {
        val lr = r * (0.42f + layer * 0.27f)
        val rotDeg = (if (layer % 2 == 0) 1f else -1f) * time * (160f + layer * 45f)
        rotate(degrees = rotDeg, pivot = Offset(cx, cy)) {
            val rect = Size(lr * 2f, lr * 1.48f)
            val tl = Offset(cx - lr, cy - lr * 0.74f)
            drawArc(WindMist.copy(alpha = 0.36f * fade), 0f, 240f, false, tl, rect, style = Stroke(width = 14f * fade, cap = StrokeCap.Round))
            drawArc(accent.copy(alpha = 0.65f * fade), 20f, 200f, false, tl, rect, style = Stroke(width = 6.5f * fade, cap = StrokeCap.Round))
            drawArc(Color.White.copy(alpha = 0.92f * fade), 40f, 145f, false, tl, rect, style = Stroke(width = 3.0f * fade, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawGiantWaterWaveBurst(cx: Float, cy: Float, angleRad: Float, r: Float, progress: Float, fade: Float) {
    rotate(Math.toDegrees(angleRad.toDouble()).toFloat(), pivot = Offset(cx, cy)) {
        val shift = r * 0.3f * progress
        val w = r * 1.15f
        val h = r * 0.92f
        val bx = cx - w * 0.35f + shift
        val by = cy + h * 0.35f

        val wave = Path().apply {
            moveTo(bx - w * 0.6f, by)
            quadraticTo(bx - w * 0.05f, by - h * 0.2f, bx + w * 0.1f, by - h * 0.78f)
            cubicTo(bx + w * 0.3f, by - h * 1.25f, bx + w * 0.98f, by - h * 1.12f, bx + w * 0.88f, by - h * 0.42f)
            cubicTo(bx + w * 0.8f, by - h * 0.05f, bx + w * 0.35f, by - h * 0.32f, bx + w * 0.38f, by)
            close()
        }
        drawPath(wave, color = WaterDeep.copy(alpha = 0.92f * fade))
        drawPath(wave, color = WaterOutline.copy(alpha = 0.95f * fade), style = Stroke(width = 5.5f, join = StrokeJoin.Round))

        // Mid turquoise band
        val teal = Path().apply {
            moveTo(bx - w * 0.35f, by - 4f)
            quadraticTo(bx + w * 0.1f, by - h * 0.32f, bx + w * 0.24f, by - h * 0.72f)
            cubicTo(bx + w * 0.4f, by - h * 1.0f, bx + w * 0.8f, by - h * 0.92f, bx + w * 0.72f, by - h * 0.48f)
            quadraticTo(bx + w * 0.26f, by - h * 0.18f, bx - w * 0.35f, by - 4f)
            close()
        }
        drawPath(teal, color = WaterTeal.copy(alpha = 0.92f * fade))

        // White foamy crest cap
        val foam = Path().apply {
            moveTo(bx + w * 0.14f, by - h * 0.76f)
            cubicTo(bx + w * 0.34f, by - h * 1.22f, bx + w * 0.98f, by - h * 1.10f, bx + w * 0.92f, by - h * 0.46f)
            quadraticTo(bx + w * 0.72f, by - h * 0.28f, bx + w * 0.56f, by - h * 0.58f)
            quadraticTo(bx + w * 0.36f, by - h * 0.90f, bx + w * 0.14f, by - h * 0.76f)
            close()
        }
        drawPath(foam, color = WaterFoam.copy(alpha = fade))
        drawPath(foam, color = WaterOutline.copy(alpha = 0.9f * fade), style = Stroke(width = 3.0f, join = StrokeJoin.Round))

        // Charming tiny pixel fish leaping inside the wave curl (direct tribute to user's wave ref!)
        val fx = bx + w * 0.26f
        val fy = by - h * 0.38f - sin(progress * PI.toFloat()) * 14f
        val fish = Path().apply {
            moveTo(fx + 9f, fy)
            quadraticTo(fx + 1f, fy - 6f, fx - 6f, fy)
            lineTo(fx - 12f, fy - 5f)
            lineTo(fx - 12f, fy + 5f)
            lineTo(fx - 6f, fy)
            quadraticTo(fx + 1f, fy + 6f, fx + 9f, fy)
            close()
        }
        drawPath(fish, color = WaterTeal.copy(alpha = fade))
        drawPath(fish, color = WaterOutline.copy(alpha = 0.9f * fade), style = Stroke(width = 1.8f))

        // Outlined splash droplets
        for (i in 0 until 5) {
            val dx = bx + w * (0.78f + i * 0.08f) + progress * 16f
            val dy = by - h * (0.3f + (i % 3) * 0.26f)
            drawCircle(color = WaterFoam.copy(alpha = fade), radius = (6f - i * 0.6f) * fade, center = Offset(dx, dy))
            drawCircle(color = WaterOutline.copy(alpha = 0.9f * fade), radius = (6f - i * 0.6f) * fade, center = Offset(dx, dy), style = Stroke(width = 2f))
        }
    }
}

private fun DrawScope.drawEarthSpikesBurst(cx: Float, cy: Float, r: Float, progress: Float, fade: Float, magma: Boolean) {
    val rise = sin((progress * 1.1f).coerceAtMost(1f) * PI.toFloat() * 0.85f).coerceIn(0.2f, 1f)
    // Cracked rubble base ellipse
    drawOval(
        color = RockOutline.copy(alpha = 0.78f * fade),
        topLeft = Offset(cx - r * 0.92f, cy - r * 0.14f),
        size = Size(r * 1.84f, r * 0.34f)
    )
    val spikes = listOf(-0.68f to 0.62f, -0.42f to 0.92f, -0.14f to 1.18f, 0.16f to 1.05f, 0.44f to 0.86f, 0.68f to 0.58f)
    spikes.forEachIndexed { idx, (xFrac, hMult) ->
        val sx = cx + r * xFrac
        val baseW = r * 0.18f
        val h = r * 0.78f * hMult * rise
        val tilt = (idx - 2.5f) * 8f
        val spike = Path().apply {
            moveTo(sx - baseW, cy + 8f)
            lineTo(sx + tilt, cy - h)
            lineTo(sx + baseW, cy + 8f)
            close()
        }
        val litSide = Path().apply {
            moveTo(sx, cy + 8f)
            lineTo(sx + tilt, cy - h)
            lineTo(sx + baseW, cy + 8f)
            close()
        }
        drawPath(spike, color = RockDark.copy(alpha = fade))
        drawPath(litSide, color = (if (magma) Color(0xFF9E3A24) else RockLight).copy(alpha = fade))
        drawPath(spike, color = RockOutline.copy(alpha = fade), style = Stroke(width = 3.2f, join = StrokeJoin.Round))
        if (magma) {
            drawLine(LavaOrange.copy(alpha = fade), Offset(sx + tilt * 0.5f, cy - h * 0.55f), Offset(sx, cy), strokeWidth = 2.6f)
            drawLine(LavaYellow.copy(alpha = fade), Offset(sx + tilt * 0.7f, cy - h * 0.72f), Offset(sx + tilt * 0.2f, cy - h * 0.2f), strokeWidth = 1.6f)
        }
    }
}

private fun DrawScope.drawEarthSpikesArc(cx: Float, cy: Float, r: Float, count: Int, time: Float, fade: Float, magma: Boolean) {
    for (i in 0 until count) {
        val a = (i.toFloat() / count) * (PI * 2f).toFloat()
        val sx = cx + cos(a) * r
        val sy = cy + sin(a) * r
        val h = (26f + 8f * abs(sin(time * 2f + i))) * fade
        val spike = Path().apply {
            moveTo(sx - 9f, sy + 4f)
            lineTo(sx + cos(a) * 4f, sy - h)
            lineTo(sx + 9f, sy + 4f)
            close()
        }
        drawPath(spike, color = RockDark.copy(alpha = 0.85f * fade))
        drawPath(
            Path().apply {
                moveTo(sx, sy + 4f); lineTo(sx + cos(a) * 4f, sy - h); lineTo(sx + 9f, sy + 4f); close()
            },
            color = (if (magma) LavaRed else RockLight).copy(alpha = 0.88f * fade)
        )
        drawPath(spike, color = RockOutline.copy(alpha = 0.9f * fade), style = Stroke(width = 2.2f))
    }
}

private fun DrawScope.drawVerticalPillar(cx: Float, baseY: Float, width: Float, height: Float, isLava: Boolean, fade: Float, time: Float) {
    // Ground rubble / blazing radial impact flare spikes at base (Earth ref!)
    val flareCount = 8
    for (i in 0 until flareCount) {
        val a = -PI.toFloat() + (i.toFloat() / (flareCount - 1)) * PI.toFloat()
        val len = width * (1.25f + 0.35f * sin(time * 16f + i * 2f))
        drawLine(
            color = (if (isLava) LavaOrange else Color.White).copy(alpha = 0.88f * fade),
            start = Offset(cx, baseY),
            end = Offset(cx + cos(a) * len, baseY + sin(a) * len * 0.55f),
            strokeWidth = 6f * fade,
            cap = StrokeCap.Round
        )
    }
    val outerCol = if (isLava) LavaRed else RockMid
    val midCol = if (isLava) LavaOrange else RockLight
    val coreCol = if (isLava) LavaYellow else Color.White

    val outer = Path().apply {
        moveTo(cx - width * 0.62f, baseY)
        lineTo(cx - width * 0.24f, baseY - height)
        lineTo(cx + width * 0.24f, baseY - height)
        lineTo(cx + width * 0.62f, baseY)
        close()
    }
    drawPath(outer, color = outerCol.copy(alpha = 0.88f * fade))
    drawPath(
        Path().apply {
            moveTo(cx - width * 0.38f, baseY)
            lineTo(cx - width * 0.14f, baseY - height * 0.94f)
            lineTo(cx + width * 0.14f, baseY - height * 0.94f)
            lineTo(cx + width * 0.38f, baseY)
            close()
        },
        color = midCol.copy(alpha = 0.92f * fade)
    )
    drawRect(
        color = coreCol.copy(alpha = 0.92f * fade),
        topLeft = Offset(cx - width * 0.15f, baseY - height * 0.85f),
        size = Size(width * 0.30f, height * 0.85f)
    )
    drawOval(color = coreCol.copy(alpha = fade), topLeft = Offset(cx - width * 0.55f, baseY - 12f), size = Size(width * 1.1f, 22f))
}

private fun DrawScope.drawCracklingOrb(cx: Float, cy: Float, r: Float, accent: Color, time: Float, fade: Float) {
    // Cracked dark rock core + two perpendicular white orbital rings + cyan electric arcs (Earth ref center!)
    drawCircle(
        brush = Brush.radialGradient(listOf(EarthArcCyan.copy(alpha = 0.45f * fade), accent.copy(alpha = 0.25f * fade), Color.Transparent), center = Offset(cx, cy), radius = r * 2.1f),
        radius = r * 2.1f, center = Offset(cx, cy)
    )
    drawFacetedBoulder(cx, cy, r * 0.72f, time * 1.2f, magma = false)
    // Two tilted crisp white orbital rings
    for (ring in 0..1) {
        rotate(degrees = (ring * 90f) + time * 85f, pivot = Offset(cx, cy)) {
            drawOval(
                color = Color.White.copy(alpha = 0.92f * fade),
                topLeft = Offset(cx - r * 1.45f, cy - r * 0.46f),
                size = Size(r * 2.9f, r * 0.92f),
                style = Stroke(width = 3.2f)
            )
        }
    }
    // Crackling cyan plasma sparks around the orb
    for (i in 0 until 4) {
        val a1 = time * 5f + i * 1.57f
        val a2 = a1 + 0.9f
        val x1 = cx + cos(a1) * r * 0.9f; val y1 = cy + sin(a1) * r * 0.9f
        val xm = cx + cos((a1 + a2) * 0.5f) * r * 1.45f; val ym = cy + sin((a1 + a2) * 0.5f) * r * 1.45f
        val x2 = cx + cos(a2) * r * 0.9f; val y2 = cy + sin(a2) * r * 0.9f
        drawLine(EarthArcCyan.copy(alpha = fade), Offset(x1, y1), Offset(xm, ym), strokeWidth = 3.2f, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = fade), Offset(xm, ym), Offset(x2, y2), strokeWidth = 2.0f, cap = StrokeCap.Round)
    }
}

private fun inferElementsFromName(name: String): Set<ElementType> = buildSet {
    if (name.contains("Lửa") || name.contains("Hỏa") || name.contains("Nham") || name.contains("Than") || name.contains("Tro") || name.contains("Suối Lửa") || name.contains("Hơi Nước")) add(ElementType.HOA)
    if (name.contains("Nước") || name.contains("Thủy") || name.contains("Lụt") || name.contains("Bão") || name.contains("Bùn") || name.contains("Đầm Lầy") || name.contains("Hơi Nước") || name.contains("Chưng") || name.contains("Suối Lửa")) add(ElementType.THUY)
    if (name.contains("Phong") || name.contains("Bão") || name.contains("Sa") || name.contains("Lốc") || name.contains("Tro") || name.contains("Lôi")) add(ElementType.KIM)
    if (name.contains("Gai") || name.contains("Lâm") || name.contains("Diệp") || name.contains("Rễ") || name.contains("Đầm Lầy")) add(ElementType.MOC)
    if (name.contains("Sa") || name.contains("Bùn") || name.contains("Nham") || name.contains("Tro") || name.contains("Đầm Lầy") || name.contains("Than") || name.contains("Suối Lửa")) add(ElementType.THO)
    if (name.contains("Lôi") || name.contains("Điện") || name.contains("Quá Tải")) add(ElementType.LOI)
}

// ── 6. Traveling Suction Tornado (Phong Long Quyển) ──────────────────────────

internal fun DrawScope.drawTornadoVortex2D(t: TornadoEntity, time: Float) {
    val spawnScale = (t.age / 0.22f).coerceIn(0f, 1f)
    val endFade = (t.life / 0.35f).coerceIn(0f, 1f)
    val fade = minOf(spawnScale, endFade)
    if (fade <= 0.01f) return
    val cx = t.x
    val cy = t.y
    val sz = t.visualScale
    val isFire = t.isFireSwirl
    val isWater = t.isWaterSwirl
    val isBolt = t.isLightningSwirl
    val isMeteor = t.isMeteorSwirl
    val isEvolved = isFire || isWater || isBolt || isMeteor
    val spin = time * (if (isEvolved) 13.8f else 11.5f) + t.id * 1.7f
    val leanSign = if (t.vx >= 0f) 1f else -1f
    val baseTiltX = (t.vx * 0.14f).coerceIn(-38f, 38f) + sin(time * 9f + t.id) * 9f * sz

    val absCol = t.absorbedElement?.color
    val coreAqua = when {
        isFire -> Color(0xFFFF5900)
        isWater -> Color(0xFF0284C7)
        isBolt -> Color(0xFFA855F7)
        isMeteor -> Color(0xFFD97706)
        absCol != null -> lerp(Color(0xFF00E5FF), absCol, 0.45f)
        else -> Color(0xFF00E5FF)
    }
    val mintTop = when {
        isFire -> Color(0xFFFFCE26)
        isWater -> Color(0xFF7CEEFF)
        isBolt -> Color(0xFF67E8F9)
        isMeteor -> Color(0xFFFF9A2E)
        absCol != null -> lerp(Color(0xFF4EFFC6), absCol, 0.38f)
        else -> Color(0xFF4EFFC6)
    }
    val deepCyan = when {
        isFire -> Color(0xFFC41804)
        isWater -> Color(0xFF0C4A6E)
        isBolt -> Color(0xFF4C1D95)
        isMeteor -> Color(0xFF5C280E)
        absCol != null -> lerp(Color(0xFF0088CC), absCol, 0.50f)
        else -> Color(0xFF0088CC)
    }
    val whiteGlow = when {
        isFire -> Color(0xFFFFFCE0)
        isWater -> Color(0xFFEBFBFF)
        isBolt -> Color(0xFFF3E8FF)
        isMeteor -> Color(0xFFFFF0C8)
        else -> Color(0xFFEFFFFF)
    }

    // 1. Ground suction pull-radius indicator & inward curved wind/fire streamlines
    val pullR = (t.pullRadius * (0.85f + 0.15f * spawnScale)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(coreAqua.copy(alpha = (if (isFire) 0.36f else 0.26f) * fade), coreAqua.copy(alpha = 0.08f * fade), Color.Transparent),
            center = Offset(cx, cy),
            radius = pullR
        ),
        radius = pullR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = mintTop.copy(alpha = (if (isFire) 0.58f else 0.36f) * fade),
        radius = pullR,
        center = Offset(cx, cy),
        style = Stroke(width = if (isFire) 3.4f else 2.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 18f), phase = -time * 140f))
    )
    for (i in 0 until 4) {
        val a = spin * 0.7f + i * (PI.toFloat() * 0.5f)
        val rStart = pullR * 0.90f
        val rMid = pullR * 0.56f
        val rEnd = t.radius * 0.42f
        val pullPath = Path().apply {
            moveTo(cx + cos(a) * rStart, cy + sin(a) * rStart)
            quadraticTo(
                cx + cos(a + 0.58f) * rMid,
                cy + sin(a + 0.58f) * rMid,
                cx + cos(a + 1.05f) * rEnd,
                cy + sin(a + 1.05f) * rEnd
            )
        }
        drawPath(pullPath, color = whiteGlow.copy(alpha = 0.48f * fade), style = Stroke(width = if (isFire) 4.0f else 3.0f, cap = StrokeCap.Round))
    }

    // 2. Towering ambient glow rising behind the funnel
    val funnelH = (268f * sz * (0.55f + 0.45f * spawnScale)).coerceAtLeast(2f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(coreAqua.copy(alpha = (if (isFire) 0.46f else 0.34f) * fade), deepCyan.copy(alpha = 0.20f * fade), Color.Transparent),
            center = Offset(cx + baseTiltX * 0.45f, cy - funnelH * 0.44f),
            radius = (funnelH * 0.68f).coerceAtLeast(1f)
        ),
        topLeft = Offset(cx + baseTiltX * 0.45f - 118f * sz, cy - funnelH * 0.98f),
        size = Size(236f * sz, funnelH * 1.08f)
    )

    // 3. Swirling base clouds & signature ground rings for each evolved tornado!
    val dustLight = when {
        isFire -> Color(0xFFFF7A26)
        isWater -> Color(0xFFB3EEFF)
        isBolt -> Color(0xFFC4B5FD)
        isMeteor -> Color(0xFFB45309)
        else -> Color(0xFFB3947C)
    }
    val dustMid = when {
        isFire -> Color(0xFF7A2D1B)
        isWater -> Color(0xFF0EA5E9)
        isBolt -> Color(0xFF6D28D9)
        isMeteor -> Color(0xFF78350F)
        else -> Color(0xFF8C6C54)
    }
    val dustDark = when {
        isFire -> Color(0xFF3E180F)
        isWater -> Color(0xFF075985)
        isBolt -> Color(0xFF2E1065)
        isMeteor -> Color(0xFF2B1207)
        else -> Color(0xFF5D4636)
    }
    for (i in 0 until 7) {
        val ang = spin * 0.55f + i * (PI.toFloat() * 2f / 7f)
        val dist = (34f + (i % 3) * 28f) * sz
        val puffX = cx + cos(ang) * dist * 1.25f
        val puffY = cy + sin(ang) * dist * 0.34f + 4f
        val puffR = ((20f + (i % 3) * 8f) * sz * fade).coerceAtLeast(1f)
        drawCircle(color = dustDark.copy(alpha = 0.42f * fade), radius = puffR * 1.08f, center = Offset(puffX, puffY + 3f))
        drawCircle(color = (if (i % 2 == 0) dustLight else dustMid).copy(alpha = (if (isEvolved) 0.58f else 0.64f) * fade), radius = puffR, center = Offset(puffX, puffY))
    }
    if (isFire) {
        // Blazing grass-fire flame ring licking up around the Fire Tornado base!
        for (f in 0 until 8) {
            val fa = spin * 0.42f + f * (PI.toFloat() * 2f / 8f)
            val fx = cx + cos(fa) * 58f * sz
            val fy = cy + sin(fa) * 20f * sz + 4f
            drawUprightCelFlame(fx, fy, width = 28f * sz * fade, height = (48f + 22f * abs(sin(time * 12f + f * 1.4f))) * sz * fade, time = time + f, alpha = fade)
        }
    }
    if (isWater) {
        // Roaring seafoam whirlpool ring spinning around the Water Tornado base!
        val foamRx = (86f * sz * fade).coerceAtLeast(1f)
        val foamRy = (30f * sz * fade).coerceAtLeast(1f)
        drawOval(
            color = Color(0xFF0284C7).copy(alpha = 0.44f * fade),
            topLeft = Offset(cx - foamRx, cy - foamRy + 4f),
            size = Size(foamRx * 2f, foamRy * 2f),
            style = Stroke(width = 7.5f * sz * fade)
        )
        drawArc(
            color = Color(0xFFE0F7FF).copy(alpha = 0.92f * fade),
            startAngle = (time * 320f) % 360f,
            sweepAngle = 145f,
            useCenter = false,
            topLeft = Offset(cx - foamRx * 0.92f, cy - foamRy * 0.92f + 4f),
            size = Size(foamRx * 1.84f, foamRy * 1.84f),
            style = Stroke(width = 4.2f * sz * fade, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFF7CEEFF).copy(alpha = 0.85f * fade),
            startAngle = (time * 320f + 180f) % 360f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(cx - foamRx * 0.78f, cy - foamRy * 0.78f + 4f),
            size = Size(foamRx * 1.56f, foamRy * 1.56f),
            style = Stroke(width = 3.6f * sz * fade, cap = StrokeCap.Round)
        )
    }
    if (isMeteor) {
        // Glowing cracked molten lava ring beneath the Meteor Tornado!
        val lavaRx = (96f * sz * fade).coerceAtLeast(1f)
        val lavaRy = (34f * sz * fade).coerceAtLeast(1f)
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFF6D00).copy(alpha = 0.55f * fade), Color(0xFF7C2D12).copy(alpha = 0.25f * fade), Color.Transparent),
                center = Offset(cx, cy + 4f),
                radius = lavaRx
            ),
            topLeft = Offset(cx - lavaRx, cy - lavaRy + 4f),
            size = Size(lavaRx * 2f, lavaRy * 2f)
        )
        drawOval(
            color = Color(0xFFFFB347).copy(alpha = 0.82f * fade),
            topLeft = Offset(cx - lavaRx * 0.84f, cy - lavaRy * 0.84f + 4f),
            size = Size(lavaRx * 1.68f, lavaRy * 1.68f),
            style = Stroke(width = 3.5f * sz * fade)
        )
    }

    // 4. Towering tapered glowing funnel core body (narrow base -> giant flared top)
    val funnelPath = Path().apply {
        val baseHalfW = 28f * sz * fade
        val topHalfW = 104f * sz * fade
        moveTo(cx - baseHalfW, cy + 6f)
        cubicTo(
            cx - 46f * sz + baseTiltX * 0.3f, cy - funnelH * 0.36f,
            cx - 98f * sz + baseTiltX * 0.72f, cy - funnelH * 0.72f,
            cx - topHalfW + baseTiltX, cy - funnelH
        )
        quadraticTo(
            cx + baseTiltX, cy - funnelH - 22f * sz,
            cx + topHalfW + baseTiltX, cy - funnelH
        )
        cubicTo(
            cx + 88f * sz + baseTiltX * 0.72f, cy - funnelH * 0.72f,
            cx + 50f * sz + baseTiltX * 0.3f, cy - funnelH * 0.36f,
            cx + baseHalfW, cy + 6f
        )
        close()
    }
    drawPath(
        path = funnelPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                mintTop.copy(alpha = (if (isFire) 0.70f else 0.56f) * fade),
                coreAqua.copy(alpha = (if (isFire) 0.78f else 0.68f) * fade),
                deepCyan.copy(alpha = (if (isFire) 0.66f else 0.50f) * fade)
            ),
            startY = cy - funnelH,
            endY = cy + 6f
        )
    )

    // Bright twisting inner vortex column
    val corePath = Path().apply {
        val baseW = 12f * sz * fade
        val topW = 48f * sz * fade
        moveTo(cx - baseW, cy + 2f)
        cubicTo(
            cx - 26f * sz + baseTiltX * 0.35f, cy - funnelH * 0.35f,
            cx - 52f * sz + baseTiltX * 0.72f, cy - funnelH * 0.72f,
            cx - topW + baseTiltX, cy - funnelH * 0.96f
        )
        lineTo(cx + topW + baseTiltX, cy - funnelH * 0.96f)
        cubicTo(
            cx + 42f * sz + baseTiltX * 0.72f, cy - funnelH * 0.72f,
            cx + 22f * sz + baseTiltX * 0.35f, cy - funnelH * 0.35f,
            cx + baseW, cy + 2f
        )
        close()
    }
    drawPath(
        path = corePath,
        brush = Brush.verticalGradient(
            listOf(whiteGlow.copy(alpha = (if (isFire) 0.78f else 0.65f) * fade), coreAqua.copy(alpha = 0.50f * fade), whiteGlow.copy(alpha = 0.32f * fade)),
            startY = cy - funnelH,
            endY = cy
        )
    )

    // 5. Stacked spiraling glowing ribbon bands ascending the funnel
    val layers = if (isFire) 9 else 8
    for (i in 0 until layers) {
        val frac = i.toFloat() / (layers - 1)
        val layerY = cy - 10f - frac * (funnelH - 12f)
        val layerX = cx + baseTiltX * frac + sin(spin * 0.85f + i * 1.15f) * (6f + frac * 10f) * sz
        val rx = (28f + frac * 78f) * sz * (0.65f + 0.35f * spawnScale)
        val ry = rx * (0.28f + frac * 0.06f)
        val ribbonCol = lerp(coreAqua, mintTop, frac)
        val rotDeg = ((time * ((if (isFire) 500f else 420f) - frac * 140f)) * leanSign + i * 68f) % 360f
        val strokeW = (11f + frac * 10f) * sz * fade

        drawArc(
            color = ribbonCol.copy(alpha = (if (isFire) 0.62f else 0.48f) * fade),
            startAngle = rotDeg,
            sweepAngle = 215f,
            useCenter = false,
            topLeft = Offset(layerX - rx, layerY - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round)
        )
        drawArc(
            color = lerp(ribbonCol, whiteGlow, 0.35f).copy(alpha = 0.90f * fade),
            startAngle = rotDeg + 20f,
            sweepAngle = 165f,
            useCenter = false,
            topLeft = Offset(layerX - rx * 0.96f, layerY - ry * 0.96f),
            size = Size(rx * 1.92f, ry * 1.92f),
            style = Stroke(width = strokeW * 0.72f, cap = StrokeCap.Round)
        )
        drawArc(
            color = whiteGlow.copy(alpha = 0.94f * fade),
            startAngle = rotDeg + 50f,
            sweepAngle = 98f,
            useCenter = false,
            topLeft = Offset(layerX - rx * 0.94f, layerY - ry * 0.94f),
            size = Size(rx * 1.88f, ry * 1.88f),
            style = Stroke(width = (3.4f + frac * 2f) * sz * fade, cap = StrokeCap.Round)
        )
    }

    // 6. Sweeping horizontal crescent blades (fiery orange-gold crescents when Fire Tornado!)
    val bladeSpecs = listOf(
        Triple(0.32f, 118f * sz, 1.0f),
        Triple(0.54f, 134f * sz, -1.0f),
        Triple(0.74f, 112f * sz, 1.0f)
    )
    bladeSpecs.forEachIndexed { idx, (hFrac, span, dir) ->
        val by = cy - funnelH * hFrac + sin(time * 12f + idx * 2.1f) * 8f * sz
        val bx = cx + baseTiltX * hFrac
        val pulseAngle = sin(time * 9f + idx * 2.0f) * 14f * dir
        withTransform({ rotate(pulseAngle, pivot = Offset(bx, by)) }) {
            val slashPath = Path().apply {
                moveTo(bx - span * dir, by + 12f * sz)
                quadraticTo(bx, by - (36f + idx * 4f) * sz, bx + span * 1.08f * dir, by + 8f * sz)
                quadraticTo(bx + span * 0.1f * dir, by - (14f + idx * 3f) * sz, bx - span * dir, by + 12f * sz)
                close()
            }
            drawPath(slashPath, color = coreAqua.copy(alpha = (if (isFire) 0.80f else 0.68f) * fade))
            val innerBlade = Path().apply {
                moveTo(bx - span * 0.85f * dir, by + 6f * sz)
                quadraticTo(bx, by - (28f + idx * 3f) * sz, bx + span * 0.92f * dir, by + 4f * sz)
                quadraticTo(bx, by - (18f + idx * 2f) * sz, bx - span * 0.85f * dir, by + 6f * sz)
                close()
            }
            drawPath(innerBlade, color = whiteGlow.copy(alpha = 0.92f * fade))
        }
    }

    // 7. Tumbling rocks / Orbiting blazing meteors / Crackling lightning arcs!
    if (isMeteor) {
        // 6 giant blazing comet boulders spiraling upward around the Meteor Tornado!
        for (p in 0 until 6) {
            val rise = ((time * 0.65f + p * 0.17f) % 1f)
            val pa = spin * 0.72f + p * (PI.toFloat() * 2f / 6f)
            val orbitRx = (56f + rise * 78f) * sz
            val px = cx + baseTiltX * rise + cos(pa) * orbitRx
            val py = cy - funnelH * (0.08f + rise * 0.88f) + sin(pa) * 22f * sz
            // Glowing fiery comet tail trailing behind the boulder
            val tailAngle = pa - 0.38f * leanSign
            val tx = cx + baseTiltX * rise + cos(tailAngle) * (orbitRx * 1.06f)
            val ty = cy - funnelH * (0.05f + rise * 0.85f) + sin(tailAngle) * 26f * sz
            drawLine(
                brush = Brush.linearGradient(listOf(Color(0xFFFF6D00).copy(alpha = 0.85f * fade), Color.Transparent), Offset(px, py), Offset(tx, ty)),
                start = Offset(px, py),
                end = Offset(tx, ty),
                strokeWidth = 10f * sz * fade,
                cap = StrokeCap.Round
            )
            drawFacetedBoulder(px, py, (12f + (p % 3) * 4.5f) * sz * fade, time * 7.5f + p, magma = true)
        }
    } else {
        for (p in 0 until 5) {
            val pa = spin * 0.95f + p * 1.25f
            val px = cx + cos(pa) * (42f + (p % 2) * 32f) * sz
            val py = cy + sin(pa) * 20f * sz - (abs(sin(time * 8f + p * 1.7f)) * 22f * sz)
            drawFacetedBoulder(px, py, (7.5f + (p % 3) * 2.5f) * sz, time * 8f + p, magma = isFire)
        }
    }

    if (isBolt) {
        // Jagged crackling lightning arcs whipping around the Lightning Tornado column!
        for (b in 0 until 4) {
            val ba = time * 16f + b * (PI.toFloat() * 0.5f)
            val startH = 0.14f + b * 0.21f
            val endH = (startH + 0.22f).coerceAtMost(0.95f)
            val sx = cx + baseTiltX * startH + cos(ba) * (44f + startH * 56f) * sz
            val sy = cy - funnelH * startH
            val mx1 = cx + baseTiltX * ((startH + endH) * 0.5f) + sin(ba * 1.9f + b) * (76f * sz)
            val my1 = cy - funnelH * (startH + (endH - startH) * 0.35f)
            val mx2 = cx + baseTiltX * ((startH + endH) * 0.5f) - cos(ba * 2.2f + b) * (66f * sz)
            val my2 = cy - funnelH * (startH + (endH - startH) * 0.72f)
            val ex = cx + baseTiltX * endH + sin(ba + 1.2f) * (54f + endH * 48f) * sz
            val ey = cy - funnelH * endH
            val arcPath = Path().apply {
                moveTo(sx, sy)
                lineTo(mx1, my1)
                lineTo(mx2, my2)
                lineTo(ex, ey)
            }
            drawPath(arcPath, color = Color(0xFFA855F7).copy(alpha = 0.78f * fade), style = Stroke(width = 6.5f * sz * fade, cap = StrokeCap.Round))
            drawPath(arcPath, color = Color(0xFFF3E8FF).copy(alpha = 0.96f * fade), style = Stroke(width = 2.6f * sz * fade, cap = StrokeCap.Round))
        }
    }

    // 8. Sparkling floating motes (droplets for Water, sparks for Fire/Meteor, static orbs for Lightning!)
    val moteCount = if (isEvolved) 12 else 8
    for (m in 0 until moteCount) {
        val ma = spin * 0.45f + m * (PI.toFloat() * 2f / moteCount)
        val rise = ((time * (if (isEvolved) 1.5f else 1.1f) + m * 0.27f) % 1f)
        val mx = cx + baseTiltX * (0.4f + rise * 0.6f) + cos(ma) * (62f + rise * 82f) * sz
        val my = cy - funnelH * (0.20f + rise * 0.84f)
        val mr = ((4.0f + (m % 2) * 2.6f) * sz * (1f - rise * 0.4f) * fade).coerceAtLeast(1f)
        drawCircle(color = (if (isFire || isMeteor) coreAqua else mintTop).copy(alpha = 0.60f * fade), radius = mr * 2.1f, center = Offset(mx, my))
        drawCircle(color = whiteGlow.copy(alpha = 0.96f * fade), radius = mr, center = Offset(mx, my))
    }
}

// ── 7. Spherical Wind Dome Charge & Release Blast (Phong Cầu Bạo Kích) ───────
// Styled directly after user's attached artwork: luminous jade-teal/white 3D wind arcs,
// misty dark-teal inner depth, glowing intersection flares, and crimson maple leaves!

internal fun DrawScope.drawWindSphereCharge2D(player: PlayerState, time: Float) {
    if (!player.isChargingWindSphere) return
    val cx = player.x
    val cy = player.y - 14f
    val ratio = player.windSphereChargeRatio.coerceIn(0f, 1f)
    val pullR = player.windSpherePullRadius
    val domeR = 74f + ratio * 46f + sin(time * 14f) * 3.5f
    val spin = time * (8.5f + ratio * 7.5f)

    val tealGlow = Color(0xFF28FFD6)
    val aquaEdge = Color(0xFF00DFC2)
    val darkMist = Color(0xFF082228)
    val whiteHot = Color(0xFFF2FFFF)
    val leafRed = Color(0xFFE83A1E)
    val leafOrange = Color(0xFFFF7A2E)

    // 1. Wide ground suction range indicator + inward-pulling curved wind lines
    drawCircle(
        brush = Brush.radialGradient(
            listOf(tealGlow.copy(alpha = 0.24f + ratio * 0.14f), darkMist.copy(alpha = 0.26f), Color.Transparent),
            center = Offset(cx, player.y),
            radius = pullR
        ),
        radius = pullR,
        center = Offset(cx, player.y)
    )
    drawCircle(
        color = tealGlow.copy(alpha = 0.42f + ratio * 0.28f),
        radius = pullR,
        center = Offset(cx, player.y),
        style = Stroke(width = 2.6f + ratio * 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 16f), phase = -time * (140f + ratio * 120f)))
    )
    val pullLines = 6
    for (i in 0 until pullLines) {
        val a = spin * 0.48f + i * (PI.toFloat() * 2f / pullLines)
        val rStart = pullR * 0.94f
        val rMid = pullR * 0.54f
        val rEnd = domeR * 0.72f
        val path = Path().apply {
            moveTo(cx + cos(a) * rStart, player.y + sin(a) * rStart)
            quadraticTo(
                cx + cos(a + 0.52f) * rMid,
                player.y + sin(a + 0.52f) * rMid,
                cx + cos(a + 0.96f) * rEnd,
                player.y + sin(a + 0.96f) * rEnd
            )
        }
        drawPath(path, color = aquaEdge.copy(alpha = 0.45f + ratio * 0.22f), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
        drawPath(path, color = whiteHot.copy(alpha = 0.65f + ratio * 0.25f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
    }

    // 2. Dark misty slate-teal inner backdrop behind spherical wind cage (high anime contrast!)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(tealGlow.copy(alpha = 0.20f + ratio * 0.16f), darkMist.copy(alpha = 0.52f), Color.Transparent),
            center = Offset(cx, cy),
            radius = domeR * 1.24f
        ),
        radius = domeR * 1.24f,
        center = Offset(cx, cy)
    )

    // 3. Delicate outer spherical shell ring
    drawCircle(
        color = tealGlow.copy(alpha = 0.55f + ratio * 0.32f),
        radius = domeR,
        center = Offset(cx, cy),
        style = Stroke(width = 4.5f + ratio * 2.5f)
    )
    drawCircle(
        color = whiteHot.copy(alpha = 0.72f + ratio * 0.22f),
        radius = domeR * 0.98f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.6f)
    )

    // 4. Multi-axis 3D tilted sweeping glowing turquoise-white crescent wind ribbons enveloping hero
    val ringAngles = listOf(18f, -34f, 68f, -72f)
    ringAngles.forEachIndexed { idx, tilt ->
        val rx = domeR * (0.94f + (idx % 2) * 0.10f)
        val ry = domeR * (0.34f + (idx % 3) * 0.14f)
        val sweep = 195f + ratio * 45f
        val start = (spin * (52f + idx * 14f) * (if (idx % 2 == 0) 1f else -1f) + idx * 90f) % 360f
        rotate(degrees = tilt, pivot = Offset(cx, cy)) {
            val tl = Offset(cx - rx, cy - ry)
            val sz = Size(rx * 2f, ry * 2f)
            drawArc(aquaEdge.copy(alpha = 0.52f + ratio * 0.24f), start, sweep, false, tl, sz, style = Stroke(width = 13f + ratio * 5f, cap = StrokeCap.Round))
            drawArc(tealGlow.copy(alpha = 0.85f), start + 18f, sweep * 0.76f, false, tl, sz, style = Stroke(width = 6.5f + ratio * 2.5f, cap = StrokeCap.Round))
            drawArc(whiteHot.copy(alpha = 0.96f), start + 42f, sweep * 0.44f, false, tl, sz, style = Stroke(width = 2.8f + ratio * 1.4f, cap = StrokeCap.Round))
        }
    }

    // 5. Drifting crimson-orange autumn maple leaves spiraling around the glowing turquoise sphere!
    val leafCount = 6 + (ratio * 5f).toInt()
    for (i in 0 until leafCount) {
        val la = spin * 0.72f + i * (PI.toFloat() * 2f / leafCount)
        val lr = domeR * (0.72f + (i % 3) * 0.20f)
        val lx = cx + cos(la) * lr
        val ly = cy + sin(la * 1.25f + i) * lr * 0.58f
        drawMapleLeaf2D(lx, ly, la + time * 4f, 10f + ratio * 5f, if (i % 2 == 0) leafRed else leafOrange, alpha = 0.94f)
    }

    // 6. Bright crackling white-mint intersection glow motes
    for (m in 0 until 6) {
        val ma = -spin * 0.6f + m * 1.05f
        val mx = cx + cos(ma) * (domeR * 0.96f)
        val my = cy + sin(ma) * (domeR * 0.65f)
        drawCircle(color = tealGlow.copy(alpha = 0.65f), radius = 7f + ratio * 4f, center = Offset(mx, my))
        drawCircle(color = whiteHot, radius = 3.2f + ratio * 2f, center = Offset(mx, my))
    }
}

private fun DrawScope.drawWindSphereBlast2D(
    cx: Float, cy: Float, angleRad: Float, maxRadius: Float,
    progress: Float, fade: Float, time: Float
) {
    val ease = 1f - (1f - progress) * (1f - progress)
    val r = maxRadius * (0.28f + 0.78f * ease)
    val tealGlow = Color(0xFF28FFD6)
    val aquaEdge = Color(0xFF00DFC2)
    val darkMist = Color(0xFF072229)
    val whiteHot = Color(0xFFF4FFFF)

    // 1. Dark misty spherical explosion backdrop so turquoise-white blades shine vividly
    drawCircle(
        brush = Brush.radialGradient(
            listOf(tealGlow.copy(alpha = 0.48f * fade), darkMist.copy(alpha = 0.65f * fade), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.15f
        ),
        radius = r * 1.15f,
        center = Offset(cx, cy)
    )

    // 2. Massive expanding glowing wind sphere shockwave ring
    drawCircle(color = aquaEdge.copy(alpha = 0.72f * fade), radius = r, center = Offset(cx, cy), style = Stroke(width = 18f * fade))
    drawCircle(color = whiteHot.copy(alpha = 0.95f * fade), radius = r * 0.96f, center = Offset(cx, cy), style = Stroke(width = 5f * fade))

    // 3. Sweeping 3D spherical crescent wind-blade slashes crossing the blast sphere
    val aimDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
    listOf(0f, 38f, -42f, 92f).forEachIndexed { idx, offsetDeg ->
        val rx = r * (0.94f + (idx % 2) * 0.14f)
        val ry = r * (0.36f + (idx % 3) * 0.16f)
        rotate(degrees = aimDeg + offsetDeg + progress * (if (idx % 2 == 0) 95f else -85f), pivot = Offset(cx, cy)) {
            val tl = Offset(cx - rx, cy - ry)
            val sz = Size(rx * 2f, ry * 2f)
            drawArc(aquaEdge.copy(alpha = 0.78f * fade), -85f, 185f, false, tl, sz, style = Stroke(width = 22f * fade, cap = StrokeCap.Round))
            drawArc(tealGlow.copy(alpha = 0.92f * fade), -65f, 150f, false, tl, sz, style = Stroke(width = 10f * fade, cap = StrokeCap.Round))
            drawArc(whiteHot.copy(alpha = fade), -42f, 102f, false, tl, sz, style = Stroke(width = 4.2f * fade, cap = StrokeCap.Round))
        }
    }

    // 4. Giant central white-teal crescent sword-wind flash
    rotate(degrees = aimDeg, pivot = Offset(cx, cy)) {
        val slash = Path().apply {
            moveTo(cx - r * 0.55f, cy - r * 0.88f)
            quadraticTo(cx + r * 0.82f, cy, cx - r * 0.55f, cy + r * 0.88f)
            quadraticTo(cx + r * 0.36f, cy, cx - r * 0.55f, cy - r * 0.88f)
            close()
        }
        drawPath(slash, color = tealGlow.copy(alpha = 0.84f * fade))
        drawPath(slash, color = whiteHot.copy(alpha = 0.94f * fade), style = Stroke(width = 4f * fade))
    }

    // 5. Burst of crimson & orange autumn maple leaves blown outward by the wind blast!
    for (i in 0 until 12) {
        val a = (i.toFloat() / 12f) * (PI * 2f).toFloat() + time * 0.3f
        val d = r * (0.45f + 0.65f * ease)
        val lx = cx + cos(a) * d
        val ly = cy + sin(a) * d
        drawMapleLeaf2D(lx, ly, a + progress * 5f, 13f * (0.7f + 0.4f * fade), if (i % 2 == 0) Color(0xFFE83A1E) else Color(0xFFFF7A2E), alpha = fade)
    }
}

private fun DrawScope.drawMapleLeaf2D(x: Float, y: Float, angleRad: Float, size: Float, color: Color, alpha: Float) {
    withTransform({ rotate(Math.toDegrees(angleRad.toDouble()).toFloat(), pivot = Offset(x, y)) }) {
        val leaf = Path().apply {
            moveTo(x, y - size)
            lineTo(x + size * 0.32f, y - size * 0.25f)
            lineTo(x + size * 0.88f, y - size * 0.36f)
            lineTo(x + size * 0.42f, y + size * 0.22f)
            lineTo(x + size * 0.55f, y + size * 0.72f)
            lineTo(x, y + size * 0.35f)
            lineTo(x - size * 0.55f, y + size * 0.72f)
            lineTo(x - size * 0.42f, y + size * 0.22f)
            lineTo(x - size * 0.88f, y - size * 0.36f)
            lineTo(x - size * 0.32f, y - size * 0.25f)
            close()
        }
        drawPath(leaf, color = color.copy(alpha = alpha))
        drawPath(leaf, color = Color(0xFFFFD0B0).copy(alpha = alpha * 0.65f), style = Stroke(width = 1.2f))
    }
}

// ── 8. Luminous Underwater Water VFX (Phun Nước / Đại Hồng Thủy / Thủy Tinh Vũ) ──
// Inspired directly by the user's attached translucent nested water orb & shimmering cyan bubbles artwork!

private val AquaDeep = Color(0xFF06328A)
private val AquaCobalt = Color(0xFF1474F5)
private val AquaGlow = Color(0xFF33CAFF)
private val AquaCaustic = Color(0xFF7AF6FF)
private val AquaSpec = Color(0xFFF2FFFF)
private val FrostIce = Color(0xFFBDF9FF)

private fun DrawScope.drawGlassBubble2D(cx: Float, cy: Float, r: Float, alpha: Float = 0.9f) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(AquaSpec.copy(alpha = 0.16f * alpha), AquaGlow.copy(alpha = 0.28f * alpha), AquaCobalt.copy(alpha = 0.56f * alpha)),
            center = Offset(cx - r * 0.2f, cy - r * 0.2f),
            radius = r
        ),
        radius = r, center = Offset(cx, cy)
    )
    drawCircle(color = AquaCaustic.copy(alpha = 0.78f * alpha), radius = r, center = Offset(cx, cy), style = Stroke(width = (r * 0.16f).coerceIn(1.2f, 3.0f)))
    // Crisp specular crescent highlight in upper-left
    drawArc(
        color = AquaSpec.copy(alpha = 0.95f * alpha),
        startAngle = 200f, sweepAngle = 82f, useCenter = false,
        topLeft = Offset(cx - r * 0.72f, cy - r * 0.72f),
        size = Size(r * 1.44f, r * 1.44f),
        style = Stroke(width = (r * 0.20f).coerceIn(1.4f, 3.2f), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawWaterCrystal2D(cx: Float, cy: Float, size: Float, angleRad: Float, alpha: Float, frost: Boolean = false) {
    withTransform({ rotate(Math.toDegrees(angleRad.toDouble()).toFloat(), pivot = Offset(cx, cy)) }) {
        val bodyCol = if (frost) Color(0xFF9DF2FF) else AquaCobalt
        val lightCol = if (frost) Color(0xFFE8FDFF) else AquaCaustic
        val gem = Path().apply {
            moveTo(cx, cy - size)
            lineTo(cx + size * 0.44f, cy - size * 0.12f)
            lineTo(cx + size * 0.26f, cy + size * 0.72f)
            lineTo(cx, cy + size)
            lineTo(cx - size * 0.26f, cy + size * 0.72f)
            lineTo(cx - size * 0.44f, cy - size * 0.12f)
            close()
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(lightCol.copy(alpha = 0.42f * alpha), Color.Transparent), center = Offset(cx, cy), radius = size * 1.35f),
            radius = size * 1.35f, center = Offset(cx, cy)
        )
        drawPath(gem, color = bodyCol.copy(alpha = 0.86f * alpha))
        // Lit facet
        drawPath(
            Path().apply {
                moveTo(cx, cy - size)
                lineTo(cx + size * 0.44f, cy - size * 0.12f)
                lineTo(cx, cy + size * 0.18f)
                lineTo(cx - size * 0.16f, cy - size * 0.18f)
                close()
            },
            color = lightCol.copy(alpha = 0.82f * alpha)
        )
        drawPath(gem, color = AquaSpec.copy(alpha = 0.92f * alpha), style = Stroke(width = 1.8f, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawWaterConeBlast2D(cx: Float, cy: Float, angleRad: Float, range: Float, progress: Float, fade: Float, time: Float) {
    val ease = 1f - (1f - progress) * (1f - progress)
    val reach = range * (0.35f + 0.72f * ease)
    val halfSpread = kotlin.math.tan(0.46).toFloat() * reach
    val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()

    rotate(angleDeg, pivot = Offset(cx, cy)) {
        // Outer luminous sapphire-cyan cone stream
        val conePath = Path().apply {
            moveTo(cx + 8f, cy - 8f)
            lineTo(cx + reach * 0.96f, cy - halfSpread * 0.92f)
            quadraticTo(cx + reach * 1.12f, cy, cx + reach * 0.96f, cy + halfSpread * 0.92f)
            lineTo(cx + 8f, cy + 8f)
            close()
        }
        drawPath(
            conePath,
            brush = Brush.horizontalGradient(
                listOf(AquaSpec.copy(alpha = 0.82f * fade), AquaGlow.copy(alpha = 0.72f * fade), AquaCobalt.copy(alpha = 0.56f * fade), Color.Transparent),
                startX = cx, endX = cx + reach * 1.1f
            )
        )
        // Curved inner caustic pressure ribbons rushing outward
        for (lane in -2..2) {
            val spreadY = lane * halfSpread * 0.32f
            val wave = sin(time * 24f + lane * 1.5f) * 8f
            val stream = Path().apply {
                moveTo(cx + 16f, cy + lane * 3f)
                quadraticTo(cx + reach * 0.45f, cy + spreadY * 0.48f + wave, cx + reach * 0.98f, cy + spreadY - wave * 0.4f)
            }
            drawPath(stream, color = AquaCaustic.copy(alpha = 0.78f * fade), style = Stroke(width = (10f - kotlin.math.abs(lane) * 1.6f) * fade, cap = StrokeCap.Round))
            drawPath(stream, color = AquaSpec.copy(alpha = 0.92f * fade), style = Stroke(width = (3.4f - kotlin.math.abs(lane) * 0.4f) * fade, cap = StrokeCap.Round))
        }
        // Glossy floating bubbles blown forward inside the cone
        for (i in 0 until 9) {
            val frac = (0.20f + (i / 9f) * 0.78f + progress * 0.25f).coerceAtMost(1.05f)
            val lane = sin(i * 2.4f) * 0.82f
            val bx = cx + reach * frac
            val by = cy + lane * frac * halfSpread * 0.88f
            drawGlassBubble2D(bx, by, (6f + (i % 3) * 4.5f) * (0.6f + 0.5f * fade), alpha = fade)
        }
    }
}

internal fun DrawScope.drawWaterCharge2D(player: PlayerState, time: Float) {
    if (!player.isWaterCharging) return
    val ratio = player.waterChargeRatio.coerceIn(0f, 1f)
    val cx = player.x
    val cy = player.y - 14f

    if (player.waterChargeMode == 1) {
        // Mode 1: ĐẠI HỒNG THỦY — Giant glowing translucent nested water orb (inspired directly by attached underwater orb artwork!)
        val aim = Offset(cos(player.waterAimAngle), sin(player.waterAimAngle))
        val orbX = cx + aim.x * (36f + ratio * 22f)
        val orbY = cy + aim.y * (26f + ratio * 16f)
        val orbR = 46f + ratio * 56f + sin(time * 11f) * 3.5f

        // Deep cerulean underwater aura + ground wave ring
        drawCircle(
            brush = Brush.radialGradient(
                listOf(AquaCaustic.copy(alpha = 0.34f + ratio * 0.22f), AquaCobalt.copy(alpha = 0.28f), AquaDeep.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(cx, player.y),
                radius = 128f + ratio * 95f
            ),
            radius = 128f + ratio * 95f, center = Offset(cx, player.y)
        )
        drawCircle(
            color = AquaGlow.copy(alpha = 0.52f + ratio * 0.30f),
            radius = 104f + ratio * 68f, center = Offset(cx, player.y),
            style = Stroke(width = 3.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f), phase = -time * 150f))
        )

        // Outer translucent bubble membrane
        drawCircle(
            brush = Brush.radialGradient(
                listOf(AquaDeep.copy(alpha = 0.34f), AquaCobalt.copy(alpha = 0.48f), AquaGlow.copy(alpha = 0.62f)),
                center = Offset(orbX, orbY),
                radius = orbR
            ),
            radius = orbR, center = Offset(orbX, orbY)
        )
        drawCircle(color = AquaCaustic.copy(alpha = 0.85f), radius = orbR, center = Offset(orbX, orbY), style = Stroke(width = 4.2f + ratio * 2f))
        drawCircle(color = AquaSpec.copy(alpha = 0.92f), radius = orbR * 0.96f, center = Offset(orbX, orbY), style = Stroke(width = 1.6f))

        // Inner nested swirling membrane + caustic arcs (signature motif from attached image!)
        val innerR = orbR * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(AquaSpec.copy(alpha = 0.65f), AquaGlow.copy(alpha = 0.45f), AquaCobalt.copy(alpha = 0.36f)),
                center = Offset(orbX - orbR * 0.1f, orbY - orbR * 0.1f),
                radius = innerR
            ),
            radius = innerR, center = Offset(orbX, orbY)
        )
        drawCircle(color = AquaSpec.copy(alpha = 0.88f), radius = innerR, center = Offset(orbX, orbY), style = Stroke(width = 2.6f))
        for (i in 0..2) {
            rotate(degrees = time * (110f + i * 38f) * (if (i % 2 == 0) 1f else -1f) + i * 60f, pivot = Offset(orbX, orbY)) {
                val rx = orbR * (0.86f - i * 0.14f)
                val ry = rx * 0.46f
                drawArc(
                    AquaSpec.copy(alpha = 0.78f), 10f, 145f, false,
                    Offset(orbX - rx, orbY - ry), Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }
        }
        // Specular crescent glare on upper-left of outer bubble
        drawArc(
            AquaSpec.copy(alpha = 0.94f), 196f, 76f, false,
            Offset(orbX - orbR * 0.82f, orbY - orbR * 0.82f), Size(orbR * 1.64f, orbR * 1.64f),
            style = Stroke(width = 5.5f + ratio * 2f, cap = StrokeCap.Round)
        )
        // Floating glassy bubbles orbiting the swelling flood sphere
        val bCount = 6 + (ratio * 6f).toInt()
        for (i in 0 until bCount) {
            val a = time * (1.8f + ratio * 1.2f) + i * (PI.toFloat() * 2f / bCount)
            val dist = orbR * (1.08f + (i % 3) * 0.22f)
            drawGlassBubble2D(
                orbX + cos(a) * dist,
                orbY + sin(a) * dist * 0.76f - abs(sin(time * 3f + i)) * 10f,
                5.5f + (i % 3) * 3.5f + ratio * 2.5f
            )
        }
    } else {
        // Mode 2: THỦY TINH VŨ — Orbiting faceted water crystals + rising light beams & bubbles!
        val ringR = 72f + ratio * 34f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(AquaGlow.copy(alpha = 0.30f + ratio * 0.16f), AquaCobalt.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(cx, player.y),
                radius = ringR * 1.8f
            ),
            radius = ringR * 1.8f, center = Offset(cx, player.y)
        )
        drawCircle(
            color = AquaCaustic.copy(alpha = 0.56f + ratio * 0.28f),
            radius = ringR * 1.45f, center = Offset(cx, player.y),
            style = Stroke(width = 2.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), phase = time * 120f))
        )
        val count = 6 + (ratio * 4f).toInt()
        for (i in 0 until count) {
            val a = time * (2.6f + ratio * 1.5f) + i * (PI.toFloat() * 2f / count)
            val kx = cx + cos(a) * ringR
            val ky = cy + sin(a) * ringR * 0.56f - abs(sin(time * 4f + i)) * 16f
            // Faint upward light ray showing crystals preparing to shoot skyward
            drawLine(
                brush = Brush.verticalGradient(listOf(Color.Transparent, AquaCaustic.copy(alpha = 0.48f)), startY = ky - 75f, endY = ky),
                start = Offset(kx, ky - 75f), end = Offset(kx, ky), strokeWidth = 3f
            )
            drawWaterCrystal2D(kx, ky, 16f + ratio * 9f, sin(time * 3f + i) * 0.18f, alpha = 0.96f)
        }
        for (b in 0 until 6) {
            val ba = -time * 2.1f + b * 1.05f
            drawGlassBubble2D(cx + cos(ba) * (ringR * 1.18f), cy - ((time * 45f + b * 24f) % 90f), 5f + (b % 3) * 2.5f)
        }
    }
}

internal fun DrawScope.drawTsunamiWave2D(w: TsunamiWaveEntity, time: Float) {
    val age = w.maxLife - w.life
    val spawn = (age / 0.18f).coerceIn(0f, 1f)
    val endFade = (w.life / 0.32f).coerceIn(0f, 1f)
    val fade = minOf(spawn, endFade)
    val angleDeg = Math.toDegrees(atan2(w.dirY.toDouble(), w.dirX.toDouble())).toFloat()
    val halfW = w.width * 0.5f * (0.68f + 0.32f * spawn)
    val d = w.depth * (0.72f + 0.28f * spawn)

    rotate(angleDeg, pivot = Offset(w.x, w.y)) {
        // 1. Wide rushing submerged shadow & churning wake behind wave wall
        drawOval(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, AquaCobalt.copy(alpha = 0.34f * fade), AquaGlow.copy(alpha = 0.42f * fade)),
                startX = w.x - d * 2.1f, endX = w.x + d * 0.6f
            ),
            topLeft = Offset(w.x - d * 2.1f, w.y - halfW * 1.04f),
            size = Size(d * 2.8f, halfW * 2.08f)
        )

        // 2. Massive towering curved translucent tidal wave body (front crest oriented toward +X)
        val waveWall = Path().apply {
            moveTo(w.x - d * 0.95f, w.y - halfW * 0.92f)
            quadraticTo(w.x + d * 0.85f, w.y - halfW * 1.02f, w.x + d * 0.92f, w.y)
            quadraticTo(w.x + d * 0.85f, w.y + halfW * 1.02f, w.x - d * 0.95f, w.y + halfW * 0.92f)
            quadraticTo(w.x - d * 0.32f, w.y, w.x - d * 0.95f, w.y - halfW * 0.92f)
            close()
        }
        drawPath(
            waveWall,
            brush = Brush.horizontalGradient(
                listOf(AquaDeep.copy(alpha = 0.72f * fade), AquaCobalt.copy(alpha = 0.88f * fade), AquaGlow.copy(alpha = 0.94f * fade), AquaSpec.copy(alpha = 0.92f * fade)),
                startX = w.x - d * 0.95f, endX = w.x + d * 0.95f
            )
        )
        drawPath(waveWall, color = WaterOutline.copy(alpha = 0.78f * fade), style = Stroke(width = 4.2f, join = StrokeJoin.Round))

        // 3. Sweeping inner caustic cyan ribbons rippling along the wave face
        for (k in 0..2) {
            val offsetX = -d * (0.18f + k * 0.24f) + sin(time * 14f + k) * 6f
            val arcPath = Path().apply {
                moveTo(w.x + offsetX - 18f, w.y - halfW * (0.86f - k * 0.12f))
                quadraticTo(w.x + offsetX + d * 0.62f, w.y, w.x + offsetX - 18f, w.y + halfW * (0.86f - k * 0.12f))
            }
            drawPath(arcPath, color = AquaCaustic.copy(alpha = (0.82f - k * 0.16f) * fade), style = Stroke(width = (10f - k * 2f) * fade, cap = StrokeCap.Round))
        }

        // 4. Rolling frothy white-cyan tsunami crest cap across the entire leading edge
        val crest = Path().apply {
            moveTo(w.x + d * 0.20f, w.y - halfW * 0.96f)
            val segs = 10
            for (i in 0..segs) {
                val frac = -1f + (i.toFloat() / segs) * 2f
                val cyWave = w.y + frac * halfW * 0.94f
                val cxBump = w.x + d * (0.88f - frac * frac * 0.28f) + sin(time * 18f + i * 1.4f) * 10f
                lineTo(cxBump, cyWave)
            }
            quadraticTo(w.x + d * 0.36f, w.y, w.x + d * 0.20f, w.y - halfW * 0.96f)
            close()
        }
        drawPath(crest, color = AquaSpec.copy(alpha = 0.94f * fade))
        drawPath(crest, color = AquaCaustic.copy(alpha = 0.72f * fade), style = Stroke(width = 3.5f))

        // 5. Flying glassy bubbles & white spray bursts trailing off the crest
        for (i in 0 until 8) {
            val frac = -0.88f + (i / 7f) * 1.76f
            val bx = w.x + d * (0.45f - abs(frac) * 0.25f) + sin(time * 12f + i * 2f) * 14f
            val by = w.y + frac * halfW
            drawGlassBubble2D(bx, by, (6f + (i % 3) * 4.5f) * fade, alpha = fade)
        }
    }
}

private fun DrawScope.drawTsunamiCrashBurst2D(cx: Float, cy: Float, angleRad: Float, radius: Float, progress: Float, fade: Float, time: Float) {
    drawCircle(
        brush = Brush.radialGradient(listOf(AquaSpec.copy(alpha = 0.58f * fade), AquaGlow.copy(alpha = 0.42f * fade), Color.Transparent), center = Offset(cx, cy), radius = radius * 1.35f),
        radius = radius * 1.35f, center = Offset(cx, cy)
    )
    rotate(Math.toDegrees(angleRad.toDouble()).toFloat(), pivot = Offset(cx, cy)) {
        val r = radius * (0.45f + 0.65f * progress)
        drawArc(AquaGlow.copy(alpha = 0.85f * fade), -72f, 144f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(width = 18f * fade, cap = StrokeCap.Round))
        drawArc(AquaSpec.copy(alpha = 0.95f * fade), -54f, 108f, false, Offset(cx - r * 0.95f, cy - r * 0.95f), Size(r * 1.9f, r * 1.9f), style = Stroke(width = 6f * fade, cap = StrokeCap.Round))
    }
    for (i in 0 until 8) {
        val a = (i / 8f) * (PI * 2f).toFloat() + time * 0.4f
        drawGlassBubble2D(cx + cos(a) * radius * (0.4f + 0.65f * progress), cy + sin(a) * radius * (0.4f + 0.65f * progress), 7f + (i % 3) * 3f, alpha = fade)
    }
}

private fun DrawScope.drawWaterCrystalLaunch2D(cx: Float, cy: Float, radius: Float, progress: Float, fade: Float, time: Float) {
    val rise = progress * 260f
    for (i in 0 until 8) {
        val a = (i / 8f) * (PI * 2f).toFloat() + time * 0.25f
        val d = radius * (0.28f + (i % 3) * 0.24f)
        val kx = cx + cos(a) * d
        val ky = cy + sin(a) * d * 0.62f - rise * (0.85f + (i % 3) * 0.14f)
        drawLine(
            brush = Brush.verticalGradient(listOf(Color.Transparent, AquaCaustic.copy(alpha = 0.72f * fade)), startY = ky, endY = ky + 110f),
            start = Offset(kx, ky), end = Offset(kx, ky + 110f), strokeWidth = 4.5f * fade, cap = StrokeCap.Round
        )
        drawWaterCrystal2D(kx, ky, 18f + (i % 2) * 6f, 0f, alpha = fade)
    }
}

internal fun DrawScope.drawRainZone2D(rz: RainZoneEntity, time: Float) {
    val cx = rz.x
    val cy = rz.y
    val r = rz.radius
    val frost = rz.isFrozenRain

    // Phase 1: Crystals shooting straight skyward before downpour starts
    if (rz.launchPhase > 0f) {
        val prog = (1f - rz.launchPhase / 0.54f).coerceIn(0f, 1f)
        drawCircle(color = AquaGlow.copy(alpha = 0.42f * (1f - prog * 0.3f)), radius = r * (0.65f + 0.35f * prog), center = Offset(cx, cy), style = Stroke(width = 3.5f))
        drawWaterCrystalLaunch2D(cx, cy, r * 0.85f, prog, 1f - prog * 0.35f, time)
        return
    }

    val endFade = (rz.life / 0.8f).coerceIn(0f, 1f)
    val poolBase = if (frost) Color(0xFFBDF9FF) else AquaCobalt
    val poolRim = if (frost) Color(0xFFEFFFFF) else AquaCaustic
    val streakCol = if (frost) Color(0xFFDFFBFF) else Color(0xFF7CEEFF)

    // 1. Fixed shimmering water / frost pool at activation site
    drawCircle(
        brush = Brush.radialGradient(
            listOf(poolRim.copy(alpha = (if (frost) 0.36f else 0.24f) * endFade), poolBase.copy(alpha = 0.22f * endFade), Color.Transparent),
            center = Offset(cx, cy),
            radius = r
        ),
        radius = r, center = Offset(cx, cy)
    )
    drawCircle(
        color = poolRim.copy(alpha = 0.72f * endFade),
        radius = r, center = Offset(cx, cy),
        style = Stroke(width = 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f), phase = -time * (if (frost) 60f else 110f)))
    )

    // 2. Expanding concentric ground rain ripples
    for (i in 0 until 4) {
        val rp = ((time * 0.95f + i * 0.25f) % 1f)
        val rx = cx + sin(i * 3.1f) * r * 0.42f
        val ry = cy + cos(i * 2.3f) * r * 0.35f
        val rr = 14f + rp * (r * 0.38f)
        drawOval(
            color = poolRim.copy(alpha = (1f - rp) * 0.65f * endFade),
            topLeft = Offset(rx - rr, ry - rr * 0.56f),
            size = Size(rr * 2f, rr * 1.12f),
            style = Stroke(width = 2.4f)
        )
    }

    // 3. Soft shimmering sky-to-ground mist column
    drawOval(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, streakCol.copy(alpha = 0.14f * endFade), streakCol.copy(alpha = 0.22f * endFade)),
            startY = cy - 260f, endY = cy + r * 0.4f
        ),
        topLeft = Offset(cx - r * 0.95f, cy - 260f),
        size = Size(r * 1.9f, 260f + r * 0.45f)
    )

    // 4. Falling continuous rain streaks OR glistening diagonal ice shards (Mưa Băng!)
    val dropCount = if (frost) 26 else 32
    for (i in 0 until dropCount) {
        val fall = ((time * (if (frost) 1.85f else 2.45f) + i * 0.31f) % 1f)
        val lane = sin(i * 4.7f) * r * 0.88f
        val depthOff = cos(i * 2.9f) * r * 0.58f
        val xStart = cx + lane + (1f - fall) * 34f
        val yStart = cy + depthOff - 240f + fall * 245f
        if (frost) {
            drawWaterCrystal2D(xStart, yStart, 8f + (i % 3) * 3.5f, 0.22f, alpha = (0.4f + 0.55f * fall) * endFade, frost = true)
        } else {
            drawLine(
                color = streakCol.copy(alpha = (0.35f + 0.55f * fall) * endFade),
                start = Offset(xStart, yStart),
                end = Offset(xStart - 6f, yStart + 24f + (i % 3) * 8f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            if (fall > 0.90f) {
                drawCircle(color = AquaSpec.copy(alpha = 0.72f * endFade), radius = 4.5f, center = Offset(xStart - 6f, yStart + 26f))
            }
        }
    }

    // 5. Floating luminous bubbles (normal rain) or snowflake-ice glints (frozen rain)
    for (b in 0 until 6) {
        val ba = time * 1.3f + b * 1.05f
        val bx = cx + cos(ba) * r * (0.42f + (b % 2) * 0.32f)
        val by = cy + sin(ba) * r * 0.38f - ((time * 32f + b * 25f) % 72f)
        if (frost) {
            drawCircle(color = AquaSpec.copy(alpha = 0.85f * endFade), radius = 4.2f, center = Offset(bx, by))
        } else {
            drawGlassBubble2D(bx, by, 5.2f + (b % 2) * 2.8f, alpha = 0.78f * endFade)
        }
    }
}

internal fun DrawScope.drawFrozenIceOnEnemy(e: EnemyEntity, time: Float) {
    if (e.freezeTimer <= 0f) return
    val drawY = e.y - e.airHeight.coerceAtLeast(0f)
    val r = e.radius * 1.25f
    val iceBlock = Path().apply {
        moveTo(e.x, drawY - r * 1.28f)
        lineTo(e.x + r * 0.95f, drawY - r * 0.42f)
        lineTo(e.x + r * 0.82f, drawY + r * 0.65f)
        lineTo(e.x, drawY + r * 0.92f)
        lineTo(e.x - r * 0.82f, drawY + r * 0.65f)
        lineTo(e.x - r * 0.95f, drawY - r * 0.42f)
        close()
    }
    drawPath(iceBlock, color = FrostIce.copy(alpha = 0.46f + 0.08f * sin(time * 9f)))
    drawPath(
        Path().apply {
            moveTo(e.x, drawY - r * 1.28f)
            lineTo(e.x + r * 0.95f, drawY - r * 0.42f)
            lineTo(e.x, drawY - r * 0.1f)
            lineTo(e.x - r * 0.5f, drawY - r * 0.55f)
            close()
        },
        color = AquaSpec.copy(alpha = 0.55f)
    )
    drawPath(iceBlock, color = AquaSpec.copy(alpha = 0.92f), style = Stroke(width = 2.6f, join = StrokeJoin.Round))
}

// ── 6. Hệ Mộc (Hình Nhân / Rễ Trói) & Hệ Thổ (Thiên Thạch / Hóa Thần) ────────

internal fun DrawScope.drawMocSummon2D(s: MocSummonSnapshot, time: Float) {
    val giant = s.isGiant
    val bob = sin(s.animTime) * (if (giant) 4.5f else 2.8f)
    val swing = if (s.attackAnimTimer > 0f) (s.attackAnimTimer / 0.28f) else 0f
    val x = s.x
    val y = s.y + bob
    val scale = if (giant) 2.0f else 1.0f
    val dir = if (s.facingX >= 0f) 1f else -1f
    val flash = s.hitFlashTimer > 0f

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(s.x - 18f * scale, s.y + 11f * scale),
        size = Size(36f * scale, 13f * scale)
    )

    // Giant Mokuton pollen mist + golden-emerald aura (Deep Forest Bloom vibe!)
    if (giant || s.mergePulseTimer > 0f) {
        drawPollenMistCloud(x, y - 6f * scale, s.radius * (if (giant) 1.6f else 1.25f), time, fade = 0.72f + (s.mergePulseTimer * 0.28f).coerceAtMost(0.28f), count = if (giant) 5 else 3)
        val auraR = s.radius * (if (giant) 1.75f else 1.45f) + sin(time * 7f) * 4f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    (if (giant) LotusCore else FoliageBright).copy(alpha = 0.26f + (s.mergePulseTimer * 0.28f).coerceAtMost(0.28f)),
                    FoliageMid.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(x, y - 10f * scale),
                radius = auraR
            ),
            radius = auraR,
            center = Offset(x, y - 10f * scale)
        )
    }

    val barkMain = if (flash) Color.White else (if (giant) BarkMid else BarkWarm)
    val barkDark = if (flash) Color(0xFFFFF4DE) else BarkShadow
    val barkHi = if (flash) Color.White else BarkHighlight

    // Gnarled slate-olive roots gripping the ground as legs (Deep Forest Emergence!)
    for (side in -1..1 step 2) {
        drawLine(
            color = RootInk,
            start = Offset(x + side * 7f * scale, y + 6f * scale),
            end = Offset(x + side * 12f * scale, y + 16f * scale),
            strokeWidth = 7f * scale,
            cap = StrokeCap.Round
        )
        drawLine(
            color = RootMid,
            start = Offset(x + side * 7f * scale, y + 6f * scale),
            end = Offset(x + side * 12f * scale, y + 16f * scale),
            strokeWidth = 4.2f * scale,
            cap = StrokeCap.Round
        )
    }

    // Twisted spiraling hardwood torso (Yamato's Mokuton carving aesthetic!)
    val torso = Path().apply {
        moveTo(x - 11f * scale, y + 10f * scale)
        cubicTo(x - 16f * scale, y - 2f * scale, x - 18f * scale, y - 13f * scale, x - 13f * scale, y - 18f * scale)
        lineTo(x + 13f * scale, y - 18f * scale)
        cubicTo(x + 18f * scale, y - 13f * scale, x + 16f * scale, y - 2f * scale, x + 11f * scale, y + 10f * scale)
        close()
    }
    drawPath(torso, color = barkDark)
    drawPath(torso, color = barkMain, style = Stroke(width = 4.5f * scale, join = StrokeJoin.Round))
    drawPath(torso, color = BarkInk, style = Stroke(width = 2.4f * (if (giant) 1.25f else 1f), join = StrokeJoin.Round))

    // Interwoven diagonal hardwood grain ribbons across the chest
    drawLine(barkHi, Offset(x - 10f * scale, y - 14f * scale), Offset(x + 9f * scale, y + 6f * scale), strokeWidth = 2.6f * scale, cap = StrokeCap.Round)
    drawLine(barkMain, Offset(x + 10f * scale, y - 14f * scale), Offset(x - 8f * scale, y + 6f * scale), strokeWidth = 3.0f * scale, cap = StrokeCap.Round)

    // Back arm silhouette
    val backArmX = x - dir * 13f * scale
    drawLine(BarkInk, Offset(x - dir * 10f * scale, y - 12f * scale), Offset(backArmX, y + 1f * scale), strokeWidth = 7.5f * scale, cap = StrokeCap.Round)
    drawLine(barkDark, Offset(x - dir * 10f * scale, y - 12f * scale), Offset(backArmX, y + 1f * scale), strokeWidth = 4.6f * scale, cap = StrokeCap.Round)

    // Dappled glowing foliage shoulder mantle
    drawDappledFoliageCluster(x - 11f * scale, y - 17f * scale, scale = 0.44f * scale, time = time + s.id, fade = 1f)
    drawDappledFoliageCluster(x + 11f * scale, y - 17f * scale, scale = 0.44f * scale, time = time + s.id + 1.3f, fade = 1f)

    // Chest crest: blooming golden-coral Mokuton lotus on Giant, luminous bud on Small
    if (giant) {
        drawMokutonLotus(x, y - 3f * scale, size = 11f * scale, openProgress = 0.92f, time = time + s.id, fade = 1f)
    } else {
        drawCircle(color = LotusCore, radius = 3.8f * scale, center = Offset(x, y - 4f * scale))
    }

    // Spiraling hardwood punching arm + gnarled claw fist
    val armX = x + dir * (15f + swing * 20f) * scale
    val armY = y - 6f * scale - swing * 7f * scale
    drawLine(BarkInk, Offset(x + dir * 11f * scale, y - 11f * scale), Offset(armX, armY), strokeWidth = 9.5f * scale, cap = StrokeCap.Round)
    drawLine(barkMain, Offset(x + dir * 11f * scale, y - 11f * scale), Offset(armX, armY), strokeWidth = 6.2f * scale, cap = StrokeCap.Round)
    drawLine(barkHi, Offset(x + dir * 11f * scale, y - 12f * scale), Offset(armX, armY - 1.5f * scale), strokeWidth = 2.0f * scale, cap = StrokeCap.Round)
    drawCircle(color = BarkInk, radius = 6.6f * scale, center = Offset(armX, armY))
    drawCircle(color = if (giant) RootMid else barkMain, radius = 5.0f * scale, center = Offset(armX, armY))

    // Carved wooden mask head + glowing amber-lime eyes + lotus/leaf crown
    drawOval(
        color = barkDark,
        topLeft = Offset(x - 10.5f * scale, y - 34f * scale),
        size = Size(21f * scale, 21f * scale)
    )
    // Highlighted forehead ridge
    drawArc(
        color = barkHi,
        startAngle = -140f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(x - 8.5f * scale, y - 32f * scale),
        size = Size(17f * scale, 15f * scale),
        style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round)
    )
    drawOval(
        color = BarkInk,
        topLeft = Offset(x - 10.5f * scale, y - 34f * scale),
        size = Size(21f * scale, 21f * scale),
        style = Stroke(width = 2.4f)
    )
    val eyeCol = if (giant) LotusCore else FoliageSpec
    drawCircle(color = eyeCol, radius = 2.4f * scale, center = Offset(x + dir * 2.5f * scale - 3f * scale, y - 24f * scale))
    drawCircle(color = eyeCol, radius = 2.4f * scale, center = Offset(x + dir * 2.5f * scale + 3.5f * scale, y - 24f * scale))
    if (giant) {
        drawMokutonLotus(x, y - 36f * scale, size = 12f * scale, openProgress = 1f, time = time, fade = 1f)
    } else {
        drawDappledFoliageCluster(x, y - 35f * scale, scale = 0.34f * scale, time = time + s.id, fade = 1f)
    }

    // Compact HP bar above damaged summons (always visible on Giant)
    if (giant || s.hp < s.maxHp * 0.99f) {
        val bw = 28f * scale
        val bh = if (giant) 5.5f else 3.5f
        val bx = x - bw / 2f
        val by = y - 47f * scale
        val ratio = (s.hp / s.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        drawRect(color = Color.Black.copy(alpha = 0.72f), topLeft = Offset(bx, by), size = Size(bw, bh))
        drawRect(color = if (giant) LotusCore else FoliageBright, topLeft = Offset(bx, by), size = Size(bw * ratio, bh))
    }
}

internal fun DrawScope.drawMocChannelVfx2D(player: PlayerState, time: Float) {
    val ratio = player.mocHoldRatio.coerceIn(0f, 1f)
    val px = player.x
    val py = player.y

    // 1. Serene sage-white chakra glow enveloping Kael (Yamato "Mokuton no Tenzo" image 2!)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                MokutonAura.copy(alpha = 0.42f + ratio * 0.22f),
                FoliageBright.copy(alpha = 0.20f + ratio * 0.14f),
                Color.Transparent
            ),
            center = Offset(px, py - 14f),
            radius = 68f + ratio * 28f
        ),
        radius = 68f + ratio * 28f,
        center = Offset(px, py - 14f)
    )

    // 2. Iconic sweeping twin spiraling hardwood trunks fanning symmetrically behind Kael!
    val reach = 82f + ratio * 74f
    val rise = 58f + ratio * 52f
    for (side in -1..1 step 2) {
        // Upper sweeping chestnut-and-gold hardwood branch
        drawSpiralingHardwoodCurve(
            p0 = Offset(px + side * 8f, py + 12f),
            p1 = Offset(px + side * reach * 0.36f, py - rise * 0.18f),
            p2 = Offset(px + side * reach * 0.68f, py - rise * 0.62f),
            p3 = Offset(px + side * reach * 1.02f, py - rise * 0.98f),
            baseWidth = 22f + ratio * 8f,
            tipWidth = 7f,
            fade = 0.92f
        )
        // Lower coiled horizontal hardwood root branch
        drawSpiralingHardwoodCurve(
            p0 = Offset(px + side * 10f, py + 16f),
            p1 = Offset(px + side * reach * 0.42f, py + 24f - rise * 0.08f),
            p2 = Offset(px + side * reach * 0.78f, py - rise * 0.16f),
            p3 = Offset(px + side * reach * 1.08f, py - rise * 0.34f),
            baseWidth = 17f + ratio * 6f,
            tipWidth = 5.5f,
            fade = 0.88f
        )
        // Dappled bright chartreuse foliage clusters framing the branches (Image 2!)
        drawDappledFoliageCluster(px + side * reach * 0.94f, py - rise * 0.88f, scale = 0.88f + ratio * 0.30f, time = time + side, fade = 0.95f)
        drawDappledFoliageCluster(px + side * reach * 1.04f, py - rise * 0.30f, scale = 0.68f + ratio * 0.24f, time = time + side * 2f, fade = 0.92f)
    }

    // 3. Grounded gnarled olive root circle & drifting golden pollen
    drawPollenMistCloud(px, py + 8f, 64f + ratio * 32f, time * 1.1f, fade = 0.72f + ratio * 0.22f, count = 4)
    val ringR = 56f + ratio * 34f
    drawBraidedVineRing(px, py + 6f, ringR, time * 2.2f, 0.76f + ratio * 0.24f, leafCount = 6)

    // 4. Root Snare aim preview arrow toward target with glowing lotus reticle tip
    val dirX = cos(player.mocAimAngle)
    val dirY = sin(player.mocAimAngle)
    val tipLen = 115f + ratio * 155f
    val tipX = px + dirX * tipLen
    val tipY = py + dirY * tipLen
    drawLine(
        color = RootInk.copy(alpha = 0.65f),
        start = Offset(px + dirX * 28f, py + dirY * 28f),
        end = Offset(tipX, tipY),
        strokeWidth = 7f + ratio * 3f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), phase = -time * 180f)
    )
    drawLine(
        color = BarkHighlight.copy(alpha = 0.85f + ratio * 0.15f),
        start = Offset(px + dirX * 28f, py + dirY * 28f),
        end = Offset(tipX, tipY),
        strokeWidth = 3.5f + ratio * 2f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), phase = -time * 180f)
    )
    drawMokutonLotus(tipX, tipY, size = 10f + ratio * 6f, openProgress = 0.4f + ratio * 0.6f, time = time * 1.5f, fade = 0.90f)

    // 5. Drifting pink sakura petals & soft sunbeam preview heralding the Guardian Tree
    for (p in 0 until 7) {
        val phase = time * 1.4f + p * 0.95f
        val pxOff = sin(phase * 1.3f + p) * (42f + ratio * 38f)
        val pyOff = -((phase * 28f) % (95f + ratio * 45f))
        drawGuardianSakuraPetal(
            cx = px + pxOff,
            cy = py + 10f + pyOff,
            size = 4.5f + (p % 3) * 1.4f,
            angleDeg = (time * 90f + p * 52f) % 360f,
            alpha = (0.72f + ratio * 0.25f)
        )
    }
}

// ── Shinsu Senju & Chibaku Tensei Manga Primitives ───────────────────────────

private fun DrawScope.drawSenjuArm(
    baseX: Float,
    baseY: Float,
    angleDeg: Float,
    length: Float,
    width: Float,
    alpha: Float,
    flipThumb: Boolean,
    variantSeed: Int
) {
    withTransform({
        translate(left = baseX, top = baseY)
        rotate(degrees = angleDeg, pivot = Offset.Zero)
    }) {
        val w = width
        val forearmLen = length * 0.78f
        val palmLen = length * 0.22f
        val thumbDir = if (flipThumb) -1f else 1f

        // Subtle scalloped wooden side notches flanking the carved arm (from reference)
        for (n in 1..3) {
            val ny = -forearmLen * (n * 0.24f)
            val nw = w * 0.64f
            drawOval(
                color = SenjuShadow.copy(alpha = alpha),
                topLeft = Offset(-nw - 1.5f, ny - 4.5f),
                size = Size(nw * 2f + 3f, 9f)
            )
            drawOval(
                color = SenjuInk.copy(alpha = alpha * 0.9f),
                topLeft = Offset(-nw - 1.5f, ny - 4.5f),
                size = Size(nw * 2f + 3f, 9f),
                style = Stroke(width = 1.4f)
            )
        }

        // Main tapered forearm shaft (slightly waisted near wrist for anime statue silhouette)
        val armPath = Path().apply {
            moveTo(-w * 0.48f, 0f)
            lineTo(-w * 0.56f, -forearmLen * 0.34f)
            lineTo(-w * 0.38f, -forearmLen * 0.68f)
            lineTo(-w * 0.46f, -forearmLen)
            lineTo(w * 0.46f, -forearmLen)
            lineTo(w * 0.38f, -forearmLen * 0.68f)
            lineTo(w * 0.56f, -forearmLen * 0.34f)
            lineTo(w * 0.48f, 0f)
            close()
        }
        drawPath(
            path = armPath,
            brush = Brush.horizontalGradient(
                listOf(SenjuShadow.copy(alpha = alpha), SenjuOchre.copy(alpha = alpha), SenjuGold.copy(alpha = alpha)),
                startX = -w * 0.6f,
                endX = w * 0.6f
            )
        )
        drawPath(
            path = armPath,
            color = SenjuInk.copy(alpha = alpha),
            style = Stroke(width = 1.9f, join = StrokeJoin.Round)
        )

        // Carved oblique manga crack/hatch marks along the wooden arm
        val hBase = -forearmLen * (0.28f + (variantSeed % 3) * 0.14f)
        drawLine(
            color = SenjuInk.copy(alpha = alpha * 0.78f),
            start = Offset(-w * 0.40f, hBase),
            end = Offset(w * 0.32f, hBase - w * 0.75f),
            strokeWidth = 1.2f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = SenjuInk.copy(alpha = alpha * 0.62f),
            start = Offset(-w * 0.25f, hBase - forearmLen * 0.24f),
            end = Offset(w * 0.38f, hBase - forearmLen * 0.30f),
            strokeWidth = 1.1f,
            cap = StrokeCap.Round
        )

        // Stylized raised open palm with thumb + 4 straight vertical fingers
        val palmTop = -forearmLen - palmLen * 0.46f
        val palmW = w * 0.56f
        val palmPath = Path().apply {
            moveTo(-palmW * 0.80f, -forearmLen + 1f)
            if (thumbDir < 0f) {
                lineTo(-palmW * 1.48f, -forearmLen - palmLen * 0.22f)
                lineTo(-palmW * 1.20f, -forearmLen - palmLen * 0.46f)
                lineTo(-palmW * 0.72f, palmTop)
            } else {
                lineTo(-palmW * 0.92f, palmTop)
            }
            lineTo(-palmW * 0.80f, -length)
            lineTo(palmW * 0.76f, -length)
            if (thumbDir > 0f) {
                lineTo(palmW * 0.72f, palmTop)
                lineTo(palmW * 1.20f, -forearmLen - palmLen * 0.46f)
                lineTo(palmW * 1.48f, -forearmLen - palmLen * 0.22f)
            } else {
                lineTo(palmW * 0.92f, palmTop)
            }
            lineTo(palmW * 0.80f, -forearmLen + 1f)
            close()
        }
        drawPath(palmPath, color = SenjuGold.copy(alpha = alpha))
        drawPath(palmPath, color = SenjuInk.copy(alpha = alpha), style = Stroke(width = 1.7f, join = StrokeJoin.Round))
        // 3 finger divider ink lines
        for (f in -1..1) {
            val fx = f * palmW * 0.38f
            drawLine(
                color = SenjuInk.copy(alpha = alpha * 0.86f),
                start = Offset(fx, -length + 1f),
                end = Offset(fx, palmTop + 2f),
                strokeWidth = 1.15f
            )
        }
    }
}

private fun DrawScope.drawSenjuPalmStrike(
    cx: Float,
    cy: Float,
    angleDeg: Float,
    size: Float,
    alpha: Float
) {
    withTransform({
        translate(left = cx, top = cy)
        rotate(degrees = angleDeg + 90f, pivot = Offset.Zero)
    }) {
        val hw = size * 0.46f
        val palmPath = Path().apply {
            moveTo(-hw * 0.7f, size * 0.48f)
            lineTo(-hw * 1.38f, size * 0.08f)
            lineTo(-hw * 1.05f, -size * 0.14f)
            lineTo(-hw * 0.72f, -size * 0.08f)
            lineTo(-hw * 0.78f, -size * 0.78f)
            lineTo(hw * 0.78f, -size * 0.78f)
            lineTo(hw * 0.84f, size * 0.12f)
            lineTo(hw * 0.65f, size * 0.48f)
            close()
        }
        drawPath(
            palmPath,
            brush = Brush.verticalGradient(
                listOf(SenjuRim.copy(alpha = alpha), SenjuGold.copy(alpha = alpha), SenjuShadow.copy(alpha = alpha)),
                startY = -size * 0.8f,
                endY = size * 0.5f
            )
        )
        drawPath(palmPath, color = SenjuInk.copy(alpha = alpha), style = Stroke(width = 2.4f, join = StrokeJoin.Round))
        for (f in -1..1) {
            val fx = f * hw * 0.36f
            drawLine(
                color = SenjuInk.copy(alpha = alpha * 0.85f),
                start = Offset(fx, -size * 0.76f),
                end = Offset(fx, -size * 0.12f),
                strokeWidth = 1.6f
            )
        }
        // Palm crease arc
        drawLine(
            color = SenjuInk.copy(alpha = alpha * 0.68f),
            start = Offset(-hw * 0.55f, size * 0.16f),
            end = Offset(hw * 0.48f, size * 0.02f),
            strokeWidth = 1.5f
        )
    }
}

private fun DrawScope.drawChibakuDebrisChunk(
    cx: Float,
    cy: Float,
    size: Float,
    rotRad: Float,
    alpha: Float
) {
    withTransform({
        translate(left = cx, top = cy)
        rotate(degrees = Math.toDegrees(rotRad.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        val poly = Path().apply {
            moveTo(-size * 0.85f, -size * 0.25f)
            lineTo(-size * 0.18f, -size * 0.92f)
            lineTo(size * 0.80f, -size * 0.42f)
            lineTo(size * 0.65f, size * 0.58f)
            lineTo(-size * 0.35f, size * 0.82f)
            close()
        }
        drawPath(poly, color = PlanetDark.copy(alpha = alpha))
        drawPath(
            Path().apply {
                moveTo(-size * 0.85f, -size * 0.25f)
                lineTo(-size * 0.18f, -size * 0.92f)
                lineTo(size * 0.80f, -size * 0.42f)
                lineTo(0f, size * 0.05f)
                close()
            },
            color = PlanetOchre.copy(alpha = alpha * 0.92f)
        )
        drawPath(poly, color = PlanetInk.copy(alpha = alpha), style = Stroke(width = 1.8f, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawStylizedCloudBand(
    cx: Float,
    cy: Float,
    halfW: Float,
    height: Float,
    alpha: Float
) {
    val cloud = Path().apply {
        moveTo(cx - halfW, cy + height * 0.24f)
        cubicTo(cx - halfW * 0.86f, cy - height * 0.26f, cx - halfW * 0.56f, cy - height * 0.65f, cx - halfW * 0.34f, cy - height * 0.42f)
        cubicTo(cx - halfW * 0.16f, cy - height * 0.98f, cx + halfW * 0.18f, cy - height * 0.94f, cx + halfW * 0.32f, cy - height * 0.36f)
        cubicTo(cx + halfW * 0.58f, cy - height * 0.56f, cx + halfW * 0.86f, cy - height * 0.16f, cx + halfW, cy + height * 0.24f)
        lineTo(cx - halfW, cy + height * 0.24f)
        close()
    }
    drawPath(
        cloud,
        brush = Brush.verticalGradient(
            listOf(DustCream.copy(alpha = alpha), DustWarm.copy(alpha = alpha * 0.86f)),
            startY = cy - height,
            endY = cy + height * 0.3f
        )
    )
    drawLine(
        color = PlanetMid.copy(alpha = alpha * 0.55f),
        start = Offset(cx - halfW * 0.82f, cy + height * 0.18f),
        end = Offset(cx + halfW * 0.78f, cy + height * 0.18f),
        strokeWidth = 1.5f
    )
}

private fun DrawScope.drawChibakuPlanetoid(
    cx: Float,
    cy: Float,
    radius: Float,
    rotRad: Float,
    alpha: Float,
    time: Float
) {
    // Crumbling rock debris shards trailing straight beneath the floating planetoid
    for (i in 0 until 12) {
        val seed = i * 2.13f
        val xOff = sin(seed * 3.1f) * radius * 0.86f
        val drop = radius * 0.82f + ((time * 90f + i * 21f) % (radius * 1.15f))
        val shardFade = (1f - (drop - radius * 0.82f) / (radius * 1.15f)).coerceIn(0f, 1f) * alpha
        val shardSize = 4f + (i % 4) * 2.2f
        drawChibakuDebrisChunk(cx + xOff, cy + drop, shardSize, rotRad + i * 0.8f, shardFade * 0.92f)
    }

    // Main cracked mosaic boulder sphere (sunlit cream-ochre top-right → deep umber-violet underside)
    val spherePath = Path().apply {
        addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
    }
    drawPath(
        spherePath,
        brush = Brush.radialGradient(
            colors = listOf(
                PlanetCream.copy(alpha = alpha),
                PlanetOchre.copy(alpha = alpha),
                PlanetMid.copy(alpha = alpha),
                PlanetDark.copy(alpha = alpha)
            ),
            center = Offset(cx + radius * 0.30f, cy - radius * 0.34f),
            radius = radius * 1.52f
        )
    )

    // Clip mosaic Voronoi fracture lines & shading hatches inside the sphere
    clipPath(spherePath) {
        // Shaded crescent underside shadow band
        drawOval(
            color = PlanetDark.copy(alpha = 0.56f * alpha),
            topLeft = Offset(cx - radius * 1.08f, cy + radius * 0.24f),
            size = Size(radius * 2.16f, radius * 1.15f)
        )
        // Subtle sunlit boulder facet domes on the upper side
        for (i in 0 until 6) {
            val fa = (i / 6f) * (PI * 2f).toFloat() + 0.4f
            val fx = cx + cos(fa) * radius * 0.44f
            val fy = cy + sin(fa) * radius * 0.38f - radius * 0.08f
            drawCircle(
                color = (if (fy < cy) PlanetCream else PlanetMid).copy(alpha = 0.28f * alpha),
                radius = radius * (0.20f + (i % 2) * 0.08f),
                center = Offset(fx, fy)
            )
        }
        // Bold crisscrossed dark ink fracture web resembling fused boulders (Chibaku Tensei!)
        val cracks = listOf(
            listOf(Offset(-0.92f, -0.18f), Offset(-0.42f, -0.46f), Offset(0.18f, -0.34f), Offset(0.76f, -0.58f)),
            listOf(Offset(-0.88f, 0.26f), Offset(-0.28f, 0.02f), Offset(0.28f, 0.16f), Offset(0.92f, -0.06f)),
            listOf(Offset(-0.62f, 0.78f), Offset(-0.14f, 0.42f), Offset(0.46f, 0.52f), Offset(0.84f, 0.32f)),
            listOf(Offset(-0.44f, -0.88f), Offset(-0.34f, -0.36f), Offset(-0.24f, 0.12f), Offset(-0.48f, 0.72f)),
            listOf(Offset(0.14f, -0.94f), Offset(0.20f, -0.30f), Offset(0.12f, 0.28f), Offset(0.26f, 0.88f)),
            listOf(Offset(0.56f, -0.74f), Offset(0.48f, -0.14f), Offset(0.62f, 0.40f))
        )
        cracks.forEach { pts ->
            val p = Path().apply {
                moveTo(cx + pts[0].x * radius, cy + pts[0].y * radius)
                for (k in 1 until pts.size) {
                    lineTo(cx + pts[k].x * radius, cy + pts[k].y * radius)
                }
            }
            drawPath(p, color = PlanetInk.copy(alpha = 0.88f * alpha), style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        }
        // Fine dark underside hatch lines
        for (h in -3..3) {
            val hx = cx + h * radius * 0.22f
            drawLine(
                color = PlanetInk.copy(alpha = 0.52f * alpha),
                start = Offset(hx - 6f, cy + radius * 0.50f),
                end = Offset(hx + 10f, cy + radius * 0.90f),
                strokeWidth = 1.6f
            )
        }
        // Crisp sunlit upper-right rim crescent
        drawArc(
            color = DustCream.copy(alpha = 0.72f * alpha),
            startAngle = -85f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = Offset(cx - radius + 2f, cy - radius + 2f),
            size = Size(radius * 2f - 4f, radius * 2f - 4f),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round)
        )
    }

    // Bold dark manga outer rim
    drawCircle(
        color = PlanetInk.copy(alpha = alpha),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = 3.2f)
    )

    // Stylized horizontal cream cloud band slicing cleanly across the sphere (Image 2 signature!)
    drawStylizedCloudBand(cx + radius * 0.28f, cy + radius * 0.14f, radius * 1.18f, radius * 0.34f, alpha * 0.95f)
}

private fun DrawScope.drawCraterDustPlume(
    cx: Float,
    cy: Float,
    radius: Float,
    progress: Float,
    fade: Float,
    seed: Float
) {
    // 1. Rear jagged dark ink-hatched rock crater rim ridges
    val ridgeCount = 6
    for (i in 0 until ridgeCount) {
        val t = (i / (ridgeCount - 1f)) - 0.5f
        val rx = cx + t * radius * 1.55f
        val rw = radius * 0.34f
        val rh = radius * (0.34f + (if (i % 2 == 0) 0.16f else 0.04f)) * (0.65f + progress * 0.45f)
        val ridge = Path().apply {
            moveTo(rx - rw, cy + 10f)
            lineTo(rx - rw * 0.25f, cy - rh * 0.76f)
            lineTo(rx + (sin(seed + i) * 6f), cy - rh)
            lineTo(rx + rw * 0.35f, cy - rh * 0.62f)
            lineTo(rx + rw, cy + 10f)
            close()
        }
        drawPath(ridge, color = if (i % 2 == 0) PlanetMid.copy(alpha = 0.88f * fade) else PlanetDark.copy(alpha = 0.88f * fade))
        // Diagonal ink hatch lines across the rock wall
        for (h in 0..2) {
            val hy = cy - rh * (0.18f + h * 0.22f)
            drawLine(
                color = PlanetInk.copy(alpha = 0.68f * fade),
                start = Offset(rx - rw * 0.42f, hy + 8f),
                end = Offset(rx + rw * 0.34f, hy - 6f),
                strokeWidth = 1.5f
            )
        }
        drawPath(ridge, color = PlanetInk.copy(alpha = 0.92f * fade), style = Stroke(width = 2.1f, join = StrokeJoin.Round))
    }

    // 2. Billowing cream-gold dust plume erupting straight upward from crater center (Image 2!)
    val plumeH = radius * (0.58f + progress * 0.95f)
    val plumeW = radius * (0.62f + progress * 0.36f)
    val plumePath = Path().apply {
        moveTo(cx - plumeW, cy + 12f)
        cubicTo(cx - plumeW * 0.88f, cy - plumeH * 0.38f, cx - plumeW * 0.45f, cy - plumeH * 0.52f, cx - plumeW * 0.28f, cy - plumeH * 0.74f)
        cubicTo(cx - plumeW * 0.14f, cy - plumeH * 1.12f, cx + plumeW * 0.14f, cy - plumeH * 1.12f, cx + plumeW * 0.26f, cy - plumeH * 0.76f)
        cubicTo(cx + plumeW * 0.48f, cy - plumeH * 0.48f, cx + plumeW * 0.88f, cy - plumeH * 0.34f, cx + plumeW, cy + 12f)
        close()
    }
    drawPath(
        plumePath,
        brush = Brush.verticalGradient(
            listOf(DustCream.copy(alpha = 0.96f * fade), DustWarm.copy(alpha = 0.88f * fade)),
            startY = cy - plumeH,
            endY = cy + 14f
        )
    )
    drawPath(plumePath, color = PlanetMid.copy(alpha = 0.48f * fade), style = Stroke(width = 1.8f, join = StrokeJoin.Round))

    // Billowing rounded puff lobes along the plume flanks
    for (p in -2..2) {
        val px = cx + p * plumeW * 0.34f
        val py = cy - (if (p == 0) plumeH * 0.42f else plumeH * 0.22f) + abs(p) * 6f
        drawCircle(
            color = DustCream.copy(alpha = 0.82f * fade),
            radius = radius * (0.20f - abs(p) * 0.025f) * (0.85f + progress * 0.35f),
            center = Offset(px, py)
        )
    }
}

internal fun DrawScope.drawMeteor2D(m: MeteorSnapshot, time: Float) {
    val prog = (1f - (m.delayRemaining / m.maxDelay.coerceAtLeast(0.01f))).coerceIn(0f, 1f)
    val r = m.radius

    // 1. Crisp ochre-cream ground impact telegraph circle + growing shadow underneath planetoid
    drawOval(
        color = PlanetDark.copy(alpha = 0.20f + prog * 0.38f),
        topLeft = Offset(m.targetX - r * (0.55f + prog * 0.45f), m.targetY - r * 0.62f * (0.55f + prog * 0.45f)),
        size = Size(r * 2f * (0.55f + prog * 0.45f), r * 1.24f * (0.55f + prog * 0.45f))
    )
    drawOval(
        color = PlanetOchre.copy(alpha = 0.14f + prog * 0.22f),
        topLeft = Offset(m.targetX - r, m.targetY - r * 0.66f),
        size = Size(r * 2f, r * 1.32f)
    )
    drawOval(
        color = DustCream.copy(alpha = 0.85f + prog * 0.15f),
        topLeft = Offset(m.targetX - r, m.targetY - r * 0.66f),
        size = Size(r * 2f, r * 1.32f),
        style = Stroke(width = 3.2f)
    )
    // Shrinking inner ring locking onto 0.5s impact timing
    val innerScale = (1f - prog).coerceIn(0.08f, 1f)
    drawOval(
        color = SenjuOchre.copy(alpha = 0.92f),
        topLeft = Offset(m.targetX - r * innerScale, m.targetY - r * 0.66f * innerScale),
        size = Size(r * 2f * innerScale, r * 1.32f * innerScale),
        style = Stroke(width = 2.8f)
    )

    // 2. Massive Chibaku Tensei cracked mosaic planetoid descending from sky with cloud band & falling debris!
    val fallHeight = (1f - prog) * 350f + 26f
    val bx = m.targetX + (1f - prog) * 90f
    val by = m.targetY - fallHeight
    // Subtle atmospheric descent streak behind the planetoid
    drawLine(
        brush = Brush.linearGradient(
            listOf(Color.Transparent, DustWarm.copy(alpha = 0.36f), DustCream.copy(alpha = 0.62f)),
            start = Offset(bx + 44f, by - 120f),
            end = Offset(bx, by)
        ),
        start = Offset(bx + 44f, by - 120f),
        end = Offset(bx, by),
        strokeWidth = 36f + prog * 18f,
        cap = StrokeCap.Round
    )
    val planetRadius = 40f + prog * 12f
    drawChibakuPlanetoid(bx, by, planetRadius, time * 1.4f + m.id, alpha = 0.96f, time = time + m.id)
}

internal fun DrawScope.drawHoaThanAura2D(player: PlayerState, time: Float) {
    val remainRatio = (player.hoaThanTimer / player.hoaThanMaxTimer.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
    val pulse = 0.5f + 0.5f * sin(time * 7.5f)
    val px = player.x
    val py = player.y
    val haloPivotY = py - 8f

    // 1. Deep navy-slate spiritual backdrop aura so golden-ochre Senju arms pop vividly (Image 1!)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                SenjuBackdrop.copy(alpha = 0.56f),
                SenjuShadow.copy(alpha = 0.24f + pulse * 0.08f),
                Color.Transparent
            ),
            center = Offset(px, haloPivotY - 38f),
            radius = 152f + pulse * 6f
        ),
        radius = 152f + pulse * 6f,
        center = Offset(px, haloPivotY - 38f)
    )

    // 2. Grounded earth-gold countdown ring showing Hóa Thần remaining duration
    val ringR = 64f + pulse * 5f
    drawOval(
        brush = Brush.radialGradient(
            listOf(SenjuGold.copy(alpha = 0.26f), SenjuShadow.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(px, py + 10f),
            radius = ringR * 1.32f
        ),
        topLeft = Offset(px - ringR * 1.32f, py - ringR * 0.70f),
        size = Size(ringR * 2.64f, ringR * 1.48f)
    )
    drawArc(
        color = SenjuInk.copy(alpha = 0.70f),
        startAngle = -90f,
        sweepAngle = 360f * remainRatio,
        useCenter = false,
        topLeft = Offset(px - ringR, py - ringR * 0.62f + 12f),
        size = Size(ringR * 2f, ringR * 1.24f),
        style = Stroke(width = 7.5f, cap = StrokeCap.Round)
    )
    drawArc(
        color = SenjuRim.copy(alpha = 0.94f),
        startAngle = -90f,
        sweepAngle = 360f * remainRatio,
        useCenter = false,
        topLeft = Offset(px - ringR, py - ringR * 0.62f + 12f),
        size = Size(ringR * 2f, ringR * 1.24f),
        style = Stroke(width = 4.0f, cap = StrokeCap.Round)
    )

    // 3. Shinsu Senju Thousand-Armed Golden-Ochre Sunburst Fan behind Kael!
    val armFanAngles = -80f..80f
    // Outer tallest row (11 carved open-palm arms fanning wide across -80°..+80°)
    val outerCount = 11
    for (i in 0 until outerCount) {
        val frac = i / (outerCount - 1f)
        val deg = armFanAngles.start + frac * (armFanAngles.endInclusive - armFanAngles.start)
        val sway = sin(time * 3.2f + i * 0.7f) * 2.2f
        val rad = Math.toRadians((deg - 90f).toDouble())
        val startR = 62f
        val bx = px + cos(rad).toFloat() * startR
        val by = haloPivotY + sin(rad).toFloat() * startR
        drawSenjuArm(
            baseX = bx,
            baseY = by,
            angleDeg = deg + sway,
            length = 72f + pulse * 4f,
            width = 11.5f,
            alpha = 0.92f,
            flipThumb = deg > 0f,
            variantSeed = i
        )
    }
    // Inner shorter dense row (9 carved open-palm arms staggered between outer row)
    val innerCount = 9
    for (i in 0 until innerCount) {
        val frac = i / (innerCount - 1f)
        val deg = -72f + frac * 144f
        val sway = sin(time * 3.8f + i * 0.9f + 1.0f) * 1.6f
        val rad = Math.toRadians((deg - 90f).toDouble())
        val startR = 54f
        val bx = px + cos(rad).toFloat() * startR
        val by = haloPivotY + sin(rad).toFloat() * startR
        drawSenjuArm(
            baseX = bx,
            baseY = by,
            angleDeg = deg + sway,
            length = 48f + pulse * 3f,
            width = 10.5f,
            alpha = 0.96f,
            flipThumb = deg > 0f,
            variantSeed = i + 4
        )
    }

    // 4. Majestic carved golden-ochre sunburst halo arch ring behind the deity bust
    val archR = 62f
    drawArc(
        color = SenjuOchre.copy(alpha = 0.34f),
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = true,
        topLeft = Offset(px - archR, haloPivotY - archR),
        size = Size(archR * 2f, archR * 2f)
    )
    // Radial hatch rays inside halo disk
    for (r in 0..8) {
        val deg = -78f + r * 19.5f
        val rad = Math.toRadians((deg - 90f).toDouble())
        drawLine(
            color = SenjuInk.copy(alpha = 0.38f),
            start = Offset(px + cos(rad).toFloat() * 18f, haloPivotY + sin(rad).toFloat() * 18f),
            end = Offset(px + cos(rad).toFloat() * (archR - 4f), haloPivotY + sin(rad).toFloat() * (archR - 4f)),
            strokeWidth = 1.4f
        )
    }
    drawArc(
        color = SenjuInk.copy(alpha = 0.92f),
        startAngle = 188f,
        sweepAngle = 164f,
        useCenter = false,
        topLeft = Offset(px - archR, haloPivotY - archR),
        size = Size(archR * 2f, archR * 2f),
        style = Stroke(width = 12f, cap = StrokeCap.Butt)
    )
    drawArc(
        color = SenjuOchre.copy(alpha = 0.94f),
        startAngle = 188f,
        sweepAngle = 164f,
        useCenter = false,
        topLeft = Offset(px - archR, haloPivotY - archR),
        size = Size(archR * 2f, archR * 2f),
        style = Stroke(width = 7.6f, cap = StrokeCap.Butt)
    )

    // 5. Monumental serene carved deity bust + topknot crown framing Kael's silhouette
    val headY = py - 56f
    // Draped monk-collar shoulders rising behind Kael
    val shoulders = Path().apply {
        moveTo(px - 36f, py + 12f)
        lineTo(px - 32f, py - 24f)
        lineTo(px - 16f, py - 34f)
        lineTo(px + 16f, py - 34f)
        lineTo(px + 32f, py - 24f)
        lineTo(px + 36f, py + 12f)
        close()
    }
    drawPath(shoulders, color = SenjuOchre.copy(alpha = 0.72f))
    drawPath(shoulders, color = SenjuInk.copy(alpha = 0.88f), style = Stroke(width = 2.4f, join = StrokeJoin.Round))
    // Diagonal draped collar fold lines
    drawLine(SenjuInk.copy(alpha = 0.72f), Offset(px - 15f, py - 32f), Offset(px + 8f, py + 4f), strokeWidth = 1.8f)
    drawLine(SenjuInk.copy(alpha = 0.72f), Offset(px + 14f, py - 32f), Offset(px + 14f, py + 8f), strokeWidth = 1.8f)

    // Carved serene Buddha head + elongated ears + topknot bun crown
    val headPath = Path().apply {
        moveTo(px - 13f, headY - 12f)
        lineTo(px + 13f, headY - 12f)
        lineTo(px + 14f, headY + 4f)
        lineTo(px + 7f, headY + 18f)
        lineTo(px - 7f, headY + 18f)
        lineTo(px - 14f, headY + 4f)
        close()
    }
    drawPath(headPath, color = SenjuGold.copy(alpha = 0.90f))
    drawPath(headPath, color = SenjuInk.copy(alpha = 0.92f), style = Stroke(width = 2.1f, join = StrokeJoin.Round))
    // Elongated statue ears
    for (side in -1..1 step 2) {
        drawOval(
            color = SenjuOchre.copy(alpha = 0.92f),
            topLeft = Offset(px + side * 14f - 2.5f, headY - 6f),
            size = Size(5f, 16f)
        )
        drawOval(
            color = SenjuInk.copy(alpha = 0.92f),
            topLeft = Offset(px + side * 14f - 2.5f, headY - 6f),
            size = Size(5f, 16f),
            style = Stroke(width = 1.4f)
        )
    }
    // Topknot hair bun + carved bead crown circlet
    drawCircle(color = SenjuOchre.copy(alpha = 0.94f), radius = 8.5f, center = Offset(px, headY - 21f))
    drawCircle(color = SenjuInk.copy(alpha = 0.94f), radius = 8.5f, center = Offset(px, headY - 21f), style = Stroke(width = 1.8f))
    for (b in -2..2) {
        drawCircle(color = SenjuRim, radius = 2.2f, center = Offset(px + b * 5.2f, headY - 12.5f))
        drawCircle(color = SenjuInk, radius = 2.2f, center = Offset(px + b * 5.2f, headY - 12.5f), style = Stroke(width = 1.0f))
    }
    // Serene closed eyes + vertical chin carving
    drawLine(SenjuInk, Offset(px - 8f, headY), Offset(px - 2f, headY + 2.5f), strokeWidth = 1.6f)
    drawLine(SenjuInk, Offset(px + 8f, headY), Offset(px + 2f, headY + 2.5f), strokeWidth = 1.6f)
    drawLine(SenjuInk, Offset(px - 3f, headY + 12f), Offset(px + 3f, headY + 12f), strokeWidth = 1.5f)
}

// ── Guardian Tree Palette (from user reference: magical-tree-guardian) ───────
private val GuardianBarkInk = Color(0xFF231510)
private val GuardianBarkDeep = Color(0xFF472C22)
private val GuardianBarkMid = Color(0xFF7B5032)
private val GuardianBarkWarm = Color(0xFFB58045)
private val GuardianBarkSun = Color(0xFFE6BE6B)
private val GuardianDuskHalo = Color(0xFF2E2744)
private val GuardianCanopyDeep = Color(0xFF213C24)
private val GuardianCanopyMid = Color(0xFF4A782D)
private val GuardianCanopyMoss = Color(0xFF8DBA47)
private val GuardianCanopySun = Color(0xFFDCEB70)
private val GuardianCanopyGlow = Color(0xFFF3F8A6)
private val GuardianWispCyan = Color(0xFF47D8FF)
private val GuardianWispCore = Color(0xFFE8FCFF)
private val GuardianPetalLight = Color(0xFFFFDCE9)
private val GuardianPetalMid = Color(0xFFF5A9C6)
private val GuardianSunbeam = Color(0xFFFFEC8B)

private fun DrawScope.drawGuardianSakuraPetal(
    cx: Float,
    cy: Float,
    size: Float,
    angleDeg: Float,
    alpha: Float
) {
    rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
        val petal = Path().apply {
            moveTo(cx, cy + size * 0.9f)
            cubicTo(cx - size * 0.85f, cy + size * 0.25f, cx - size * 0.72f, cy - size * 0.75f, cx - size * 0.14f, cy - size * 0.88f)
            lineTo(cx, cy - size * 0.56f)
            lineTo(cx + size * 0.14f, cy - size * 0.88f)
            cubicTo(cx + size * 0.72f, cy - size * 0.75f, cx + size * 0.85f, cy + size * 0.25f, cx, cy + size * 0.9f)
            close()
        }
        drawPath(petal, color = GuardianPetalLight.copy(alpha = alpha.coerceIn(0f, 1f)))
        drawPath(petal, color = GuardianPetalMid.copy(alpha = (alpha * 0.45f).coerceIn(0f, 1f)), style = Stroke(width = 0.9f))
    }
}

private fun DrawScope.drawGuardianLeafCluster(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    sunStrength: Float,
    fade: Float,
    seed: Int
) {
    if (rx <= 2f || ry <= 2f) return
    val lobes = 9
    // Deep forest underside silhouette
    val basePath = Path().apply {
        for (i in 0 until lobes) {
            val a = (i / lobes.toFloat()) * (PI * 2f).toFloat()
            val wobble = 0.84f + 0.18f * sin(a * 3f + seed * 1.7f)
            val lx = cx + cos(a) * rx * wobble
            val ly = cy + sin(a) * ry * wobble + ry * 0.10f
            val rSub = rx * (0.34f + 0.08f * cos(a * 2f + seed))
            addOval(Rect(lx - rSub, ly - rSub * 0.78f, lx + rSub, ly + rSub * 0.78f))
        }
    }
    drawPath(basePath, color = GuardianCanopyDeep.copy(alpha = 0.95f * fade))

    // Rich olive-emerald middle tufts
    val midPath = Path().apply {
        for (i in 0 until 7) {
            val a = (i / 7f) * (PI * 2f).toFloat() + 0.35f
            val lx = cx + cos(a) * rx * 0.66f - rx * 0.05f
            val ly = cy + sin(a) * ry * 0.60f - ry * 0.04f
            val rSub = rx * (0.31f + 0.07f * sin(a * 3f + seed))
            addOval(Rect(lx - rSub, ly - rSub * 0.74f, lx + rSub, ly + rSub * 0.74f))
        }
    }
    drawPath(midPath, color = GuardianCanopyMid.copy(alpha = 0.94f * fade))

    // Sunlit moss-green upper-left crowns
    val mossPath = Path().apply {
        for (i in 0 until 5) {
            val t = i / 4f
            val lx = cx - rx * (0.58f - t * 0.85f)
            val ly = cy - ry * (0.14f + 0.44f * sin(t * PI.toFloat()))
            val rSub = rx * (0.28f - 0.04f * t)
            addOval(Rect(lx - rSub, ly - rSub * 0.70f, lx + rSub, ly + rSub * 0.70f))
        }
    }
    drawPath(mossPath, color = GuardianCanopyMoss.copy(alpha = (0.76f + sunStrength * 0.22f) * fade))

    // Bright dappled chartreuse-yellow highlights catching top-left sunbeams
    if (sunStrength > 0.15f) {
        for (i in 0 until 4) {
            val t = i / 3f
            val lx = cx - rx * (0.48f - t * 0.56f)
            val ly = cy - ry * (0.28f + 0.30f * sin(t * PI.toFloat()))
            val rSub = rx * (0.20f - 0.025f * i) * (0.8f + sunStrength * 0.3f)
            drawCircle(
                color = lerp(GuardianCanopySun, GuardianCanopyGlow, (sunStrength - 0.2f).coerceIn(0f, 1f)).copy(alpha = 0.88f * sunStrength * fade),
                radius = rSub,
                center = Offset(lx, ly)
            )
        }
    }
}

private fun DrawScope.drawGuardianButterfly(
    cx: Float,
    cy: Float,
    size: Float,
    time: Float,
    seed: Float,
    fade: Float
) {
    val flap = 0.55f + 0.45f * abs(sin(time * 9.5f + seed))
    // Soft luminous cyan halo
    drawCircle(
        brush = Brush.radialGradient(
            listOf(GuardianWispCyan.copy(alpha = 0.62f * fade), Color.Transparent),
            center = Offset(cx, cy),
            radius = size * 2.4f
        ),
        radius = size * 2.4f,
        center = Offset(cx, cy)
    )
    // 4 fluttering spirit wings
    val wingW = size * 0.95f * flap
    val wingH = size * 0.72f
    for (side in -1..1 step 2) {
        drawOval(
            color = GuardianWispCyan.copy(alpha = 0.90f * fade),
            topLeft = Offset(cx + (if (side < 0) -wingW * 1.15f else wingW * 0.15f), cy - wingH * 1.05f),
            size = Size(wingW, wingH)
        )
        drawOval(
            color = GuardianWispCyan.copy(alpha = 0.80f * fade),
            topLeft = Offset(cx + (if (side < 0) -wingW * 0.92f else wingW * 0.12f), cy + wingH * 0.06f),
            size = Size(wingW * 0.8f, wingH * 0.78f)
        )
    }
    drawCircle(color = GuardianWispCore.copy(alpha = fade), radius = size * 0.34f, center = Offset(cx, cy))
}

internal fun DrawScope.drawMocGreatTree2D(tree: MocGreatTreeEntity, enemies: List<EnemyEntity>, time: Float) {
    val age = tree.maxLife - tree.life
    val rawGrow = (age / 0.26f).coerceIn(0f, 1f)
    // Elastic sprout curve for weighty impact
    val grow = 1f - (1f - rawGrow) * (1f - rawGrow) * (1f - rawGrow)
    val fade = (tree.life / 0.55f).coerceIn(0f, 1f)
    val cx = tree.x
    val cy = tree.y
    val sway = sin(time * 1.9f + tree.id) * 4.5f

    // 1. Gameplay bind-radius moss aura & dashed ring
    drawCircle(
        brush = Brush.radialGradient(
            listOf(GuardianCanopyMoss.copy(alpha = 0.22f * fade), GuardianCanopyDeep.copy(alpha = 0.12f * fade), Color.Transparent),
            center = Offset(cx, cy), radius = tree.radius
        ),
        radius = tree.radius, center = Offset(cx, cy)
    )
    drawCircle(
        color = FoliageBright.copy(alpha = 0.44f * fade),
        radius = tree.radius, center = Offset(cx, cy),
        style = Stroke(width = 3.0f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), phase = -time * 40f))
    )

    // 2. Soft twilight indigo depth halo behind the tree so golden bark & face pop on any map
    drawCircle(
        brush = Brush.radialGradient(
            listOf(GuardianDuskHalo.copy(alpha = 0.34f * fade), Color.Transparent),
            center = Offset(cx, cy - 115f * grow),
            radius = 165f * grow + 10f
        ),
        radius = 165f * grow + 10f,
        center = Offset(cx, cy - 115f * grow)
    )

    // 3. Animated writhing emerald vines latching onto every bound enemy
    for (enemyId in tree.boundEnemyIds) {
        val e = enemies.firstOrNull { it.id == enemyId && it.hp > 0f } ?: continue
        val mx = (cx + e.x) * 0.5f + sin(time * 7f + enemyId) * 20f
        val my = (cy + e.y) * 0.5f - 18f + cos(time * 6f + enemyId) * 14f
        val vine = Path().apply {
            moveTo(cx, cy - 6f)
            quadraticTo(mx, my, e.x, e.y - 6f)
        }
        drawPath(vine, color = GuardianBarkInk.copy(alpha = 0.85f * fade), style = Stroke(width = 11f * fade, cap = StrokeCap.Round))
        drawPath(vine, color = GuardianCanopyMid.copy(alpha = 0.94f * fade), style = Stroke(width = 6.5f * fade, cap = StrokeCap.Round))
        drawPath(vine, color = FoliageBright.copy(alpha = 0.82f * fade), style = Stroke(width = 2.5f * fade, cap = StrokeCap.Round))
    }

    // 4. Sweeping buttress roots & grounded forest moss
    val trunkH = 228f * grow
    val baseW = 54f * grow
    val topW = 20f * grow

    // Back side grass shadow bed
    drawOval(
        color = GuardianCanopyDeep.copy(alpha = 0.65f * fade),
        topLeft = Offset(cx - 122f * grow, cy - 8f),
        size = Size(244f * grow, 44f * grow)
    )

    // Sweeping boughs behind canopy (startFrac, dir, reach, rise, thick)
    val boughDefs = listOf(
        floatArrayOf(0.56f, -1f, 96f, 48f, 20f),
        floatArrayOf(0.52f, 1f, 98f, 40f, 21f),
        floatArrayOf(0.70f, -1f, 122f, 64f, 15f),
        floatArrayOf(0.68f, 1f, 112f, 58f, 14f),
        floatArrayOf(0.84f, -1f, 78f, 56f, 11f),
        floatArrayOf(0.82f, 1f, 80f, 54f, 11f)
    )
    for (boughDef in boughDefs) {
        val startFrac = boughDef[0]
        val dir = boughDef[1]
        val reach = boughDef[2] * grow
        val rise = boughDef[3] * grow
        val thick = boughDef[4] * grow
        val sx = cx + dir * (baseW * (0.42f - startFrac * 0.14f))
        val sy = cy - trunkH * startFrac
        val ex = sx + dir * reach + sway * (0.45f + startFrac * 0.5f)
        val ey = sy - rise
        val bough = Path().apply {
            moveTo(sx, sy + thick * 0.55f)
            quadraticTo(sx + dir * reach * 0.45f, sy - rise * 0.18f + thick * 0.35f, ex, ey)
            quadraticTo(sx + dir * reach * 0.46f, sy - rise * 0.48f - thick * 0.25f, sx, sy - thick * 0.55f)
            close()
        }
        drawPath(bough, color = if (dir < 0f) GuardianBarkWarm.copy(alpha = fade) else GuardianBarkMid.copy(alpha = fade))
        // Highlight strip along sunlit top edge
        drawLine(
            color = if (dir < 0f) GuardianBarkSun.copy(alpha = 0.72f * fade) else GuardianBarkWarm.copy(alpha = 0.45f * fade),
            start = Offset(sx, sy - thick * 0.30f),
            end = Offset(ex - dir * 8f * grow, ey + 2f * grow),
            strokeWidth = (thick * 0.24f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round
        )
        drawPath(bough, color = GuardianBarkInk.copy(alpha = 0.90f * fade), style = Stroke(width = 2.6f, join = StrokeJoin.Round))
    }

    // 5. Massive flared buttress roots spreading wide across ground
    val rootAngles = listOf(
        Triple(-128f, 26f, 22f),
        Triple(-86f, 34f, 19f),
        Triple(-44f, 36f, 16f),
        Triple(0f, 34f, 14f),
        Triple(46f, 36f, 16f),
        Triple(88f, 33f, 20f),
        Triple(130f, 25f, 22f)
    )
    for ((endOx, endOy, rootW) in rootAngles) {
        val tx = cx + endOx * grow
        val ty = cy + endOy * grow
        val startOx = (endOx * 0.28f) * grow
        val rootPath = Path().apply {
            moveTo(cx + startOx - rootW * 0.58f * grow, cy - 38f * grow)
            quadraticTo(cx + endOx * 0.45f * grow, cy - 4f * grow, tx - rootW * 0.36f * grow, ty)
            quadraticTo(tx, ty + 8f * grow, tx + rootW * 0.36f * grow, ty)
            quadraticTo(cx + endOx * 0.54f * grow, cy + 12f * grow, cx + startOx + rootW * 0.58f * grow, cy - 32f * grow)
            close()
        }
        drawPath(
            rootPath,
            brush = Brush.horizontalGradient(
                listOf(
                    if (endOx <= 0f) GuardianBarkSun.copy(alpha = 0.95f * fade) else GuardianBarkWarm.copy(alpha = fade),
                    GuardianBarkMid.copy(alpha = fade),
                    GuardianBarkDeep.copy(alpha = 0.96f * fade)
                ),
                startX = minOf(cx + startOx, tx) - 18f,
                endX = maxOf(cx + startOx, tx) + 18f
            )
        )
        drawPath(rootPath, color = GuardianBarkInk.copy(alpha = 0.92f * fade), style = Stroke(width = 2.6f, join = StrokeJoin.Round))
    }

    // 6. Towering tapered Guardian Trunk with golden-left sunlight & striated bark
    val trunk = Path().apply {
        moveTo(cx - baseW * 1.18f, cy + 18f * grow)
        cubicTo(
            cx - baseW * 0.80f, cy - trunkH * 0.28f,
            cx - baseW * 0.62f, cy - trunkH * 0.62f,
            cx - topW + sway * 0.35f, cy - trunkH
        )
        lineTo(cx + topW + sway * 0.35f, cy - trunkH)
        cubicTo(
            cx + baseW * 0.62f, cy - trunkH * 0.62f,
            cx + baseW * 0.80f, cy - trunkH * 0.28f,
            cx + baseW * 1.18f, cy + 18f * grow
        )
        close()
    }
    drawPath(
        trunk,
        brush = Brush.horizontalGradient(
            listOf(
                GuardianBarkSun.copy(alpha = 0.96f * fade),
                GuardianBarkWarm.copy(alpha = 0.98f * fade),
                GuardianBarkMid.copy(alpha = 0.98f * fade),
                GuardianBarkDeep.copy(alpha = 0.98f * fade)
            ),
            startX = cx - baseW,
            endX = cx + baseW
        )
    )
    // Vertical bark striations curving upward toward the canopy
    for (r in -4..4) {
        val f = r / 4.5f
        val linePath = Path().apply {
            moveTo(cx + f * baseW * 0.95f, cy + 14f * grow)
            quadraticTo(
                cx + f * baseW * 0.56f, cy - trunkH * 0.44f,
                cx + f * topW * 0.88f + sway * 0.32f, cy - trunkH * 0.94f
            )
        }
        drawPath(
            linePath,
            color = (if (r < 0) GuardianBarkInk.copy(alpha = 0.46f * fade) else GuardianBarkInk.copy(alpha = 0.66f * fade)),
            style = Stroke(width = if (abs(r) == 2) 2.2f else 1.4f, cap = StrokeCap.Round)
        )
    }
    drawPath(trunk, color = GuardianBarkInk.copy(alpha = 0.95f * fade), style = Stroke(width = 3.2f, join = StrokeJoin.Round))

    // 7. Grass tufts along the root base
    for (g in -5..5) {
        val gx = cx + g * 20f * grow
        val gy = cy + 20f * grow + abs(g) * 1.4f * grow
        val gh = (12f + (abs(g * 3) % 4) * 3.5f) * grow
        drawLine(
            color = if (g <= 1) GuardianCanopyMoss.copy(alpha = fade) else GuardianCanopyMid.copy(alpha = fade),
            start = Offset(gx, gy + 4f),
            end = Offset(gx + (if (g % 2 == 0) -4f else 4f) * grow, gy - gh),
            strokeWidth = 3.4f * grow,
            cap = StrokeCap.Round
        )
    }

    // 9. Lush scalloped multi-tier canopy (matching sunlit top-left Ghibli crown!)
    val canopyY = cy - trunkH + 14f * grow
    val tiers = listOf(
        // (offsetX, offsetY, rx, ry, sunStrength)
        Triple(-108f, 66f, 44f to 28f) to 0.72f,
        Triple(104f, 64f, 46f to 28f) to 0.28f,
        Triple(-76f, 18f, 52f to 34f) to 0.85f,
        Triple(76f, 22f, 50f to 32f) to 0.42f,
        Triple(-42f, -20f, 58f to 40f) to 0.98f,
        Triple(42f, -14f, 56f to 38f) to 0.56f,
        Triple(0f, -44f, 68f to 46f) to 0.92f
    )
    tiers.forEachIndexed { idx, (posAndSize, sun) ->
        val (ox, oy, radii) = posAndSize
        val (rx, ry) = radii
        drawGuardianLeafCluster(
            cx = cx + ox * grow + sway * (0.6f + (idx % 3) * 0.25f),
            cy = canopyY + oy * grow,
            rx = rx * grow,
            ry = ry * grow,
            sunStrength = sun,
            fade = fade,
            seed = tree.id + idx * 7
        )
    }

    // 10. Diagonal golden sunbeams slanting from upper-left across the canopy & face
    for (b in 0 until 3) {
        val bx = cx - (96f - b * 54f) * grow + sway * 0.3f
        val beamW = (26f + b * 8f) * grow
        val beam = Path().apply {
            moveTo(bx, canopyY - 82f * grow)
            lineTo(bx + beamW, canopyY - 82f * grow)
            lineTo(bx + beamW + 138f * grow, cy - 10f * grow)
            lineTo(bx + 114f * grow, cy - 10f * grow)
            close()
        }
        drawPath(
            beam,
            brush = Brush.verticalGradient(
                listOf(
                    GuardianSunbeam.copy(alpha = (0.18f - b * 0.03f) * fade),
                    GuardianSunbeam.copy(alpha = 0.05f * fade),
                    Color.Transparent
                ),
                startY = canopyY - 82f * grow,
                endY = cy
            )
        )
    }

    // 10. Four glowing cyan-blue spirit butterflies fluttering in the upper boughs
    val wisps = listOf(
        Triple(-26f, -158f, 7.5f),
        Triple(28f, -138f, 7.0f),
        Triple(72f, -108f, 6.2f),
        Triple(-72f, -118f, 5.8f)
    )
    wisps.forEachIndexed { idx, (wx, wy, sz) ->
        val flutterX = sin(time * 2.1f + idx * 1.9f) * 10f
        val flutterY = cos(time * 2.8f + idx * 1.4f) * 7f
        drawGuardianButterfly(
            cx = cx + wx * grow + sway * 0.5f + flutterX,
            cy = cy + wy * grow + flutterY,
            size = sz * grow,
            time = time,
            seed = idx * 2.3f,
            fade = fade
        )
    }

    // 13. Drifting pink sakura petals around the canopy, face, and scattered on the ground
    for (p in 0 until 16) {
        val phase = (time * (0.42f + (p % 4) * 0.12f) + p * 0.37f) % 1f
        val baseAngle = (p * 47f) % 360f
        val startX = cx + ((p % 7) - 3) * 34f * grow
        val driftX = sin(time * 1.6f + p * 1.3f) * 24f + phase * 36f
        val px = startX + driftX
        val py = (canopyY - 26f * grow) + phase * (trunkH + 64f * grow)
        drawGuardianSakuraPetal(
            cx = px,
            cy = py,
            size = (4.2f + (p % 3) * 1.4f) * grow,
            angleDeg = (baseAngle + time * (52f + (p % 3) * 24f)) % 360f,
            alpha = (0.90f * fade) * (1f - phase * 0.25f)
        )
    }
    // Fallen pink petals resting on the mossy ground
    for (f in -4..4) {
        drawGuardianSakuraPetal(
            cx = cx + f * 23f * grow + (if (f % 2 == 0) 6f else -5f),
            cy = cy + 26f * grow + abs(f % 3) * 6f * grow,
            size = 4.6f * grow,
            angleDeg = f * 38f,
            alpha = 0.85f * fade
        )
    }
}

internal fun DrawScope.drawWindVortexDome2D(player: PlayerState, time: Float) {
    val px = player.x
    val py = player.y
    val r = player.windVortexRadius
    val ratio = player.windVortexRatio

    // Translucent emerald-cyan dome volume
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFF6EE7B7).copy(alpha = 0.16f + ratio * 0.12f), Color(0xFF10B981).copy(alpha = 0.30f + ratio * 0.16f), Color.Transparent),
            center = Offset(px, py), radius = r * 1.06f
        ),
        radius = r * 1.06f, center = Offset(px, py)
    )
    // Rim ring where pulled enemies are pinned & controlled
    drawCircle(
        color = Color(0xFF34D399).copy(alpha = 0.88f),
        radius = r * 0.84f, center = Offset(px, py),
        style = Stroke(width = 5.5f + ratio * 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 14f), phase = -time * 240f))
    )
    // Outer spinning dome shell
    drawCircle(
        color = Color(0xFFA7F3D0).copy(alpha = 0.90f),
        radius = r, center = Offset(px, py),
        style = Stroke(width = 3.5f + ratio * 2.5f)
    )
    // Swirling orbital wind ribbons inside the dome
    for (i in 0 until 3) {
        val deg = (if (i % 2 == 0) 1f else -1f) * time * (190f + i * 45f) + i * 120f
        val rx = r * (0.42f + i * 0.20f)
        val ry = rx * 0.42f
        rotate(degrees = deg, pivot = Offset(px, py)) {
            drawArc(
                color = Color(0xFFD1FAE5).copy(alpha = 0.72f),
                startAngle = 0f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(px - rx, py - ry), size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 4.2f, cap = StrokeCap.Round)
            )
        }
    }
}

internal fun DrawScope.drawLoiChargeVfx2D(player: PlayerState, time: Float) {
    val px = player.x
    val py = player.y - 10f
    val ratio = player.loiChargeRatio
    val r = 48f + ratio * 34f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFA855F7).copy(alpha = 0.38f + ratio * 0.2f), Color(0xFF67E8F9).copy(alpha = 0.22f), Color.Transparent),
            center = Offset(px, py), radius = r * 1.4f
        ),
        radius = r * 1.4f, center = Offset(px, py)
    )
    for (i in 0 until 5) {
        val a1 = time * 11f + i * 1.25f
        val a2 = a1 + 0.9f
        val x1 = px + cos(a1) * r
        val y1 = py + sin(a1) * r * 0.75f
        val xm = px + cos((a1 + a2) * 0.5f) * (r + 18f + sin(time * 28f + i) * 8f)
        val ym = py + sin((a1 + a2) * 0.5f) * (r * 0.75f + 12f)
        val x2 = px + cos(a2) * r
        val y2 = py + sin(a2) * r * 0.75f
        drawLine(Color(0xFFA855F7), Offset(x1, y1), Offset(xm, ym), strokeWidth = 4.2f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(xm, ym), Offset(x2, y2), strokeWidth = 2.0f, cap = StrokeCap.Round)
    }
}

internal fun DrawScope.drawLoiDanLinks2D(enemies: List<EnemyEntity>, time: Float) {
    val grouped = enemies.filter { it.hp > 0f && it.loiDanTimer > 0f && it.loiDanGroupId != 0 }
        .groupBy { it.loiDanGroupId }
    for ((_, members) in grouped) {
        if (members.size < 2) continue
        for (i in 0 until members.size - 1) {
            val a = members[i]
            val b = members[i + 1]
            val alpha = (minOf(a.loiDanTimer, b.loiDanTimer) / 1.2f).coerceIn(0.35f, 1f)
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            val nx = -dy / len
            val ny = dx / len
            val segs = 4
            val path = Path().apply {
                moveTo(a.x, a.y - 12f)
                for (s in 1 until segs) {
                    val f = s.toFloat() / segs
                    val zig = sin(time * 32f + i * 3.1f + s * 4.7f) * 14f
                    lineTo(a.x + dx * f + nx * zig, a.y - 12f + dy * f + ny * zig)
                }
                lineTo(b.x, b.y - 12f)
            }
            drawPath(path, color = Color(0xFFA855F7).copy(alpha = 0.85f * alpha), style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, color = Color(0xFFE9D5FF).copy(alpha = 0.95f * alpha), style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

internal fun DrawScope.drawThoChargeVfx2D(player: PlayerState, time: Float) {
    val px = player.x
    val py = player.y + 4f
    val ratio = player.thoChargeRatio.coerceIn(0f, 1f)
    val r = 56f + ratio * 42f
    // Rising golden spiritual pillar announcing Hóa Thần transformation
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, SenjuRim.copy(alpha = 0.24f + ratio * 0.22f), SenjuGold.copy(alpha = 0.36f + ratio * 0.28f), Color.Transparent),
            startY = py - 190f - ratio * 80f,
            endY = py + 32f
        ),
        topLeft = Offset(px - r * 0.58f, py - 190f - ratio * 80f),
        size = Size(r * 1.16f, 222f + ratio * 80f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(SenjuRim.copy(alpha = 0.42f + ratio * 0.28f), SenjuGold.copy(alpha = 0.28f + ratio * 0.18f), Color.Transparent),
            center = Offset(px, py), radius = r * 1.55f
        ),
        radius = r * 1.55f, center = Offset(px, py)
    )
    drawArc(
        color = SenjuInk.copy(alpha = 0.78f),
        startAngle = -90f,
        sweepAngle = 360f * ratio,
        useCenter = false,
        topLeft = Offset(px - r, py - r * 0.62f),
        size = Size(r * 2f, r * 1.24f),
        style = Stroke(width = 10f, cap = StrokeCap.Round)
    )
    drawArc(
        color = SenjuRim.copy(alpha = 0.98f),
        startAngle = -90f,
        sweepAngle = 360f * ratio,
        useCenter = false,
        topLeft = Offset(px - r, py - r * 0.62f),
        size = Size(r * 2f, r * 1.24f),
        style = Stroke(width = 5.4f, cap = StrokeCap.Round)
    )
    for (i in 0 until 6) {
        val a = time * 6.0f + i * (PI / 3f).toFloat()
        val ox = px + cos(a) * r * 0.95f
        val oy = py + sin(a) * r * 0.54f - ratio * 34f
        drawChibakuDebrisChunk(ox, oy, 9f + ratio * 5.5f, time * 5f + i, 0.92f)
    }
}


