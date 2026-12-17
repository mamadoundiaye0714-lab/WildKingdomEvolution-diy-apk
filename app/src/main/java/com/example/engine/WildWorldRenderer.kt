package com.example.engine

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.model.AnimalCategory
import com.example.model.CameraPerspective
import com.example.model.Ecosystem
import com.example.model.GameCatalog
import com.example.model.LifeStage
import com.example.model.Species
import com.example.model.WeatherType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private sealed interface DepthItem {
    val sortY: Float

    data class PropItem(val prop: WorldProp) : DepthItem {
        override val sortY: Float get() = prop.y
    }

    data class EntityItem(val entity: WorldEntity) : DepthItem {
        override val sortY: Float get() = entity.y
    }
}

@Composable
fun WildWorldCanvas(
    simState: WorldSimState,
    ecosystem: Ecosystem,
    playerSpecies: Species,
    animTimeSec: Float,
    playerStage: LifeStage = LifeStage.ADULT,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val isNight = simState.timeOfDayHours < 6f || simState.timeOfDayHours > 19.5f
        val isGoldenHour = (simState.timeOfDayHours in 5.5f..8f) || (simState.timeOfDayHours in 17f..20f)
        val nightBlend = when {
            simState.timeOfDayHours < 5f || simState.timeOfDayHours > 20.5f -> 0.52f
            isNight -> 0.34f
            isGoldenHour -> 0.14f
            else -> 0f
        }

        when (simState.cameraPerspective) {
            CameraPerspective.FIRST_PERSON -> {
                drawFirstPersonPerspective(simState, ecosystem, playerSpecies, animTimeSec, isNight, isGoldenHour, w, h)
            }
            CameraPerspective.THIRD_PERSON, CameraPerspective.GOD_MODE -> {
                val zoom = if (simState.cameraPerspective == CameraPerspective.GOD_MODE) 0.56f else 1.0f
                drawThirdPersonPerspective(
                    simState = simState,
                    eco = ecosystem,
                    playerSpecies = playerSpecies,
                    playerStage = playerStage,
                    animTimeSec = animTimeSec,
                    isNight = isNight,
                    isGoldenHour = isGoldenHour,
                    nightBlend = nightBlend,
                    zoom = zoom,
                    w = w,
                    h = h,
                )
            }
        }
        drawWeatherOverlay(simState.weather, simState.lightningFlash, animTimeSec, w, h)

        if (simState.scentSense) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFF2EC4B6).copy(alpha = 0.18f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.65f,
                ),
                size = Size(w, h),
            )
        }
    }
}

private fun DrawScope.drawSkyAndHorizon(
    eco: Ecosystem,
    timeOfDayHours: Float,
    animTimeSec: Float,
    horizonY: Float,
    isNight: Boolean,
    isGoldenHour: Boolean,
    w: Float,
) {
    val skyTopBase = Color(eco.skyTopColor)
    val skyHorizonBase = Color(eco.skyHorizonColor)
    val skyTop = when {
        isNight -> Color(0xFF060B16)
        isGoldenHour -> lerp(skyTopBase, Color(0xFF2C234B), 0.45f)
        else -> skyTopBase
    }
    val skyHorizon = when {
        isNight -> Color(0xFF17263D)
        isGoldenHour -> lerp(skyHorizonBase, Color(0xFFF4845F), 0.55f)
        else -> skyHorizonBase
    }

    drawRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyHorizon), startY = 0f, endY = horizonY),
        size = Size(w, horizonY),
    )

    // Twinkling stars at night
    if (isNight) {
        for (i in 0 until 26) {
            val sx = ((i * 173f + 41f) % w)
            val sy = ((i * 89f + 13f) % (horizonY * 0.78f))
            val twinkle = 0.35f + 0.55f * ((sin(animTimeSec * 2.3f + i) + 1f) * 0.5f)
            drawCircle(Color.White.copy(alpha = twinkle), radius = if (i % 4 == 0) 2.2f else 1.4f, center = Offset(sx, sy))
        }
    }

    // Sun / Moon arc
    val dayProgress = ((timeOfDayHours - 6f) / 13.5f).coerceIn(0f, 1f)
    val orbX = w * (if (isNight) ((timeOfDayHours + 6f) % 24f) / 24f else 0.12f + dayProgress * 0.76f)
    val arcElev = if (isNight) 0.35f else sin(dayProgress * PI.toFloat()).coerceIn(0.15f, 1f)
    val orbY = horizonY * (0.86f - arcElev * 0.56f)
    val orbColor = if (isNight) Color(0xFFE2E8F0) else if (isGoldenHour) Color(0xFFFF9F43) else Color(0xFFFFDF75)
    drawCircle(orbColor.copy(alpha = 0.22f), radius = 48f, center = Offset(orbX, orbY))
    drawCircle(orbColor.copy(alpha = 0.42f), radius = 28f, center = Offset(orbX, orbY))
    drawCircle(orbColor, radius = 17f, center = Offset(orbX, orbY))

    // Drifting translucent clouds
    val cloudColor = if (isNight) Color(0xFF94A3B8).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.24f)
    for (c in 0 until 4) {
        val cx = ((c * (w * 0.32f) + animTimeSec * (8f + c * 2f)) % (w + 180f)) - 90f
        val cy = horizonY * (0.24f + (c % 2) * 0.2f)
        drawOval(cloudColor, topLeft = Offset(cx, cy), size = Size(110f, 24f))
        drawOval(cloudColor, topLeft = Offset(cx + 22f, cy - 10f), size = Size(72f, 22f))
    }

    // Parallax mountain / ridge silhouettes along the horizon
    val ridgeBack = lerp(skyHorizon, Color(eco.groundSecondaryColor), 0.58f).copy(alpha = 0.85f)
    val ridgeFront = lerp(Color(eco.groundSecondaryColor), Color.Black, 0.22f)
    val backPath = Path().apply {
        moveTo(0f, horizonY)
        val peaks = 7
        for (i in 0..peaks) {
            val px = (i.toFloat() / peaks) * w
            val py = horizonY - (if (eco.id == "mountains" || eco.id == "arctic_snow") 46f else 24f) *
                ((sin(i * 1.9f + 0.6f) + 1f) * 0.5f + 0.25f)
            lineTo(px, py)
        }
        lineTo(w, horizonY)
        close()
    }
    drawPath(backPath, ridgeBack)

    val frontPath = Path().apply {
        moveTo(0f, horizonY)
        val peaks = 9
        for (i in 0..peaks) {
            val px = (i.toFloat() / peaks) * w
            val py = horizonY - (if (eco.id == "mountains") 26f else 14f) * ((cos(i * 1.4f) + 1f) * 0.5f + 0.15f)
            lineTo(px, py)
        }
        lineTo(w, horizonY)
        close()
    }
    drawPath(frontPath, ridgeFront)
}

private fun DrawScope.drawThirdPersonPerspective(
    simState: WorldSimState,
    eco: Ecosystem,
    playerSpecies: Species,
    playerStage: LifeStage,
    animTimeSec: Float,
    isNight: Boolean,
    isGoldenHour: Boolean,
    nightBlend: Float,
    zoom: Float,
    w: Float,
    h: Float,
) {
    val horizonY = h * 0.24f
    drawSkyAndHorizon(eco, simState.timeOfDayHours, animTimeSec, horizonY, isNight, isGoldenHour, w)

    // Terrain Plane with atmospheric horizon haze
    val groundPrimary = Color(eco.groundPrimaryColor)
    val groundSecondary = Color(eco.groundSecondaryColor)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(lerp(Color(eco.skyHorizonColor), groundSecondary, 0.72f), groundSecondary, groundPrimary),
            startY = horizonY,
            endY = h,
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY),
    )

    if (nightBlend > 0f) {
        val tint = if (isNight) Color(0xFF040914) else Color(0xFF421C0A)
        drawRect(tint.copy(alpha = nightBlend), topLeft = Offset(0f, horizonY), size = Size(w, h - horizonY))
    }

    val centerX = w * 0.5f
    val centerY = h * 0.6f

    // Subtle organic terrain contours & ground tufts scrolling with world coordinates
    val tile = 130f * zoom
    val ox = -(simState.playerX * zoom) % tile
    val oy = -(simState.playerY * zoom * 0.72f) % tile
    for (gx in -1..(w / tile).toInt() + 1) {
        for (gy in 0..((h - horizonY) / tile).toInt() + 1) {
            val px = gx * tile + ox
            val py = horizonY + gy * tile + oy
            if (py > horizonY + 18f) {
                drawOval(
                    color = groundSecondary.copy(alpha = 0.22f),
                    topLeft = Offset(px - 22f * zoom, py - 8f * zoom),
                    size = Size(44f * zoom, 16f * zoom),
                )
            }
        }
    }

    // Footprints & Scent Trails on ground
    simState.tracks.forEach { track ->
        val tx = centerX + (track.x - simState.playerX) * zoom
        val ty = centerY + (track.y - simState.playerY) * zoom * 0.72f
        if (tx in -40f..(w + 40f) && ty in (horizonY + 8f)..(h + 20f)) {
            val trackColor = when {
                simState.scentSense && track.isPreyTrack -> Color(0xFF4ADE80).copy(alpha = (track.alpha * 1.3f).coerceAtMost(0.95f))
                simState.scentSense -> Color(0xFF38BDF8).copy(alpha = (track.alpha * 1.2f).coerceAtMost(0.9f))
                else -> Color(0xFF1F160E).copy(alpha = track.alpha * 0.48f)
            }
            rotate(degrees = track.angle * 180f / PI.toFloat(), pivot = Offset(tx, ty)) {
                drawOval(trackColor, Offset(tx - 4f * zoom, ty - 5f * zoom), Size(6f * zoom, 3.5f * zoom))
                drawOval(trackColor, Offset(tx - 2f * zoom, ty + 2f * zoom), Size(6f * zoom, 3.5f * zoom))
            }
            if (simState.scentSense) {
                drawCircle(
                    color = trackColor.copy(alpha = track.alpha * 0.5f),
                    radius = 11f * zoom,
                    center = Offset(tx, ty),
                    style = Stroke(width = 1.5f),
                )
            }
        }
    }

    // Scent Sense directional arcs toward water, prey, & mates
    if (simState.scentSense) {
        simState.entities
            .filter { it.kind == EntityKind.PREY || it.kind == EntityKind.WATERHOLE || it.kind == EntityKind.MATE }
            .forEach { target ->
                val sx = centerX + (target.x - simState.playerX) * zoom
                val sy = centerY + (target.y - simState.playerY) * zoom * 0.72f
                val scentColor = when (target.kind) {
                    EntityKind.WATERHOLE -> Color(0xFF38BDF8)
                    EntityKind.MATE -> Color(0xFFFF758F)
                    else -> Color(0xFF4ADE80)
                }
                if (sy > horizonY) {
                    drawLine(
                        color = scentColor.copy(alpha = 0.42f),
                        start = Offset(centerX, centerY),
                        end = Offset(sx, sy),
                        strokeWidth = 2.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), animTimeSec * 40f),
                    )
                }
            }
    }

    // Ripples (Attacks, Drinking, Roar)
    simState.ripples.forEach { ripple ->
        val sx = centerX + (ripple.x - simState.playerX) * zoom
        val sy = centerY + (ripple.y - simState.playerY) * zoom * 0.72f
        if (sy > horizonY - 20f) {
            drawCircle(
                color = Color(ripple.color).copy(alpha = ripple.alpha),
                radius = ripple.radius * zoom,
                center = Offset(sx, sy),
                style = Stroke(width = 4f),
            )
        }
    }

    // Depth-sorted Props + Entities
    val depthList = buildList {
        simState.props.forEach { add(DepthItem.PropItem(it)) }
        simState.entities.forEach { add(DepthItem.EntityItem(it)) }
    }.sortedBy { it.sortY }

    depthList.forEach { item ->
        when (item) {
            is DepthItem.PropItem -> {
                val prop = item.prop
                val sx = centerX + (prop.x - simState.playerX) * zoom
                val sy = centerY + (prop.y - simState.playerY) * zoom * 0.72f
                if (sx in -110f..(w + 110f) && sy in (horizonY - 12f)..(h + 110f)) {
                    drawWorldProp(prop, eco, animTimeSec, zoom, sx, sy)
                }
            }
            is DepthItem.EntityItem -> {
                val entity = item.entity
                val sx = centerX + (entity.x - simState.playerX) * zoom
                val sy = centerY + (entity.y - simState.playerY) * zoom * 0.72f
                if (sx in -110f..(w + 110f) && sy in (horizonY - 20f)..(h + 110f)) {
                    drawWorldEntity(entity, eco, simState.scentSense, animTimeSec, zoom, sx, sy)
                }
            }
        }
    }

    // Player Animal Avatar at center
    val playerSpeed = hypot(simState.playerVx, simState.playerVy)
    val moving = playerSpeed > 14f && !simState.sleeping
    val gaitSpeed = if (simState.sprinting) 16f else 10f
    val playerBob = if (moving) sin(animTimeSec * gaitSpeed) * 3.5f else sin(animTimeSec * 2.5f) * 1.4f
    val stageScale = when (playerStage) {
        LifeStage.BABY -> 0.74f
        LifeStage.JUVENILE -> 0.88f
        LifeStage.ADULT -> 1.0f
        LifeStage.ALPHA -> 1.15f
    }
    drawAnimalAvatar(
        species = playerSpecies,
        center = Offset(centerX, centerY + playerBob),
        radius = 24f * zoom * stageScale,
        facingAngle = simState.facingAngle,
        animPhase = if (moving) animTimeSec * gaitSpeed else animTimeSec * 2f,
        isMoving = moving,
        isPlayer = true,
        isMate = false,
        isPredator = false,
    )

    // Tactical Mini-Radar (top-right inside world view)
    drawMiniRadar(simState, w, horizonY)
}

private fun DrawScope.drawWorldProp(
    prop: WorldProp,
    eco: Ecosystem,
    animTimeSec: Float,
    zoom: Float,
    sx: Float,
    sy: Float,
) {
    val s = prop.scale * zoom
    when (prop.kind) {
        PropKind.TREE -> {
            drawOval(Color.Black.copy(alpha = 0.25f), Offset(sx - 24f * s, sy + 4f * s), Size(54f * s, 16f * s))
            val trunkColor = Color(0xFF4A3222)
            drawRect(trunkColor, Offset(sx - 4.5f * s, sy - 34f * s), Size(9f * s, 40f * s))
            when (eco.id) {
                "african_savanna" -> {
                    // Flat-top Acacia canopy
                    drawOval(Color(0xFF3E6332), Offset(sx - 36f * s, sy - 54f * s), Size(72f * s, 24f * s))
                    drawOval(Color(0xFF557C3E), Offset(sx - 26f * s, sy - 60f * s), Size(52f * s, 18f * s))
                }
                "arctic_snow", "mountains" -> {
                    // Layered Alpine Pine with snow cap
                    val pine = Color(0xFF1F473A)
                    val p1 = Path().apply {
                        moveTo(sx, sy - 72f * s)
                        lineTo(sx - 24f * s, sy - 26f * s)
                        lineTo(sx + 24f * s, sy - 26f * s)
                        close()
                    }
                    drawPath(p1, pine)
                    if (eco.id == "arctic_snow") {
                        val snowCap = Path().apply {
                            moveTo(sx, sy - 72f * s)
                            lineTo(sx - 12f * s, sy - 49f * s)
                            lineTo(sx + 12f * s, sy - 49f * s)
                            close()
                        }
                        drawPath(snowCap, Color(0xFFEAF4F9))
                    }
                }
                else -> {
                    // Lush multi-tiered jungle/forest canopy
                    drawCircle(Color(0xFF1D4D2F), 25f * s, Offset(sx - 10f * s, sy - 40f * s))
                    drawCircle(Color(0xFF2B6B42), 23f * s, Offset(sx + 10f * s, sy - 42f * s))
                    drawCircle(Color(0xFF3B8551), 20f * s, Offset(sx, sy - 52f * s))
                }
            }
        }
        PropKind.ROCK -> {
            drawOval(Color.Black.copy(alpha = 0.25f), Offset(sx - 18f * s, sy + 2f * s), Size(38f * s, 12f * s))
            val rockBase = if (eco.id == "desert") Color(0xFFA46B3E) else Color(0xFF636B70)
            val rockHi = if (eco.id == "desert") Color(0xFFC98B56) else Color(0xFF8C969C)
            val rock = Path().apply {
                moveTo(sx - 18f * s, sy + 4f * s)
                lineTo(sx - 12f * s, sy - 14f * s)
                lineTo(sx + 4f * s, sy - 18f * s)
                lineTo(sx + 19f * s, sy - 2f * s)
                lineTo(sx + 14f * s, sy + 6f * s)
                close()
            }
            drawPath(rock, rockBase)
            val facet = Path().apply {
                moveTo(sx - 12f * s, sy - 14f * s)
                lineTo(sx + 4f * s, sy - 18f * s)
                lineTo(sx + 6f * s, sy - 4f * s)
                close()
            }
            drawPath(facet, rockHi)
        }
        PropKind.BUSH -> {
            val bushColor = if (eco.id == "desert") Color(0xFF7F7343) else Color(0xFF2E6B40)
            drawCircle(bushColor, 11f * s, Offset(sx - 6f * s, sy))
            drawCircle(bushColor.copy(alpha = 0.9f), 10f * s, Offset(sx + 6f * s, sy + 1f * s))
            drawCircle(lerp(bushColor, Color(0xFF74C69D), 0.22f), 9f * s, Offset(sx, sy - 5f * s))
        }
        PropKind.REED -> {
            val sway = sin(animTimeSec * 2.4f + prop.seed) * 4f * s
            val reedColor = if (eco.id == "oceans_seas") Color(0xFF1F9D79) else Color(0xFF6B8E4E)
            for (r in -1..1) {
                drawLine(
                    color = reedColor,
                    start = Offset(sx + r * 4f * s, sy + 4f * s),
                    end = Offset(sx + r * 5f * s + sway, sy - 22f * s),
                    strokeWidth = 2.6f * s,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawWorldEntity(
    entity: WorldEntity,
    eco: Ecosystem,
    scentSense: Boolean,
    animTimeSec: Float,
    zoom: Float,
    sx: Float,
    sy: Float,
) {
    when (entity.kind) {
        EntityKind.WATERHOLE -> {
            val pulse = 1f + sin(animTimeSec * 2.2f) * 0.03f
            // Mud/sand shoreline bank
            drawOval(
                color = Color(0xFF6F5638).copy(alpha = 0.72f),
                topLeft = Offset(sx - 66f * zoom, sy - 36f * zoom),
                size = Size(132f * zoom, 72f * zoom),
            )
            // Deep water gradient
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(lerp(Color(eco.waterColor), Color(0xFF0A2E38), 0.45f), Color(eco.waterColor)),
                    center = Offset(sx, sy),
                    radius = 58f * zoom,
                ),
                topLeft = Offset(sx - 56f * zoom * pulse, sy - 30f * zoom * pulse),
                size = Size(112f * zoom * pulse, 60f * zoom * pulse),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.34f),
                topLeft = Offset(sx - 36f * zoom * pulse, sy - 14f * zoom * pulse),
                size = Size(72f * zoom * pulse, 28f * zoom * pulse),
                style = Stroke(width = 2f),
            )
        }
        EntityKind.SHELTER -> {
            drawOval(Color.Black.copy(alpha = 0.35f), Offset(sx - 40f * zoom, sy + 6f * zoom), Size(80f * zoom, 26f * zoom))
            drawCircle(Color(0xFF3E3228), 35f * zoom, Offset(sx, sy - 4f * zoom))
            drawCircle(Color(0xFF56473A), 28f * zoom, Offset(sx - 6f * zoom, sy - 10f * zoom))
            drawOval(Color(0xFF0F0A08), Offset(sx - 18f * zoom, sy - 2f * zoom), Size(36f * zoom, 24f * zoom))
        }
        EntityKind.FOOD_PLANT -> {
            drawCircle(Color(0xFF215A3E), 15f * zoom, Offset(sx, sy))
            drawCircle(Color(0xFF3B875C), 11f * zoom, Offset(sx - 2f * zoom, sy - 3f * zoom))
            drawCircle(Color(0xFFF4A261), 4.5f * zoom, Offset(sx - 5f * zoom, sy - 4f * zoom))
            drawCircle(Color(0xFFE63946), 4f * zoom, Offset(sx + 5f * zoom, sy + 2f * zoom))
        }
        EntityKind.CARCASS -> {
            drawOval(Color(0xFF7F1D1D), Offset(sx - 18f * zoom, sy - 10f * zoom), Size(36f * zoom, 20f * zoom))
            drawLine(Color(0xFFF1E5D1), Offset(sx - 10f * zoom, sy - 4f * zoom), Offset(sx + 10f * zoom, sy + 4f * zoom), strokeWidth = 3f * zoom)
            drawLine(Color(0xFFF1E5D1), Offset(sx - 10f * zoom, sy + 4f * zoom), Offset(sx + 10f * zoom, sy - 4f * zoom), strokeWidth = 3f * zoom)
        }
        EntityKind.PREY, EntityKind.PREDATOR, EntityKind.MATE -> {
            val sp = GameCatalog.findSpecies(entity.speciesId)
            val moving = hypot(entity.vx, entity.vy) > 10f
            val phase = animTimeSec * (if (moving) 11f else 2.5f) + entity.x * 0.04f
            val bob = sin(phase) * (if (moving) 2.8f else 1.2f)
            drawAnimalAvatar(
                species = sp,
                center = Offset(sx, sy + bob),
                radius = 20f * zoom * entity.scale,
                facingAngle = atan2(entity.vy, entity.vx),
                animPhase = phase,
                isMoving = moving,
                isPlayer = false,
                isMate = entity.kind == EntityKind.MATE,
                isPredator = entity.kind == EntityKind.PREDATOR,
            )
            if (scentSense) {
                val aura = if (entity.kind == EntityKind.PREDATOR) Color(0xFFEF5350) else Color(0xFF4ADE80)
                drawCircle(aura.copy(alpha = 0.35f), radius = 32f * zoom, center = Offset(sx, sy), style = Stroke(2f))
            }
            if (entity.hp < entity.maxHp) {
                val ratio = (entity.hp / entity.maxHp).coerceIn(0f, 1f)
                drawRect(Color.Black.copy(alpha = 0.65f), Offset(sx - 18f, sy - 32f), Size(36f, 5f))
                drawRect(Color(0xFFEF5350), Offset(sx - 18f, sy - 32f), Size(36f * ratio, 5f))
            }
        }
    }
}

private fun DrawScope.drawMiniRadar(simState: WorldSimState, w: Float, horizonY: Float) {
    val radarR = 46f
    val rc = Offset(w - radarR - 14f, horizonY + radarR + 104f)
    drawCircle(Color(0xFF0A140F).copy(alpha = 0.72f), radarR, rc)
    drawCircle(Color(0xFFF5B82E).copy(alpha = 0.55f), radarR, rc, style = Stroke(2f))
    drawCircle(Color(0xFFF5B82E).copy(alpha = 0.2f), radarR * 0.5f, rc, style = Stroke(1f))

    simState.entities.forEach { e ->
        val dx = (e.x - simState.playerX) / 680f
        val dy = (e.y - simState.playerY) / 680f
        val dist = hypot(dx, dy)
        if (dist <= 1f) {
            val dotColor = when (e.kind) {
                EntityKind.WATERHOLE -> Color(0xFF38BDF8)
                EntityKind.SHELTER -> Color(0xFFF5B82E)
                EntityKind.PREDATOR -> Color(0xFFEF5350)
                EntityKind.MATE -> Color(0xFFFF758F)
                EntityKind.PREY -> Color(0xFF4ADE80)
                else -> Color(0xFF94A3B8)
            }
            drawCircle(dotColor, radius = if (e.kind == EntityKind.WATERHOLE) 3.5f else 2.6f, center = Offset(rc.x + dx * (radarR - 6f), rc.y + dy * (radarR - 6f)))
        }
    }
    drawCircle(Color.White, radius = 3.5f, center = rc)
}

private fun DrawScope.drawFirstPersonPerspective(
    simState: WorldSimState,
    eco: Ecosystem,
    playerSpecies: Species,
    animTimeSec: Float,
    isNight: Boolean,
    isGoldenHour: Boolean,
    w: Float,
    h: Float,
) {
    val horizonY = h * 0.40f
    drawSkyAndHorizon(eco, simState.timeOfDayHours, animTimeSec, horizonY, isNight, isGoldenHour, w)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(eco.groundSecondaryColor), Color(eco.groundPrimaryColor)),
            horizonY,
            h,
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY),
    )

    val cosA = cos(-simState.facingAngle)
    val sinA = sin(-simState.facingAngle)

    // Project props & entities sorted far-to-near
    val projectedProps = simState.props.mapNotNull { p ->
        val dx = p.x - simState.playerX
        val dy = p.y - simState.playerY
        val forward = dx * cosA - dy * sinA
        val lateral = dx * sinA + dy * cosA
        if (forward in 30f..560f) Triple(forward, lateral, p) else null
    }.sortedByDescending { it.first }

    projectedProps.forEach { (forward, lateral, prop) ->
        val depthScale = (165f / forward).coerceIn(0.22f, 2.2f)
        val sx = w * 0.5f + (lateral / forward) * w * 0.72f
        val sy = horizonY + depthScale * (h * 0.25f)
        if (sx in -80f..(w + 80f)) {
            drawWorldProp(prop, eco, animTimeSec, depthScale, sx, sy)
        }
    }

    simState.entities
        .mapNotNull { e ->
            val dx = e.x - simState.playerX
            val dy = e.y - simState.playerY
            val forward = dx * cosA - dy * sinA
            val lateral = dx * sinA + dy * cosA
            if (forward in 24f..540f) Triple(forward, lateral, e) else null
        }
        .sortedByDescending { it.first }
        .forEach { (forward, lateral, e) ->
            val depthScale = (165f / forward).coerceIn(0.22f, 2.2f)
            val sx = w * 0.5f + (lateral / forward) * w * 0.72f
            val sy = horizonY + depthScale * (h * 0.25f)
            if (sx in -80f..(w + 80f)) {
                drawWorldEntity(e, eco, simState.scentSense, animTimeSec, depthScale, sx, sy)
            }
        }

    // Peripheral snout/wings/claws silhouette at bottom corners for 1st-person animal immersion
    val moving = hypot(simState.playerVx, simState.playerVy) > 12f
    val bob = sin(animTimeSec * (if (moving) 11f else 3f)) * (if (moving) 8f else 3f)
    val primary = Color(playerSpecies.primaryColor)
    drawOval(primary.copy(alpha = 0.88f), Offset(-45f, h - 108f + bob), Size(165f, 148f))
    drawOval(primary.copy(alpha = 0.88f), Offset(w - 120f, h - 108f - bob), Size(165f, 148f))
    drawCircle(Color(0xFFF5B82E).copy(alpha = 0.6f), radius = 18f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(2f))
}

private fun DrawScope.drawAnimalAvatar(
    species: Species,
    center: Offset,
    radius: Float,
    facingAngle: Float,
    animPhase: Float = 0f,
    isMoving: Boolean = false,
    isPlayer: Boolean,
    isMate: Boolean,
    isPredator: Boolean,
) {
    // Ground contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.34f),
        topLeft = Offset(center.x - radius * 1.02f, center.y + radius * 0.52f),
        size = Size(radius * 2.04f, radius * 0.68f),
    )

    val primary = Color(species.primaryColor)
    val accent = Color(species.accentColor)
    val belly = lerp(primary, Color.White, 0.32f)
    val deg = (facingAngle * 180f / PI.toFloat())
    val stride = if (isMoving) sin(animPhase) * radius * 0.28f else 0f
    val tailWag = sin(animPhase * 0.85f) * radius * 0.26f

    rotate(degrees = deg, pivot = center) {
        when (species.category) {
            AnimalCategory.BIRDS -> {
                val wingFlap = 1f + cos(animPhase * 1.4f) * (if (isMoving) 0.26f else 0.08f)
                // Tail feathers
                val tail = Path().apply {
                    moveTo(center.x - radius * 0.55f, center.y)
                    lineTo(center.x - radius * 1.35f, center.y - radius * 0.36f)
                    lineTo(center.x - radius * 1.35f, center.y + radius * 0.36f)
                    close()
                }
                drawPath(tail, accent)
                // Feathered swept wings
                val wings = Path().apply {
                    moveTo(center.x + radius * 0.45f, center.y)
                    lineTo(center.x - radius * 0.35f, center.y - radius * 1.45f * wingFlap)
                    lineTo(center.x - radius * 0.72f, center.y - radius * 0.5f)
                    lineTo(center.x - radius * 0.72f, center.y + radius * 0.5f)
                    lineTo(center.x - radius * 0.35f, center.y + radius * 1.45f * wingFlap)
                    close()
                }
                drawPath(wings, primary)
                // Torso & head + sharp beak
                drawOval(belly, Offset(center.x - radius * 0.55f, center.y - radius * 0.32f), Size(radius * 1.25f, radius * 0.64f))
                drawCircle(primary, radius * 0.36f, Offset(center.x + radius * 0.58f, center.y))
                val beak = Path().apply {
                    moveTo(center.x + radius * 0.88f, center.y - radius * 0.14f)
                    lineTo(center.x + radius * 1.25f, center.y)
                    lineTo(center.x + radius * 0.88f, center.y + radius * 0.14f)
                    close()
                }
                drawPath(beak, Color(0xFFF4B942))
            }

            AnimalCategory.MARINE -> {
                if (species.id == "mimic_octopus") {
                    for (t in 0 until 8) {
                        val a = t * (PI.toFloat() / 4f) + sin(animPhase + t) * 0.18f
                        drawLine(
                            color = primary,
                            start = center,
                            end = Offset(center.x + cos(a) * radius * 1.25f, center.y + sin(a) * radius * 1.25f),
                            strokeWidth = radius * 0.2f,
                            cap = StrokeCap.Round,
                        )
                    }
                    drawCircle(primary, radius * 0.55f, center)
                    drawCircle(accent, radius * 0.22f, Offset(center.x + radius * 0.18f, center.y - radius * 0.12f))
                } else {
                    // Pectoral & tail fins
                    val tailFin = Path().apply {
                        moveTo(center.x - radius * 0.8f, center.y)
                        lineTo(center.x - radius * 1.45f, center.y - radius * 0.55f + tailWag * 0.5f)
                        lineTo(center.x - radius * 1.2f, center.y + tailWag * 0.3f)
                        lineTo(center.x - radius * 1.45f, center.y + radius * 0.55f + tailWag * 0.5f)
                        close()
                    }
                    drawPath(tailFin, primary)
                    drawOval(primary, Offset(center.x - radius * 0.2f, center.y - radius * 0.95f), Size(radius * 0.45f, radius * 1.9f))
                    drawOval(primary, Offset(center.x - radius, center.y - radius * 0.48f), Size(radius * 2f, radius * 0.96f))
                    drawOval(accent.copy(alpha = 0.7f), Offset(center.x - radius * 0.65f, center.y - radius * 0.22f), Size(radius * 1.3f, radius * 0.44f))
                    // Dorsal fin ridge
                    drawCircle(primary.copy(alpha = 0.9f), radius * 0.22f, Offset(center.x, center.y))
                }
            }

            AnimalCategory.REPTILES -> {
                if (species.id == "sea_turtle") {
                    // Flippers + patterned domed shell
                    drawOval(accent, Offset(center.x + radius * 0.05f, center.y - radius * 1.05f), Size(radius * 0.42f, radius * 2.1f))
                    drawOval(accent, Offset(center.x - radius * 0.65f, center.y - radius * 0.8f), Size(radius * 0.34f, radius * 1.6f))
                    drawOval(primary, Offset(center.x - radius * 0.72f, center.y - radius * 0.62f), Size(radius * 1.45f, radius * 1.24f))
                    drawOval(accent.copy(alpha = 0.5f), Offset(center.x - radius * 0.45f, center.y - radius * 0.4f), Size(radius * 0.9f, radius * 0.8f), style = Stroke(2f))
                    drawCircle(accent, radius * 0.28f, Offset(center.x + radius * 0.85f, center.y))
                } else {
                    // Armored reptile / snake tail + sprawling legs (if non-cobra) + jaw snout
                    drawLine(primary, Offset(center.x - radius * 0.75f, center.y), Offset(center.x - radius * 1.55f, center.y + tailWag), strokeWidth = radius * 0.32f, cap = StrokeCap.Round)
                    if (species.id != "king_cobra") {
                        drawLine(accent, Offset(center.x + radius * 0.35f, center.y - radius * 0.75f + stride), Offset(center.x + radius * 0.35f, center.y + radius * 0.75f - stride), strokeWidth = radius * 0.24f, cap = StrokeCap.Round)
                        drawLine(accent, Offset(center.x - radius * 0.45f, center.y - radius * 0.75f - stride), Offset(center.x - radius * 0.45f, center.y + radius * 0.75f + stride), strokeWidth = radius * 0.24f, cap = StrokeCap.Round)
                    }
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(center.x - radius * 0.95f, center.y - radius * 0.42f),
                        size = Size(radius * 1.95f, radius * 0.84f),
                        cornerRadius = CornerRadius(radius * 0.38f, radius * 0.38f),
                    )
                    // Back osteoderm ridges
                    for (r in -2..1) {
                        drawCircle(accent.copy(alpha = 0.65f), radius * 0.12f, Offset(center.x + r * radius * 0.3f, center.y))
                    }
                    drawOval(primary, Offset(center.x + radius * 0.55f, center.y - radius * 0.3f), Size(radius * 0.8f, radius * 0.6f))
                }
            }

            AnimalCategory.INSECTS -> {
                val legs = if (species.id == "goliath_spider") 4 else 3
                for (l in 0 until legs) {
                    val lx = center.x + (l - 1f) * radius * 0.34f
                    val step = if (l % 2 == 0) stride else -stride
                    drawLine(accent, Offset(lx, center.y), Offset(lx + step * 0.5f, center.y - radius * 0.95f), strokeWidth = radius * 0.11f)
                    drawLine(accent, Offset(lx, center.y), Offset(lx - step * 0.5f, center.y + radius * 0.95f), strokeWidth = radius * 0.11f)
                }
                if (species.id == "monarch_butterfly" || species.id == "honey_bee") {
                    val flap = 0.85f + cos(animPhase * 2f) * 0.22f
                    val wingTint = if (species.id == "monarch_butterfly") primary.copy(alpha = 0.9f) else Color(0xFFE0F2FE).copy(alpha = 0.65f)
                    drawOval(wingTint, Offset(center.x - radius * 0.35f, center.y - radius * 1.15f * flap), Size(radius * 0.85f, radius * 1.05f * flap))
                    drawOval(wingTint, Offset(center.x - radius * 0.35f, center.y + radius * 0.1f), Size(radius * 0.85f, radius * 1.05f * flap))
                }
                drawOval(primary, Offset(center.x - radius * 0.85f, center.y - radius * 0.36f), Size(radius * 0.9f, radius * 0.72f))
                drawCircle(accent, radius * 0.34f, Offset(center.x + radius * 0.15f, center.y))
                drawCircle(primary, radius * 0.24f, Offset(center.x + radius * 0.52f, center.y))
            }

            AnimalCategory.MAMMALS -> {
                // Articulated tail
                drawLine(
                    color = primary,
                    start = Offset(center.x - radius * 0.82f, center.y),
                    end = Offset(center.x - radius * 1.48f, center.y + tailWag),
                    strokeWidth = radius * 0.2f,
                    cap = StrokeCap.Round,
                )
                // Four animated legs
                val legColor = lerp(primary, accent, 0.35f)
                drawCircle(legColor, radius * 0.2f, Offset(center.x + radius * 0.48f + stride, center.y - radius * 0.62f))
                drawCircle(legColor, radius * 0.2f, Offset(center.x + radius * 0.48f - stride, center.y + radius * 0.62f))
                drawCircle(legColor, radius * 0.2f, Offset(center.x - radius * 0.48f - stride, center.y - radius * 0.62f))
                drawCircle(legColor, radius * 0.2f, Offset(center.x - radius * 0.48f + stride, center.y + radius * 0.62f))

                // Main torso
                drawOval(primary, Offset(center.x - radius * 0.95f, center.y - radius * 0.64f), Size(radius * 1.9f, radius * 1.28f))

                // Species markings (stripes / spots / tusks / antlers / mane)
                when (species.id) {
                    "bengal_tiger", "plains_zebra" -> {
                        for (s in -2..2) {
                            val sx = center.x + s * radius * 0.28f
                            drawLine(accent, Offset(sx, center.y - radius * 0.55f), Offset(sx - radius * 0.08f, center.y + radius * 0.55f), strokeWidth = radius * 0.12f)
                        }
                    }
                    "cheetah", "giraffe" -> {
                        for (s in -2..2) {
                            val sx = center.x + s * radius * 0.26f
                            drawCircle(accent, radius * 0.11f, Offset(sx, center.y - radius * 0.24f))
                            drawCircle(accent, radius * 0.1f, Offset(sx + radius * 0.1f, center.y + radius * 0.24f))
                        }
                    }
                    "african_elephant" -> {
                        // Wide flapping ears + curved ivory tusks + trunk
                        drawOval(primary, Offset(center.x + radius * 0.25f, center.y - radius * 0.98f), Size(radius * 0.52f, radius * 1.96f))
                        drawLine(accent, Offset(center.x + radius * 0.85f, center.y - radius * 0.28f), Offset(center.x + radius * 1.38f, center.y - radius * 0.42f), strokeWidth = radius * 0.13f, cap = StrokeCap.Round)
                        drawLine(accent, Offset(center.x + radius * 0.85f, center.y + radius * 0.28f), Offset(center.x + radius * 1.38f, center.y + radius * 0.42f), strokeWidth = radius * 0.13f, cap = StrokeCap.Round)
                        drawLine(primary, Offset(center.x + radius * 0.9f, center.y), Offset(center.x + radius * 1.48f, center.y + tailWag * 0.35f), strokeWidth = radius * 0.22f, cap = StrokeCap.Round)
                    }
                    "forest_deer" -> {
                        // Branching antlers
                        drawLine(accent, Offset(center.x + radius * 0.55f, center.y - radius * 0.25f), Offset(center.x + radius * 0.35f, center.y - radius * 0.98f), strokeWidth = radius * 0.11f)
                        drawLine(accent, Offset(center.x + radius * 0.55f, center.y + radius * 0.25f), Offset(center.x + radius * 0.35f, center.y + radius * 0.98f), strokeWidth = radius * 0.11f)
                    }
                }

                // Lion mane or standard mammal head + ears
                if (species.id == "african_lion" || species.id == "spirit_lion") {
                    drawCircle(accent, radius * 0.64f, Offset(center.x + radius * 0.52f, center.y))
                } else {
                    drawCircle(accent, radius * 0.18f, Offset(center.x + radius * 0.52f, center.y - radius * 0.38f))
                    drawCircle(accent, radius * 0.18f, Offset(center.x + radius * 0.52f, center.y + radius * 0.38f))
                }
                drawCircle(primary, radius * 0.44f, Offset(center.x + radius * 0.7f, center.y))
                // Eyes
                drawCircle(Color(0xFF111827), radius * 0.08f, Offset(center.x + radius * 0.88f, center.y - radius * 0.16f))
                drawCircle(Color(0xFF111827), radius * 0.08f, Offset(center.x + radius * 0.88f, center.y + radius * 0.16f))
            }
        }
    }

    if (isPlayer) {
        drawCircle(Color(0xFFF5B82E), radius * 1.32f, center, style = Stroke(width = 3f))
    } else if (isMate) {
        drawCircle(Color(0xFFFF758F), radius * 1.24f, center, style = Stroke(width = 2.5f))
    } else if (isPredator) {
        drawCircle(Color(0xFFEF5350).copy(alpha = 0.72f), radius * 1.2f, center, style = Stroke(width = 2f))
    }
}

private fun DrawScope.drawWeatherOverlay(
    weather: WeatherType,
    lightningFlash: Float,
    animTimeSec: Float,
    w: Float,
    h: Float,
) {
    when (weather) {
        WeatherType.RAIN, WeatherType.STORM -> {
            val dropCount = if (weather == WeatherType.STORM) 48 else 26
            for (i in 0 until dropCount) {
                val rx = ((i * 97f + animTimeSec * 240f) % w)
                val ry = ((i * 151f + animTimeSec * 720f) % h)
                drawLine(
                    color = Color(0xFFA8DADC).copy(alpha = 0.44f),
                    start = Offset(rx, ry),
                    end = Offset(rx - 7f, ry + 20f),
                    strokeWidth = 2f,
                )
                if (i % 5 == 0 && ry > h * 0.3f) {
                    val splashR = ((animTimeSec * 36f + i * 7f) % 14f)
                    drawOval(
                        color = Color(0xFFA8DADC).copy(alpha = (1f - splashR / 14f) * 0.35f),
                        topLeft = Offset(rx - splashR, ry - splashR * 0.4f),
                        size = Size(splashR * 2f, splashR * 0.8f),
                        style = Stroke(1.5f),
                    )
                }
            }
            if (lightningFlash > 0.02f) {
                drawRect(Color.White.copy(alpha = (lightningFlash * 0.45f).coerceAtMost(0.45f)), size = Size(w, h))
            }
        }
        WeatherType.SNOW -> {
            for (i in 0 until 36) {
                val sx = ((i * 83f + sin(animTimeSec + i) * 28f) % w + w) % w
                val sy = ((i * 137f + animTimeSec * 125f) % h)
                drawCircle(Color.White.copy(alpha = 0.74f), radius = if (i % 3 == 0) 4f else 2.8f, center = Offset(sx, sy))
            }
        }
        WeatherType.FOG -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFCFD8DC).copy(alpha = 0.24f), Color(0xFFCFD8DC).copy(alpha = 0.08f)),
                ),
                size = Size(w, h),
            )
        }
        WeatherType.HEATWAVE -> {
            drawRect(Color(0xFFFF9800).copy(alpha = 0.09f), size = Size(w, h))
        }
        WeatherType.CLEAR -> Unit
    }
}

@Composable
fun ArenaCombatCanvas(
    arenaState: ArenaFightState,
    animTimeSec: Float,
    modifier: Modifier = Modifier,
) {
    val eco = GameCatalog.findEcosystem(arenaState.arenaEcosystemId)
    val playerSp = GameCatalog.findSpecies(arenaState.playerSpeciesId)
    val enemySp = GameCatalog.findSpecies(arenaState.enemySpeciesId)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.64f

        drawSkyAndHorizon(eco, 16.5f, animTimeSec, groundY, isNight = false, isGoldenHour = true, w = w)
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(eco.groundPrimaryColor), Color(eco.groundSecondaryColor)), groundY, h),
            topLeft = Offset(0f, groundY),
            size = Size(w, h - groundY),
        )

        // Arena battle ring markings
        drawOval(
            color = Color(0xFFF5B82E).copy(alpha = 0.22f),
            topLeft = Offset(w * 0.1f, groundY + 12f),
            size = Size(w * 0.8f, h * 0.22f),
            style = Stroke(width = 3f),
        )

        val pX = w * 0.5f + (arenaState.playerPos + arenaState.playerLunge * 0.25f) * (w * 0.42f)
        val eX = w * 0.5f + (arenaState.enemyPos - arenaState.enemyLunge * 0.25f) * (w * 0.42f)
        val bobP = sin(animTimeSec * 5.5f) * 5f
        val bobE = cos(animTimeSec * 5.5f) * 5f

        drawAnimalAvatar(
            species = playerSp,
            center = Offset(pX, groundY - 26f + bobP),
            radius = 44f,
            facingAngle = 0f,
            animPhase = animTimeSec * 8f,
            isMoving = arenaState.playerLunge > 0.1f,
            isPlayer = true,
            isMate = false,
            isPredator = false,
        )
        drawAnimalAvatar(
            species = enemySp,
            center = Offset(eX, groundY - 26f + bobE),
            radius = 44f,
            facingAngle = PI.toFloat(),
            animPhase = animTimeSec * 8f + 1.2f,
            isMoving = arenaState.enemyLunge > 0.1f,
            isPlayer = false,
            isMate = false,
            isPredator = true,
        )

        if (arenaState.enemyBleedSec > 0f) {
            drawCircle(
                color = Color(0xFFEF5350).copy(alpha = 0.45f),
                radius = 52f,
                center = Offset(eX, groundY - 26f + bobE),
                style = Stroke(width = 4f),
            )
        }

        if (arenaState.playerLunge > 0.25f || arenaState.enemyLunge > 0.25f) {
            val clashX = (pX + eX) * 0.5f
            drawCircle(Color(0xFFFFD166).copy(alpha = 0.7f), radius = 40f, center = Offset(clashX, groundY - 28f), style = Stroke(5f))
            drawCircle(Color(0xFFEF5350).copy(alpha = 0.45f), radius = 56f, center = Offset(clashX, groundY - 28f), style = Stroke(3f))
        }
    }
}

@Composable
fun BattleRoyaleCanvas(
    brState: BattleRoyaleState,
    playerSpecies: Species,
    animTimeSec: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val scale = (minOf(w, h) / 760f).coerceIn(0.45f, 1.3f)

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2B4C38), Color(0xFF5D4C2D), Color(0xFF1A2228)),
                center = center,
                radius = maxOf(w, h) * 0.72f,
            ),
            size = Size(w, h),
        )

        val camX = brState.playerX
        val camY = brState.playerY

        // Terrain contour lines for motion depth
        val step = 150f * scale
        val ox = -(camX * scale) % step
        val oy = -(camY * scale) % step
        for (gx in -1..(w / step).toInt() + 1) {
            for (gy in -1..(h / step).toInt() + 1) {
                drawCircle(Color.White.copy(alpha = 0.05f), 24f * scale, Offset(gx * step + ox, gy * step + oy), style = Stroke(1.5f))
            }
        }

        // Shrinking Storm Safe Zone Ring
        val zoneScreenCenter = Offset(center.x - camX * scale, center.y - camY * scale)
        drawCircle(
            color = Color(0xFF2EC4B6).copy(alpha = 0.12f),
            radius = brState.safeZoneRadius * scale,
            center = zoneScreenCenter,
        )
        drawCircle(
            color = Color(0xFFEF5350),
            radius = brState.safeZoneRadius * scale,
            center = zoneScreenCenter,
            style = Stroke(width = 5f),
        )

        // Contenders & Allies
        brState.agents.filter { it.alive }.forEach { agent ->
            val sx = center.x + (agent.x - camX) * scale
            val sy = center.y + (agent.y - camY) * scale
            if (sx in -48f..(w + 48f) && sy in -48f..(h + 48f)) {
                val sp = GameCatalog.findSpecies(agent.speciesId)
                drawAnimalAvatar(
                    species = sp,
                    center = Offset(sx, sy),
                    radius = 15f * scale,
                    facingAngle = atan2(agent.vy, agent.vx),
                    animPhase = animTimeSec * 9f + agent.id,
                    isMoving = true,
                    isPlayer = false,
                    isMate = agent.allied,
                    isPredator = !agent.allied,
                )
            }
        }

        // Player
        val moving = hypot(brState.joyX, brState.joyY) > 0.08f
        val pulse = 1f + sin(animTimeSec * 4f) * 0.04f
        drawAnimalAvatar(
            species = playerSpecies,
            center = center,
            radius = 21f * scale * pulse,
            facingAngle = atan2(brState.joyY, brState.joyX),
            animPhase = animTimeSec * (if (moving) 12f else 3f),
            isMoving = moving,
            isPlayer = true,
            isMate = false,
            isPredator = false,
        )
    }
}
