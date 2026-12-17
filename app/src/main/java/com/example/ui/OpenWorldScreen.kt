package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.EntityKind
import com.example.engine.WildWorldCanvas
import com.example.engine.WorldSimState
import com.example.model.CameraPerspective
import com.example.model.GameCatalog
import com.example.model.LifeStage
import com.example.model.SeasonType
import com.example.model.UserProfile
import com.example.model.WeatherType
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldVital
import com.example.ui.theme.OasisTeal
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.SavannaGold
import com.example.ui.theme.TerracottaFang
import kotlinx.coroutines.delay

@Composable
fun OpenWorldScreen(
    profile: UserProfile,
    simState: WorldSimState,
    audioMuted: Boolean,
    isTvView: Boolean = false,
    onSetRunning: (Boolean) -> Unit,
    onJoystick: (Float, Float) -> Unit,
    onToggleSprint: () -> Unit,
    onToggleSleep: () -> Unit,
    onToggleScent: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleTvView: () -> Unit = {},
    onCameraChange: (CameraPerspective) -> Unit,
    onPrimaryAction: () -> Unit,
    onSpecialAction: () -> Unit,
    onGodWeather: (WeatherType) -> Unit,
    onGodSeason: (SeasonType) -> Unit,
    onGodToggleDayNight: () -> Unit,
    onGodSpawn: (EntityKind) -> Unit,
    onBack: () -> Unit,
    innerPadding: PaddingValues,
) {
    val eco = GameCatalog.findEcosystem(simState.ecosystemId)
    val species = GameCatalog.findSpecies(profile.activeSpeciesId)
    val stage = LifeStage.fromRaw(profile.lifeStage)

    var animTime by remember { mutableFloatStateOf(0f) }
    val rootFocus = remember { FocusRequester() }
    val dpadTracker = remember { DpadMotionTracker(onJoystick) }

    LaunchedEffect(Unit) {
        if (isTvView) {
            runCatching { rootFocus.requestFocus() }
        }
        while (true) {
            delay(33L)
            animTime += 0.033f
        }
    }

    DisposableEffect(Unit) {
        onSetRunning(true)
        onDispose { onSetRunning(false) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(rootFocus)
            .focusable()
            .onKeyEvent { event ->
                if (dpadTracker.handleKey(event)) return@onKeyEvent true
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.ButtonA, Key.DirectionCenter, Key.Enter -> {
                            onPrimaryAction()
                            true
                        }
                        Key.ButtonX, Key.Spacebar -> {
                            onSpecialAction()
                            true
                        }
                        Key.ButtonY -> {
                            onToggleScent()
                            true
                        }
                        Key.ButtonL1 -> {
                            onToggleSprint()
                            true
                        }
                        Key.ButtonR1 -> {
                            val cams = CameraPerspective.entries
                            onCameraChange(cams[(cams.indexOf(simState.cameraPerspective) + 1) % cams.size])
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            },
    ) {
        // 1. Living 3D-Projected Ecosystem Canvas
        WildWorldCanvas(
            simState = simState,
            ecosystem = eco,
            playerSpecies = species,
            animTimeSec = animTime,
            playerStage = stage,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Top Survival HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    start = 12.dp,
                    end = 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = ObsidianForest.copy(alpha = 0.78f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("world_back_btn")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Menu", tint = Color.White)
                            }
                            Column {
                                Text("${eco.name} • ${species.name}", style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                                val hour = simState.timeOfDayHours.toInt()
                                val min = ((simState.timeOfDayHours - hour) * 60).toInt()
                                val dayPhase = when {
                                    simState.timeOfDayHours in 5.5f..8f -> "Dawn"
                                    simState.timeOfDayHours in 8f..17f -> "Day"
                                    simState.timeOfDayHours in 17f..20f -> "Golden Hour"
                                    else -> "Night"
                                }
                                val shelterTag = if (simState.inShelter) " • Sheltered" else ""
                                Text(
                                    "${stage.label} • %02d:%02d ($dayPhase) • ${"%.1f".format(simState.bodyTempC)}°C • ${simState.weather.label}$shelterTag".format(hour, min),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Terr ${simState.territoryControl.toInt()}%", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                            IconButton(onClick = onToggleAudio, modifier = Modifier.testTag("world_audio_btn")) {
                                Icon(
                                    imageVector = if (audioMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = if (audioMuted) "Unmute Natural Audio" else "Mute Natural Audio",
                                    tint = if (audioMuted) MaterialTheme.colorScheme.onSurfaceVariant else SavannaGold,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        VitalMeterBar("HP", simState.health, simState.maxHealth, CrimsonDanger, Icons.Default.Favorite, Modifier.weight(1f))
                        VitalMeterBar("Hunger", simState.hunger, 100f, SavannaGold, Icons.Default.Restaurant, Modifier.weight(1f))
                        VitalMeterBar("Thirst", simState.thirst, 100f, OasisTeal, Icons.Default.WaterDrop, Modifier.weight(1f))
                        VitalMeterBar("Energy", simState.energy, 100f, EmeraldVital, Icons.Default.Bolt, Modifier.weight(1f))
                    }
                }
            }

            // Camera Perspective Bar (3rd Person / 1st Person / God Mode + TV View)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CameraPerspective.entries.forEach { cam ->
                    FilterChip(
                        selected = simState.cameraPerspective == cam,
                        onClick = { onCameraChange(cam) },
                        label = { Text(cam.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SavannaGold,
                            selectedLabelColor = ObsidianForest,
                            containerColor = ObsidianForest.copy(alpha = 0.72f),
                        ),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp)).testTag("cam_${cam.name}"),
                    )
                }
                TvModeTogglePill(
                    isTvView = isTvView,
                    onToggle = onToggleTvView,
                    modifier = Modifier.testTag("world_tv_toggle_btn"),
                )
            }

            // God Mode Controls when active
            if (simState.cameraPerspective == CameraPerspective.GOD_MODE) {
                Surface(
                    color = ObsidianForest.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SavannaGold.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = onGodToggleDayNight, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Day/Night")
                        }
                        Button(
                            onClick = {
                                val all = WeatherType.entries
                                val next = all[(all.indexOf(simState.weather) + 1) % all.size]
                                onGodWeather(next)
                            },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Weather: ${simState.weather.label}")
                        }
                        Button(
                            onClick = {
                                val all = SeasonType.entries
                                val next = all[(all.indexOf(simState.season) + 1) % all.size]
                                onGodSeason(next)
                            },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Season: ${simState.season.label}")
                        }
                        Button(onClick = { onGodSpawn(EntityKind.PREY) }, modifier = Modifier.height(48.dp)) {
                            Text("+Prey")
                        }
                        Button(onClick = { onGodSpawn(EntityKind.PREDATOR) }, modifier = Modifier.height(48.dp)) {
                            Text("+Predator")
                        }
                        Button(onClick = { onGodSpawn(EntityKind.WATERHOLE) }, modifier = Modifier.height(48.dp)) {
                            Text("+Oasis")
                        }
                    }
                }
            }

            // World Event Ticker
            simState.eventFeed.firstOrNull()?.let { event ->
                Surface(
                    color = ObsidianForest.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = event,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberGlow,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // 3. Bottom Controls (Virtual Joystick + Survival/Combat Action Wheel)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = innerPadding.calculateBottomPadding() + 18.dp,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (isTvView) {
                TvRemoteDpadHud(
                    onMove = onJoystick,
                    modifier = Modifier.testTag("world_tv_dpad"),
                )
                TvControllerHintBar(
                    hints = listOf(
                        "D-Pad" to "Move",
                        "A / OK" to "Action",
                        "X" to "Special",
                        "Y" to "Scent",
                        "R1" to "Cam",
                    ),
                    modifier = Modifier.widthIn(max = 460.dp),
                )
            } else {
                VirtualJoystick(
                    onMove = onJoystick,
                    modifier = Modifier.testTag("world_joystick"),
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallFloatingActionButton(
                        onClick = onToggleScent,
                        containerColor = if (simState.scentSense) OasisTeal else ObsidianForest.copy(alpha = 0.85f),
                        contentColor = if (simState.scentSense) ObsidianForest else Color.White,
                        modifier = Modifier.size(48.dp).testTag("world_scent_btn"),
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = "Scent Tracking")
                    }
                    SmallFloatingActionButton(
                        onClick = onToggleSleep,
                        containerColor = if (simState.sleeping) OasisTeal else ObsidianForest.copy(alpha = 0.85f),
                        contentColor = if (simState.sleeping) ObsidianForest else Color.White,
                        modifier = Modifier.size(48.dp).testTag("world_sleep_btn"),
                    ) {
                        Icon(Icons.Default.Bedtime, contentDescription = "Sleep & Recover")
                    }
                    SmallFloatingActionButton(
                        onClick = onToggleSprint,
                        containerColor = if (simState.sprinting) SavannaGold else ObsidianForest.copy(alpha = 0.85f),
                        contentColor = if (simState.sprinting) ObsidianForest else Color.White,
                        modifier = Modifier.size(48.dp).testTag("world_sprint_btn"),
                    ) {
                        Icon(Icons.Default.DirectionsRun, contentDescription = "Sprint")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onSpecialAction,
                        enabled = simState.abilityCooldown <= 0f,
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaFang, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp).testTag("world_special_btn"),
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (simState.abilityCooldown > 0f) "${simState.abilityCooldown.toInt() + 1}s" else species.specialAbilityName)
                    }

                    val actionLabel = when (simState.nearbyKind) {
                        EntityKind.WATERHOLE -> "Drink"
                        EntityKind.SHELTER -> "Shelter"
                        EntityKind.FOOD_PLANT, EntityKind.CARCASS -> "Eat"
                        EntityKind.MATE -> "Court"
                        EntityKind.PREY, EntityKind.PREDATOR -> "Hunt"
                        null -> "Roar"
                    }
                    Button(
                        onClick = onPrimaryAction,
                        colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp).testTag("world_action_btn"),
                    ) {
                        Icon(Icons.Default.Pets, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}
