package com.example.engine

import com.example.model.CameraPerspective
import com.example.model.DietType
import com.example.model.GameCatalog
import com.example.model.LifeStage
import com.example.model.SeasonType
import com.example.model.Species
import com.example.model.UserProfile
import com.example.model.WeatherType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class EntityKind {
    PREY,
    PREDATOR,
    MATE,
    WATERHOLE,
    SHELTER,
    FOOD_PLANT,
    CARCASS,
}

enum class PropKind {
    TREE,
    ROCK,
    BUSH,
    REED,
}

data class WorldProp(
    val x: Float,
    val y: Float,
    val kind: PropKind,
    val scale: Float,
    val seed: Float,
)

data class WorldTrack(
    val x: Float,
    val y: Float,
    val angle: Float,
    val alpha: Float,
    val isPreyTrack: Boolean = false,
)

data class WorldEntity(
    val id: String,
    val name: String,
    val speciesId: String,
    val kind: EntityKind,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val scale: Float = 1f,
    val stamina: Float = 100f,
)

data class CombatRipple(
    val x: Float,
    val y: Float,
    val color: Long,
    val radius: Float,
    val alpha: Float,
)

data class WorldSimState(
    val ecosystemId: String = "african_savanna",
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerVx: Float = 0f,
    val playerVy: Float = 0f,
    val facingAngle: Float = 0f,
    val joyX: Float = 0f,
    val joyY: Float = 0f,
    val sprinting: Boolean = false,
    val sleeping: Boolean = false,
    val inShelter: Boolean = false,
    val scentSense: Boolean = false,
    val health: Float = 140f,
    val maxHealth: Float = 140f,
    val hunger: Float = 88f,
    val thirst: Float = 86f,
    val energy: Float = 94f,
    val bodyTempC: Float = 37.4f,
    val territoryControl: Float = 24f,
    val timeOfDayHours: Float = 15.5f,
    val weather: WeatherType = WeatherType.CLEAR,
    val season: SeasonType = SeasonType.SUMMER,
    val cameraPerspective: CameraPerspective = CameraPerspective.THIRD_PERSON,
    val abilityCooldown: Float = 0f,
    val lightningFlash: Float = 0f,
    val props: List<WorldProp> = emptyList(),
    val tracks: List<WorldTrack> = emptyList(),
    val entities: List<WorldEntity> = emptyList(),
    val ripples: List<CombatRipple> = emptyList(),
    val eventFeed: List<String> = listOf("Entered the living ecosystem. Track scents, hunt, drink, and survive!"),
    val nearbyTargetName: String? = null,
    val nearbyKind: EntityKind? = null,
)

enum class ArenaOutcome {
    ONGOING,
    VICTORY,
    DEFEAT,
}

data class ArenaFightState(
    val active: Boolean = false,
    val arenaEcosystemId: String = "rivers_lakes",
    val playerSpeciesId: String = "bengal_tiger",
    val enemySpeciesId: String = "nile_crocodile",
    val ranked: Boolean = true,
    val tournamentMode: Boolean = false,
    val tournamentRound: Int = 1,
    val playerHp: Float = 150f,
    val playerMaxHp: Float = 150f,
    val enemyHp: Float = 170f,
    val enemyMaxHp: Float = 170f,
    val playerStamina: Float = 100f,
    val enemyStamina: Float = 100f,
    val playerPos: Float = -0.45f,
    val enemyPos: Float = 0.45f,
    val playerLunge: Float = 0f,
    val enemyLunge: Float = 0f,
    val enemyBleedSec: Float = 0f,
    val abilityCooldown: Float = 0f,
    val comboCount: Int = 0,
    val combatLog: String = "Clash of Apex Species! Strike when ready.",
    val outcome: ArenaOutcome = ArenaOutcome.ONGOING,
)

data class BattleRoyaleAgent(
    val id: Int,
    val speciesId: String,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val hp: Float,
    val allied: Boolean,
    val alive: Boolean = true,
)

data class BattleRoyaleState(
    val active: Boolean = false,
    val teamMode: Boolean = false,
    val totalCount: Int = 60,
    val aliveCount: Int = 60,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val joyX: Float = 0f,
    val joyY: Float = 0f,
    val playerHp: Float = 150f,
    val playerMaxHp: Float = 150f,
    val safeZoneRadius: Float = 920f,
    val maxZoneRadius: Float = 920f,
    val kills: Int = 0,
    val alliesCount: Int = 0,
    val abilityCooldown: Float = 0f,
    val agents: List<BattleRoyaleAgent> = emptyList(),
    val killFeed: List<String> = emptyList(),
    val nearbyRival: BattleRoyaleAgent? = null,
    val finished: Boolean = false,
    val placement: Int = 60,
)

class WorldSimulationEngine {
    private val rng = Random(System.currentTimeMillis())
    private var trackAccumulator = 0f

    fun createInitialWorld(ecosystemId: String, species: Species, profile: UserProfile): WorldSimState {
        val eco = GameCatalog.findEcosystem(ecosystemId)
        val stage = LifeStage.fromRaw(profile.lifeStage)
        val maxHp = (species.baseHealth * stage.powerScale + profile.enduranceBonus * 3f)
        val entities = populateEcosystemEntities(ecosystemId, species)
        val props = populateProps(ecosystemId)
        return WorldSimState(
            ecosystemId = ecosystemId,
            health = maxHp,
            maxHealth = maxHp,
            hunger = 88f,
            thirst = 86f,
            energy = 95f,
            bodyTempC = initialTempForEcosystem(ecosystemId),
            weather = eco.defaultWeather,
            props = props,
            entities = entities,
            eventFeed = listOf("Spawned as ${stage.label} ${species.name} in ${eco.name}"),
        )
    }

    private fun initialTempForEcosystem(ecosystemId: String): Float = when (ecosystemId) {
        "arctic_snow", "mountains" -> 36.6f
        "desert" -> 38.4f
        else -> 37.4f
    }

    private fun populateProps(ecosystemId: String): List<WorldProp> {
        val list = mutableListOf<WorldProp>()
        repeat(42) { idx ->
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val dist = 75f + rng.nextFloat() * 610f
            val kind = when {
                ecosystemId == "desert" -> if (idx % 3 == 0) PropKind.ROCK else PropKind.BUSH
                ecosystemId == "oceans_seas" -> if (idx % 2 == 0) PropKind.REED else PropKind.ROCK
                idx % 4 == 0 -> PropKind.ROCK
                idx % 3 == 0 -> PropKind.BUSH
                else -> PropKind.TREE
            }
            list.add(
                WorldProp(
                    x = cos(angle) * dist,
                    y = sin(angle) * dist,
                    kind = kind,
                    scale = 0.75f + rng.nextFloat() * 0.7f,
                    seed = rng.nextFloat() * 10f,
                )
            )
        }
        return list
    }

    private fun populateEcosystemEntities(ecosystemId: String, playerSpecies: Species): List<WorldEntity> {
        val list = mutableListOf<WorldEntity>()
        val waterCoords = listOf(-260f to -180f, 310f to 220f, -80f to 360f)
        waterCoords.forEachIndexed { idx, (wx, wy) ->
            list.add(WorldEntity("water_$idx", "Fresh Waterhole", playerSpecies.id, EntityKind.WATERHOLE, wx, wy, scale = 1.6f))
        }
        list.add(WorldEntity("shelter_0", "Den / Cave Shelter", playerSpecies.id, EntityKind.SHELTER, -380f, 150f, scale = 1.4f))
        list.add(WorldEntity("shelter_1", "Canopy Ridge Shelter", playerSpecies.id, EntityKind.SHELTER, 260f, -310f, scale = 1.4f))

        repeat(7) { idx ->
            val angle = idx * (PI.toFloat() * 2f / 7f)
            list.add(
                WorldEntity(
                    "plant_$idx",
                    "Wild Flora & Berries",
                    playerSpecies.id,
                    EntityKind.FOOD_PLANT,
                    cos(angle) * (190f + idx * 45f),
                    sin(angle) * (190f + idx * 45f),
                )
            )
        }

        val natives = GameCatalog.speciesInEcosystem(ecosystemId)
        val allOthers = (natives + GameCatalog.speciesList.shuffled(rng).take(6)).distinctBy { it.id }

        repeat(12) { idx ->
            val sp = allOthers[idx % allOthers.size]
            val isPred = sp.diet == DietType.CARNIVORE && sp.id != playerSpecies.id
            val kind = if (isPred && idx % 2 == 0) EntityKind.PREDATOR else EntityKind.PREY
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val dist = 140f + rng.nextFloat() * 440f
            list.add(
                WorldEntity(
                    id = "ai_$idx",
                    name = sp.name,
                    speciesId = sp.id,
                    kind = kind,
                    x = cos(angle) * dist,
                    y = sin(angle) * dist,
                    vx = (rng.nextFloat() - 0.5f) * 38f,
                    vy = (rng.nextFloat() - 0.5f) * 38f,
                    hp = sp.baseHealth.toFloat(),
                    maxHp = sp.baseHealth.toFloat(),
                    scale = if (kind == EntityKind.PREDATOR) 1.08f else 0.95f,
                )
            )
        }

        repeat(2) { idx ->
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val dist = 190f + idx * 140f
            list.add(
                WorldEntity(
                    id = "mate_$idx",
                    name = "Compatible ${playerSpecies.name}",
                    speciesId = playerSpecies.id,
                    kind = EntityKind.MATE,
                    x = cos(angle) * dist,
                    y = sin(angle) * dist,
                    vx = (rng.nextFloat() - 0.5f) * 20f,
                    vy = (rng.nextFloat() - 0.5f) * 20f,
                    hp = playerSpecies.baseHealth.toFloat(),
                    maxHp = playerSpecies.baseHealth.toFloat(),
                )
            )
        }
        return list
    }

    fun stepWorld(
        state: WorldSimState,
        dt: Float,
        species: Species,
        profile: UserProfile,
    ): WorldSimState {
        val speedStat = species.baseSpeed + profile.speedBonus.toFloat() * 1.4f
        val targetSpeed = (78f + speedStat * 1.38f) * (if (state.sprinting && state.energy > 8f) 1.62f else 1.0f)

        val joyMag = hypot(state.joyX, state.joyY)
        val canMove = !state.sleeping && joyMag > 0.05f
        val targetVx = if (canMove) state.joyX * targetSpeed else 0f
        val targetVy = if (canMove) state.joyY * targetSpeed else 0f

        // Smooth acceleration & momentum physics
        val accel = (dt * 7.5f).coerceIn(0f, 1f)
        val nextVx = state.playerVx + (targetVx - state.playerVx) * accel
        val nextVy = state.playerVy + (targetVy - state.playerVy) * accel
        val nx = (state.playerX + nextVx * dt).coerceIn(-680f, 680f)
        val ny = (state.playerY + nextVy * dt).coerceIn(-680f, 680f)
        val speedNow = hypot(nextVx, nextVy)
        val angle = if (speedNow > 12f) atan2(nextVy, nextVx) else state.facingAngle

        val enduranceFactor = 1f / (1f + profile.enduranceBonus * 0.02f)
        val energyDelta = when {
            state.sleeping -> 14f * dt
            state.sprinting && canMove -> -8.2f * enduranceFactor * dt
            canMove -> -1.3f * enduranceFactor * dt
            else -> 2.8f * dt
        }

        // Realistic environmental temperature physics
        val isNight = state.timeOfDayHours < 6f || state.timeOfDayHours > 19.5f
        val ambientTargetTemp = when {
            state.inShelter -> 37.3f
            state.weather == WeatherType.SNOW || state.ecosystemId == "arctic_snow" -> if (isNight) 35.1f else 35.9f
            state.weather == WeatherType.HEATWAVE || (state.ecosystemId == "desert" && !isNight) -> 39.4f
            state.season == SeasonType.WINTER -> 36.2f
            else -> 37.4f
        } + (if (state.sprinting) 0.45f else 0f)
        val nextTemp = state.bodyTempC + (ambientTargetTemp - state.bodyTempC) * (dt * 0.15f)
        val tempStress = if (nextTemp < 35.6f || nextTemp > 39.2f) 1.4f else 1.0f

        val weatherThirstMult = if (state.weather == WeatherType.HEATWAVE) 1.6f else 1f
        val nextEnergy = (state.energy + energyDelta * tempStress).coerceIn(0f, 100f)
        val nextHunger = (state.hunger - 0.52f * dt).coerceIn(0f, 100f)
        val nextThirst = (state.thirst - 0.68f * weatherThirstMult * dt).coerceIn(0f, 100f)
        val starvingDamage = if (nextHunger <= 0f || nextThirst <= 0f) 2.2f * dt else 0f
        val regenHealth = if (state.sleeping && nextHunger > 20f && nextThirst > 20f) 4.8f * dt else 0.45f * dt

        val feed = state.eventFeed.toMutableList()
        val newRipples = state.ripples.toMutableList()
        val spawnedCarcasses = mutableListOf<WorldEntity>()
        val killedIds = mutableSetOf<String>()

        // Living AI Ecosystem: predators hunt AI prey, prey flee & herd, all leave tracks
        val currentEntities = state.entities
        val updatedEntities = currentEntities.map { entity ->
            if (entity.id in killedIds) return@map entity
            when (entity.kind) {
                EntityKind.WATERHOLE, EntityKind.SHELTER, EntityKind.FOOD_PLANT, EntityKind.CARCASS -> entity
                EntityKind.PREY, EntityKind.MATE -> {
                    val distToPlayer = hypot(entity.x - nx, entity.y - ny)
                    val nearestPred = currentEntities.firstOrNull {
                        it.kind == EntityKind.PREDATOR && hypot(it.x - entity.x, it.y - entity.y) < 130f
                    }
                    var evx = entity.vx
                    var evy = entity.vy
                    if (entity.kind == EntityKind.PREY && nearestPred != null) {
                        val flee = atan2(entity.y - nearestPred.y, entity.x - nearestPred.x)
                        evx = cos(flee) * 76f
                        evy = sin(flee) * 76f
                    } else if (entity.kind == EntityKind.PREY && distToPlayer < 145f && species.diet == DietType.CARNIVORE) {
                        val fleeAngle = atan2(entity.y - ny, entity.x - nx)
                        evx = cos(fleeAngle) * 74f
                        evy = sin(fleeAngle) * 74f
                    } else if (rng.nextFloat() < 0.03f) {
                        evx = (rng.nextFloat() - 0.5f) * 44f
                        evy = (rng.nextFloat() - 0.5f) * 44f
                    }
                    entity.copy(
                        x = (entity.x + evx * dt).coerceIn(-650f, 650f),
                        y = (entity.y + evy * dt).coerceIn(-650f, 650f),
                        vx = evx,
                        vy = evy,
                    )
                }
                EntityKind.PREDATOR -> {
                    val distToPlayer = hypot(entity.x - nx, entity.y - ny)
                    val nearbyPrey = currentEntities.firstOrNull {
                        it.kind == EntityKind.PREY && it.id !in killedIds && hypot(it.x - entity.x, it.y - entity.y) < 145f
                    }
                    var evx = entity.vx
                    var evy = entity.vy
                    if (distToPlayer < 175f && !state.inShelter) {
                        val chaseAngle = atan2(ny - entity.y, nx - entity.x)
                        evx = cos(chaseAngle) * 64f
                        evy = sin(chaseAngle) * 64f
                    } else if (nearbyPrey != null) {
                        val chasePrey = atan2(nearbyPrey.y - entity.y, nearbyPrey.x - entity.x)
                        evx = cos(chasePrey) * 68f
                        evy = sin(chasePrey) * 68f
                        if (hypot(nearbyPrey.x - entity.x, nearbyPrey.y - entity.y) < 24f && rng.nextFloat() < 0.06f) {
                            killedIds.add(nearbyPrey.id)
                            spawnedCarcasses.add(
                                WorldEntity(
                                    id = "carcass_${rng.nextInt(100000)}",
                                    name = "${nearbyPrey.name} Remains",
                                    speciesId = nearbyPrey.speciesId,
                                    kind = EntityKind.CARCASS,
                                    x = nearbyPrey.x,
                                    y = nearbyPrey.y,
                                )
                            )
                            newRipples.add(CombatRipple(nearbyPrey.x, nearbyPrey.y, 0xFFEF5350, 14f, 0.8f))
                            if (hypot(nearbyPrey.x - nx, nearbyPrey.y - ny) < 320f) {
                                feed.add(0, "Ecosystem: ${entity.name} hunted a ${nearbyPrey.name}")
                            }
                        }
                    } else if (rng.nextFloat() < 0.03f) {
                        evx = (rng.nextFloat() - 0.5f) * 48f
                        evy = (rng.nextFloat() - 0.5f) * 48f
                    }
                    entity.copy(
                        x = (entity.x + evx * dt).coerceIn(-650f, 650f),
                        y = (entity.y + evy * dt).coerceIn(-650f, 650f),
                        vx = evx,
                        vy = evy,
                    )
                }
            }
        }.filterNot { it.id in killedIds } + spawnedCarcasses +
            if (killedIds.isNotEmpty()) listOf(spawnReplacementAnimal(state.ecosystemId, EntityKind.PREY, species)) else emptyList()

        // Leave footprints/tracks on terrain
        trackAccumulator += dt
        val nextTracks = state.tracks
            .map { it.copy(alpha = (it.alpha - 0.08f * dt).coerceAtLeast(0f)) }
            .filter { it.alpha > 0.04f }
            .toMutableList()
        if (trackAccumulator >= 0.28f) {
            trackAccumulator = 0f
            if (speedNow > 16f) {
                nextTracks.add(WorldTrack(nx, ny, angle, 0.55f, isPreyTrack = false))
            }
            updatedEntities
                .filter { (it.kind == EntityKind.PREY || it.kind == EntityKind.PREDATOR) && hypot(it.vx, it.vy) > 20f }
                .take(4)
                .forEach { e ->
                    nextTracks.add(WorldTrack(e.x, e.y, atan2(e.vy, e.vx), 0.42f, isPreyTrack = e.kind == EntityKind.PREY))
                }
        }

        val attacker = updatedEntities.firstOrNull {
            it.kind == EntityKind.PREDATOR && hypot(it.x - nx, it.y - ny) < 34f
        }
        val predatorDamage = if (attacker != null && !state.inShelter) 7.5f * dt else 0f

        val closestInteractive = updatedEntities
            .filter { hypot(it.x - nx, it.y - ny) < 95f }
            .minByOrNull { hypot(it.x - nx, it.y - ny) }

        val inShelterNow = updatedEntities.any {
            it.kind == EntityKind.SHELTER && hypot(it.x - nx, it.y - ny) < 62f
        }

        val steppedRipples = newRipples
            .map { it.copy(radius = it.radius + 95f * dt, alpha = (it.alpha - 1.6f * dt).coerceAtLeast(0f)) }
            .filter { it.alpha > 0.02f }

        val nextTime = (state.timeOfDayHours + dt * 0.12f) % 24f
        val nextFlash = when {
            state.weather == WeatherType.STORM && rng.nextFloat() < 0.012f -> 0.85f
            else -> (state.lightningFlash - 3.5f * dt).coerceAtLeast(0f)
        }

        return state.copy(
            playerX = nx,
            playerY = ny,
            playerVx = nextVx,
            playerVy = nextVy,
            facingAngle = angle,
            sleeping = if (nextEnergy >= 99f) false else state.sleeping,
            inShelter = inShelterNow,
            health = (state.health - starvingDamage - predatorDamage + regenHealth).coerceIn(0f, state.maxHealth),
            hunger = nextHunger,
            thirst = nextThirst,
            energy = nextEnergy,
            bodyTempC = nextTemp,
            timeOfDayHours = nextTime,
            lightningFlash = nextFlash,
            abilityCooldown = (state.abilityCooldown - dt).coerceAtLeast(0f),
            tracks = nextTracks.takeLast(65),
            entities = updatedEntities,
            ripples = steppedRipples,
            eventFeed = feed.take(4),
            nearbyTargetName = closestInteractive?.name,
            nearbyKind = closestInteractive?.kind,
        )
    }

    fun performWorldAction(
        state: WorldSimState,
        species: Species,
        profile: UserProfile,
    ): Pair<WorldSimState, Long> {
        val target = state.entities
            .filter { hypot(it.x - state.playerX, it.y - state.playerY) < 105f }
            .minByOrNull { hypot(it.x - state.playerX, it.y - state.playerY) }

        if (target == null) {
            return state.copy(
                ripples = state.ripples + CombatRipple(state.playerX, state.playerY, species.accentColor, 16f, 0.85f),
                eventFeed = (listOf("Marked territory in ${GameCatalog.findEcosystem(state.ecosystemId).name}") + state.eventFeed).take(4),
                territoryControl = (state.territoryControl + 2f).coerceAtMost(100f),
            ) to 10L
        }

        return when (target.kind) {
            EntityKind.WATERHOLE -> {
                state.copy(
                    thirst = 100f,
                    energy = (state.energy + 12f).coerceAtMost(100f),
                    bodyTempC = (state.bodyTempC - 0.5f).coerceAtLeast(36.8f),
                    ripples = state.ripples + CombatRipple(target.x, target.y, 0xFF38BDF8, 18f, 0.9f),
                    eventFeed = (listOf("Drank fresh water (+Thirst restored)") + state.eventFeed).take(4),
                ) to 12L
            }
            EntityKind.SHELTER -> {
                state.copy(
                    sleeping = !state.sleeping,
                    eventFeed = (listOf(if (!state.sleeping) "Resting inside shelter (recovering)" else "Left shelter to explore") + state.eventFeed).take(4),
                ) to 8L
            }
            EntityKind.FOOD_PLANT, EntityKind.CARCASS -> {
                val restored = if (target.kind == EntityKind.CARCASS) 42f else 28f
                val filtered = state.entities.filterNot { it.id == target.id }
                state.copy(
                    hunger = (state.hunger + restored).coerceAtMost(100f),
                    health = (state.health + 16f).coerceAtMost(state.maxHealth),
                    entities = filtered + spawnReplacementFood(target.kind, species),
                    ripples = state.ripples + CombatRipple(target.x, target.y, 0xFF4ADE80, 20f, 0.9f),
                    eventFeed = (listOf("Ate ${target.name} (+Hunger, +18 XP)") + state.eventFeed).take(4),
                ) to 18L
            }
            EntityKind.PREY, EntityKind.PREDATOR -> {
                val stage = LifeStage.fromRaw(profile.lifeStage)
                val attackPower = (species.baseStrength * stage.powerScale * 0.48f) + profile.strengthBonus * 2f + profile.huntingBonus * 1.5f
                val newHp = target.hp - attackPower
                val ripple = CombatRipple(target.x, target.y, 0xFFEF5350, 18f, 1f)
                if (newHp <= 0f) {
                    val xpGain = if (target.kind == EntityKind.PREDATOR) 65L else 42L
                    val replacement = spawnReplacementAnimal(state.ecosystemId, target.kind, species)
                    val carcass = WorldEntity(
                        id = "carcass_${rng.nextInt(10000)}",
                        name = "${target.name} Feast",
                        speciesId = target.speciesId,
                        kind = EntityKind.CARCASS,
                        x = target.x,
                        y = target.y,
                    )
                    state.copy(
                        hunger = (state.hunger + if (species.diet != DietType.HERBIVORE) 35f else 10f).coerceAtMost(100f),
                        territoryControl = (state.territoryControl + 6f).coerceAtMost(100f),
                        entities = state.entities.filterNot { it.id == target.id } + carcass + replacement,
                        ripples = state.ripples + ripple,
                        eventFeed = (listOf("Defeated ${target.name}! (+$xpGain XP)") + state.eventFeed).take(4),
                    ) to xpGain
                } else {
                    state.copy(
                        entities = state.entities.map { if (it.id == target.id) it.copy(hp = newHp) else it },
                        ripples = state.ripples + ripple,
                        eventFeed = (listOf("Struck ${target.name} for ${attackPower.toInt()} dmg") + state.eventFeed).take(4),
                    ) to 10L
                }
            }
            EntityKind.MATE -> {
                state.copy(
                    territoryControl = (state.territoryControl + 8f).coerceAtMost(100f),
                    ripples = state.ripples + CombatRipple(target.x, target.y, 0xFFF5B82E, 24f, 1f),
                    eventFeed = (listOf("Bonded with ${target.name}! Visit Family tab to raise offspring.") + state.eventFeed).take(4),
                ) to 30L
            }
        }
    }

    fun triggerWorldSpecialAbility(
        state: WorldSimState,
        species: Species,
        profile: UserProfile,
    ): Pair<WorldSimState, Long> {
        if (state.abilityCooldown > 0f) return state to 0L
        val aoeRadius = 170f
        val abilityDmg = species.baseStrength * 0.68f + profile.strengthBonus * 2.4f
        var hits = 0
        val nextEntities = state.entities.mapNotNull { entity ->
            if ((entity.kind == EntityKind.PREY || entity.kind == EntityKind.PREDATOR) &&
                hypot(entity.x - state.playerX, entity.y - state.playerY) < aoeRadius
            ) {
                hits++
                val remaining = entity.hp - abilityDmg
                if (remaining <= 0f) null else entity.copy(hp = remaining)
            } else {
                entity
            }
        }
        val xp = if (hits > 0) hits * 32L else 15L
        return state.copy(
            abilityCooldown = 7f,
            energy = (state.energy - 14f).coerceAtLeast(0f),
            health = (state.health + 18f).coerceAtMost(state.maxHealth),
            entities = nextEntities,
            ripples = state.ripples + CombatRipple(state.playerX, state.playerY, species.primaryColor, 34f, 1f),
            eventFeed = (listOf("${species.specialAbilityName} unleashed! Hit $hits rivals (+$xp XP)") + state.eventFeed).take(4),
        ) to xp
    }

    private fun spawnReplacementFood(kind: EntityKind, species: Species): WorldEntity {
        val angle = rng.nextFloat() * 2f * PI.toFloat()
        val dist = 160f + rng.nextFloat() * 380f
        return WorldEntity(
            id = "food_${rng.nextInt(100000)}",
            name = if (kind == EntityKind.CARCASS) "Fresh Flora" else "Wild Berries",
            speciesId = species.id,
            kind = EntityKind.FOOD_PLANT,
            x = cos(angle) * dist,
            y = sin(angle) * dist,
        )
    }

    private fun spawnReplacementAnimal(ecosystemId: String, kind: EntityKind, playerSpecies: Species): WorldEntity {
        val pool = GameCatalog.speciesInEcosystem(ecosystemId)
        val sp = pool[rng.nextInt(pool.size)]
        val angle = rng.nextFloat() * 2f * PI.toFloat()
        val dist = 260f + rng.nextFloat() * 320f
        return WorldEntity(
            id = "ai_${rng.nextInt(100000)}",
            name = sp.name,
            speciesId = sp.id,
            kind = if (kind == EntityKind.PREDATOR && sp.id != playerSpecies.id) EntityKind.PREDATOR else EntityKind.PREY,
            x = cos(angle) * dist,
            y = sin(angle) * dist,
            vx = (rng.nextFloat() - 0.5f) * 35f,
            vy = (rng.nextFloat() - 0.5f) * 35f,
            hp = sp.baseHealth.toFloat(),
            maxHp = sp.baseHealth.toFloat(),
        )
    }

    fun godSpawnEntity(state: WorldSimState, species: Species, kind: EntityKind): WorldSimState {
        val angle = rng.nextFloat() * 2f * PI.toFloat()
        val x = state.playerX + cos(angle) * 90f
        val y = state.playerY + sin(angle) * 90f
        val spawned = WorldEntity(
            id = "god_${rng.nextInt(100000)}",
            name = if (kind == EntityKind.WATERHOLE) "Spring Oasis" else species.name,
            speciesId = species.id,
            kind = kind,
            x = x,
            y = y,
            hp = species.baseHealth.toFloat(),
            maxHp = species.baseHealth.toFloat(),
            scale = if (kind == EntityKind.WATERHOLE) 1.6f else 1.1f,
        )
        return state.copy(
            entities = state.entities + spawned,
            ripples = state.ripples + CombatRipple(x, y, 0xFFF5B82E, 26f, 1f),
            eventFeed = (listOf("God Mode: Spawned ${spawned.name}") + state.eventFeed).take(4),
        )
    }

    // --- 1v1 ARENA ENGINE ---
    fun startArenaFight(
        playerSpecies: Species,
        enemySpecies: Species,
        arenaEcosystemId: String,
        ranked: Boolean,
        tournamentMode: Boolean,
        tournamentRound: Int,
        profile: UserProfile,
    ): ArenaFightState {
        val pMax = (playerSpecies.baseHealth * 1.4f + profile.enduranceBonus * 4f)
        val eScale = if (tournamentMode) 1f + (tournamentRound - 1) * 0.14f else 1.05f
        val eMax = enemySpecies.baseHealth * 1.4f * eScale
        return ArenaFightState(
            active = true,
            arenaEcosystemId = arenaEcosystemId,
            playerSpeciesId = playerSpecies.id,
            enemySpeciesId = enemySpecies.id,
            ranked = ranked,
            tournamentMode = tournamentMode,
            tournamentRound = tournamentRound,
            playerHp = pMax,
            playerMaxHp = pMax,
            enemyHp = eMax,
            enemyMaxHp = eMax,
            combatLog = "${playerSpecies.name} vs ${enemySpecies.name} — Fight!",
        )
    }

    fun stepArenaFight(state: ArenaFightState, dt: Float): ArenaFightState {
        if (!state.active || state.outcome != ArenaOutcome.ONGOING) return state
        val enemySpecies = GameCatalog.findSpecies(state.enemySpeciesId)
        val nextStaminaP = (state.playerStamina + 14f * dt).coerceAtMost(100f)
        val nextStaminaE = (state.enemyStamina + 12f * dt).coerceAtMost(100f)
        val nextCd = (state.abilityCooldown - dt).coerceAtLeast(0f)
        val nextPLunge = (state.playerLunge - 3.5f * dt).coerceAtLeast(0f)
        val nextELunge = (state.enemyLunge - 3.5f * dt).coerceAtLeast(0f)

        val bleedDmg = if (state.enemyBleedSec > 0f) 4.5f * dt else 0f
        val nextBleed = (state.enemyBleedSec - dt).coerceAtLeast(0f)
        val nextEnemyHp = (state.enemyHp - bleedDmg).coerceAtLeast(0f)
        if (nextEnemyHp <= 0f) {
            return state.copy(enemyHp = 0f, enemyBleedSec = 0f, outcome = ArenaOutcome.VICTORY, combatLog = "Opponent succumbed to critical wounds!")
        }

        var nextPlayerHp = state.playerHp
        var nextLog = state.combatLog
        val dist = kotlin.math.abs(state.enemyPos - state.playerPos)
        var nextEnemyPos = state.enemyPos
        if (dist > 0.34f) {
            nextEnemyPos -= 0.24f * dt
        } else if (nextStaminaE >= 32f && rng.nextFloat() < 0.035f) {
            val dmg = enemySpecies.baseStrength * 0.24f + rng.nextInt(4, 11)
            nextPlayerHp = (nextPlayerHp - dmg).coerceAtLeast(0f)
            nextLog = "${enemySpecies.name} strikes for ${dmg.toInt()} DMG!"
            return state.copy(
                playerHp = nextPlayerHp,
                enemyHp = nextEnemyHp,
                enemyBleedSec = nextBleed,
                playerStamina = nextStaminaP,
                enemyStamina = (nextStaminaE - 28f).coerceAtLeast(0f),
                enemyPos = nextEnemyPos,
                playerLunge = nextPLunge,
                enemyLunge = 1f,
                abilityCooldown = nextCd,
                combatLog = nextLog,
                outcome = if (nextPlayerHp <= 0f) ArenaOutcome.DEFEAT else ArenaOutcome.ONGOING,
            )
        }

        return state.copy(
            enemyHp = nextEnemyHp,
            enemyBleedSec = nextBleed,
            playerStamina = nextStaminaP,
            enemyStamina = nextStaminaE,
            enemyPos = nextEnemyPos,
            playerLunge = nextPLunge,
            enemyLunge = nextELunge,
            abilityCooldown = nextCd,
        )
    }

    fun arenaPlayerAttack(state: ArenaFightState, special: Boolean, profile: UserProfile): ArenaFightState {
        if (state.outcome != ArenaOutcome.ONGOING) return state
        val playerSpecies = GameCatalog.findSpecies(state.playerSpeciesId)
        val cost = if (special) 40f else 18f
        if (special && state.abilityCooldown > 0f) return state
        if (state.playerStamina < cost) {
            return state.copy(combatLog = "Low stamina! Recovering...")
        }
        val crit = rng.nextFloat() < 0.22f
        val baseDmg = if (special) {
            playerSpecies.baseStrength * 0.56f + profile.strengthBonus * 2.2f
        } else {
            (playerSpecies.baseStrength * 0.28f + profile.strengthBonus * 1.2f + rng.nextInt(3, 9)) * (if (crit) 1.45f else 1f)
        }
        val nextEnemyHp = (state.enemyHp - baseDmg).coerceAtLeast(0f)
        val nextOutcome = if (nextEnemyHp <= 0f) ArenaOutcome.VICTORY else ArenaOutcome.ONGOING
        val moveLabel = if (special) playerSpecies.specialAbilityName else if (crit) "CRITICAL Fang Strike" else "Claw / Bite Strike"
        return state.copy(
            enemyHp = nextEnemyHp,
            enemyBleedSec = if (special || crit) 4f else state.enemyBleedSec,
            playerStamina = (state.playerStamina - cost).coerceAtLeast(0f),
            playerLunge = 1f,
            abilityCooldown = if (special) 5.5f else state.abilityCooldown,
            comboCount = state.comboCount + 1,
            combatLog = "$moveLabel dealt ${baseDmg.toInt()} DMG!",
            outcome = nextOutcome,
        )
    }

    fun arenaPlayerDodge(state: ArenaFightState): ArenaFightState {
        if (state.outcome != ArenaOutcome.ONGOING || state.playerStamina < 15f) return state
        return state.copy(
            playerStamina = (state.playerStamina - 15f).coerceAtLeast(0f),
            enemyPos = (state.enemyPos + 0.28f).coerceAtMost(0.7f),
            combatLog = "Evaded backward and created space!",
        )
    }

    // --- BATTLE ROYALE ENGINE ---
    fun startBattleRoyale(playerSpecies: Species, teamMode: Boolean, totalCount: Int, profile: UserProfile): BattleRoyaleState {
        val count = totalCount.coerceIn(50, 100)
        val agents = (1 until count).map { idx ->
            val sp = GameCatalog.speciesList[rng.nextInt(GameCatalog.speciesList.size)]
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val radius = 140f + rng.nextFloat() * 720f
            val allied = teamMode && idx <= 3
            BattleRoyaleAgent(
                id = idx,
                speciesId = if (allied) playerSpecies.id else sp.id,
                x = cos(angle) * radius,
                y = sin(angle) * radius,
                vx = (rng.nextFloat() - 0.5f) * 55f,
                vy = (rng.nextFloat() - 0.5f) * 55f,
                hp = sp.baseHealth.toFloat(),
                allied = allied,
            )
        }
        val maxHp = playerSpecies.baseHealth * 1.45f + profile.enduranceBonus * 4f
        return BattleRoyaleState(
            active = true,
            teamMode = teamMode,
            totalCount = count,
            aliveCount = count,
            playerHp = maxHp,
            playerMaxHp = maxHp,
            alliesCount = agents.count { it.allied },
            agents = agents,
            killFeed = listOf("Battle Royale started with $count wild contenders!"),
        )
    }

    fun stepBattleRoyale(state: BattleRoyaleState, dt: Float, playerSpecies: Species, profile: UserProfile): BattleRoyaleState {
        if (!state.active || state.finished) return state
        val moveSpeed = (95f + (playerSpecies.baseSpeed + profile.speedBonus) * 1.2f)
        val joyMag = hypot(state.joyX, state.joyY)
        val nx = if (joyMag > 0.05f) (state.playerX + state.joyX * moveSpeed * dt).coerceIn(-940f, 940f) else state.playerX
        val ny = if (joyMag > 0.05f) (state.playerY + state.joyY * moveSpeed * dt).coerceIn(-940f, 940f) else state.playerY

        val nextRadius = (state.safeZoneRadius - 10.5f * dt).coerceAtLeast(110f)
        val stormDamage = if (hypot(nx, ny) > nextRadius) 6.5f * dt else 0f
        var nextPlayerHp = (state.playerHp - stormDamage).coerceAtLeast(0f)

        val feed = state.killFeed.toMutableList()
        val nextAgents = state.agents.map { agent ->
            if (!agent.alive) {
                agent
            } else {
                val distFromCenter = hypot(agent.x, agent.y)
                var vx = agent.vx
                var vy = agent.vy
                if (distFromCenter > nextRadius * 0.85f) {
                    val inward = atan2(-agent.y, -agent.x)
                    vx = cos(inward) * 65f
                    vy = sin(inward) * 65f
                } else if (rng.nextFloat() < 0.03f) {
                    vx = (rng.nextFloat() - 0.5f) * 70f
                    vy = (rng.nextFloat() - 0.5f) * 70f
                }
                val ax = agent.x + vx * dt
                val ay = agent.y + vy * dt
                var ahp = agent.hp
                if (hypot(ax, ay) > nextRadius) ahp -= 8f * dt
                if (!agent.allied && rng.nextFloat() < 0.015f) ahp -= rng.nextFloat() * 48f
                if (!agent.allied && hypot(ax - nx, ay - ny) < 42f && rng.nextFloat() < 0.04f) {
                    nextPlayerHp = (nextPlayerHp - 6f).coerceAtLeast(0f)
                }
                if (ahp <= 0f) {
                    val spName = GameCatalog.findSpecies(agent.speciesId).name
                    if (feed.size < 3 || rng.nextFloat() < 0.35f) {
                        feed.add(0, "$spName eliminated by the Wild Zone")
                    }
                    agent.copy(x = ax, y = ay, hp = 0f, alive = false)
                } else {
                    agent.copy(x = ax, y = ay, vx = vx, vy = vy, hp = ahp)
                }
            }
        }

        val rivalsAlive = nextAgents.count { it.alive && !it.allied }
        val totalAlive = 1 + nextAgents.count { it.alive }
        val nearby = nextAgents
            .filter { it.alive && hypot(it.x - nx, it.y - ny) < 135f }
            .minByOrNull { hypot(it.x - nx, it.y - ny) }

        val won = rivalsAlive == 0 && nextPlayerHp > 0f
        val lost = nextPlayerHp <= 0f
        return state.copy(
            playerX = nx,
            playerY = ny,
            playerHp = nextPlayerHp,
            safeZoneRadius = nextRadius,
            aliveCount = totalAlive,
            alliesCount = nextAgents.count { it.alive && it.allied },
            abilityCooldown = (state.abilityCooldown - dt).coerceAtLeast(0f),
            agents = nextAgents,
            killFeed = feed.take(4),
            nearbyRival = nearby,
            finished = won || lost,
            placement = if (won) 1 else totalAlive,
        )
    }

    fun battleRoyaleStrike(state: BattleRoyaleState, playerSpecies: Species, profile: UserProfile): BattleRoyaleState {
        if (state.finished) return state
        val target = state.agents
            .filter { it.alive && !it.allied && hypot(it.x - state.playerX, it.y - state.playerY) < 125f }
            .minByOrNull { hypot(it.x - state.playerX, it.y - state.playerY) } ?: return state

        val dmg = playerSpecies.baseStrength * 0.62f + profile.strengthBonus * 2f
        val remaining = target.hp - dmg
        var kills = state.kills
        val feed = state.killFeed.toMutableList()
        val nextAgents = state.agents.map {
            if (it.id == target.id) {
                if (remaining <= 0f) {
                    kills++
                    val name = GameCatalog.findSpecies(it.speciesId).name
                    feed.add(0, "You eliminated $name!")
                    it.copy(hp = 0f, alive = false)
                } else {
                    it.copy(hp = remaining)
                }
            } else it
        }
        val rivalsAlive = nextAgents.count { it.alive && !it.allied }
        return state.copy(
            kills = kills,
            agents = nextAgents,
            aliveCount = 1 + nextAgents.count { it.alive },
            killFeed = feed.take(4),
            finished = rivalsAlive == 0,
            placement = if (rivalsAlive == 0) 1 else 1 + nextAgents.count { it.alive },
        )
    }

    fun battleRoyaleAllianceOrBetray(state: BattleRoyaleState): BattleRoyaleState {
        val target = state.nearbyRival ?: return state
        val targetName = GameCatalog.findSpecies(target.speciesId).name
        val feed = state.killFeed.toMutableList()
        val nextAgents = state.agents.map {
            if (it.id == target.id) {
                if (it.allied) {
                    feed.add(0, "Betrayed $targetName for lethal ambush damage!")
                    it.copy(allied = false, hp = (it.hp - 75f).coerceAtLeast(0f), alive = it.hp > 75f)
                } else {
                    feed.add(0, "Formed survival alliance with $targetName!")
                    it.copy(allied = true)
                }
            } else it
        }
        val kills = if (target.allied && target.hp <= 75f) state.kills + 1 else state.kills
        val rivalsAlive = nextAgents.count { it.alive && !it.allied }
        return state.copy(
            agents = nextAgents,
            kills = kills,
            alliesCount = nextAgents.count { it.alive && it.allied },
            aliveCount = 1 + nextAgents.count { it.alive },
            killFeed = feed.take(4),
            finished = rivalsAlive == 0,
            placement = if (rivalsAlive == 0) 1 else 1 + nextAgents.count { it.alive },
        )
    }
}
