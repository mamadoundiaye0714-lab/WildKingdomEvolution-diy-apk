package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.BattleRoyaleCanvas
import com.example.engine.BattleRoyaleState
import com.example.model.GameCatalog
import com.example.model.UserProfile
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepCanopy
import com.example.ui.theme.EmeraldVital
import com.example.ui.theme.MossSurface
import com.example.ui.theme.OasisTeal
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.SavannaGold
import kotlinx.coroutines.delay

@Composable
fun BattleRoyaleScreen(
    profile: UserProfile,
    brState: BattleRoyaleState,
    isTvView: Boolean = false,
    onToggleTvView: () -> Unit = {},
    onStartBr: (teamMode: Boolean, totalCount: Int) -> Unit,
    onJoystick: (Float, Float) -> Unit,
    onStrike: () -> Unit,
    onAllianceOrBetray: () -> Unit,
    onStopBr: () -> Unit,
    onBack: () -> Unit,
    innerPadding: PaddingValues,
) {
    DisposableEffect(Unit) {
        onDispose { onStopBr() }
    }

    val playerSpecies = GameCatalog.findSpecies(profile.activeSpeciesId)

    if (!brState.active) {
        var totalCount by remember { mutableIntStateOf(60) }
        var teamMode by remember { mutableStateOf(false) }

        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().widthIn(max = if (isTvView) 1100.dp else 720.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)).testTag("br_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text("ANIMAL BATTLE ROYALE", style = MaterialTheme.typography.headlineMedium, color = AmberGlow)
                            Text("BR Crowns: ${profile.battleRoyaleWins} • ${playerSpecies.name}", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                        }
                    }
                    TvModeTogglePill(isTvView = isTvView, onToggle = onToggleTvView, modifier = Modifier.testTag("br_tv_toggle_btn"))
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp).height(190.dp),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.bg_battle_royale),
                            contentDescription = "Animal Battle Royale",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(Color.Transparent, ObsidianForest.copy(alpha = 0.92f)))
                            )
                        )
                        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                            Text("50–100 ANIMALS • SHRINKING WILD ZONE", style = MaterialTheme.typography.labelMedium, color = SavannaGold)
                            Text("Survive, form alliances, betray rivals, and claim the Wild Crown.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                Surface(
                    color = DeepCanopy,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Lobby Size (Contenders)", style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(50, 75, 100).forEach { count ->
                                FilterChip(
                                    selected = totalCount == count,
                                    onClick = { totalCount = count },
                                    label = { Text("$count Animals") },
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Pack / Team Mode", style = MaterialTheme.typography.bodyLarge)
                                Text("Drop with 3 allied ${playerSpecies.name} packmates", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = teamMode, onCheckedChange = { teamMode = it })
                        }
                        Button(
                            onClick = { onStartBr(teamMode, totalCount) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_br_btn"),
                        ) {
                            Icon(Icons.Default.Whatshot, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Drop into $totalCount-Animal Battle Royale")
                        }
                    }
                }
            }
        }
    } else {
        var animTime by remember { mutableFloatStateOf(0f) }
        val brFocus = remember { FocusRequester() }
        val dpadTracker = remember { DpadMotionTracker(onJoystick) }
        LaunchedEffect(Unit) {
            if (isTvView) {
                runCatching { brFocus.requestFocus() }
            }
            while (true) {
                delay(33L)
                animTime += 0.033f
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(brFocus)
                .focusable()
                .onKeyEvent { event ->
                    if (dpadTracker.handleKey(event)) return@onKeyEvent true
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.ButtonA, Key.DirectionCenter, Key.Enter -> {
                                onStrike()
                                true
                            }
                            Key.ButtonY -> {
                                onAllianceOrBetray()
                                true
                            }
                            else -> false
                        }
                    } else false
                },
        ) {
            BattleRoyaleCanvas(
                brState = brState,
                playerSpecies = playerSpecies,
                animTimeSec = animTime,
                modifier = Modifier.fillMaxSize(),
            )

            // Top Battle Royale HUD
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = innerPadding.calculateTopPadding() + 8.dp, start = 12.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(color = ObsidianForest.copy(alpha = 0.84f), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onStopBr, modifier = Modifier.testTag("br_exit_match_btn")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave Battle Royale", tint = Color.White)
                            }
                            Text("ALIVE ${brState.aliveCount}/${brState.totalCount}", style = MaterialTheme.typography.titleMedium, color = SavannaGold)
                            Text("KILLS ${brState.kills} • ALLIES ${brState.alliesCount}", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                        }
                        LinearProgressIndicator(
                            progress = { (brState.playerHp / brState.playerMaxHp).coerceIn(0f, 1f) },
                            color = EmeraldVital,
                            trackColor = Color.Black,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Zone Radius: ${brState.safeZoneRadius.toInt()}m", style = MaterialTheme.typography.labelSmall, color = CrimsonDanger)
                            Text("HP: ${brState.playerHp.toInt()}/${brState.playerMaxHp.toInt()}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                brState.killFeed.firstOrNull()?.let { feed ->
                    Surface(color = ObsidianForest.copy(alpha = 0.72f), shape = RoundedCornerShape(10.dp)) {
                        Text(feed, style = MaterialTheme.typography.bodyMedium, color = AmberGlow, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }

            if (!brState.finished) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = innerPadding.calculateBottomPadding() + 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    if (isTvView) {
                        TvRemoteDpadHud(onMove = onJoystick, modifier = Modifier.testTag("br_tv_dpad"))
                        TvControllerHintBar(
                            hints = listOf(
                                "D-Pad" to "Move",
                                "A / OK" to "Hunt",
                                "Y" to "Ally/Betray",
                            ),
                        )
                    } else {
                        VirtualJoystick(onMove = onJoystick, modifier = Modifier.testTag("br_joystick"))
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        brState.nearbyRival?.let { nearby ->
                            OutlinedButton(
                                onClick = onAllianceOrBetray,
                                border = BorderStroke(1.dp, if (nearby.allied) CrimsonDanger else OasisTeal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp).testTag("br_diplomacy_btn"),
                            ) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = if (nearby.allied) CrimsonDanger else OasisTeal, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (nearby.allied) "Betray Ally" else "Form Alliance",
                                    color = if (nearby.allied) CrimsonDanger else OasisTeal,
                                )
                            }
                        }

                        Button(
                            onClick = onStrike,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger, contentColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(54.dp).testTag("br_strike_btn"),
                        ) {
                            Icon(Icons.Default.SportsMma, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Hunt Nearby")
                        }
                    }
                }
            } else {
                val won = brState.placement == 1
                Surface(
                    color = MossSurface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, if (won) SavannaGold else CrimsonDanger),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp).widthIn(max = 420.dp),
                ) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = if (won) SavannaGold else CrimsonDanger, modifier = Modifier.size(48.dp))
                        Text(
                            if (won) "#1 APEX SURVIVOR!" else "PLACED #${brState.placement}/${brState.totalCount}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AmberGlow,
                        )
                        Text("Eliminations: ${brState.kills} • XP & Dominance synced to Cloud Leaderboard", style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = onStopBr,
                            colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("br_done_btn"),
                        ) {
                            Text("Return to Battle Royale Hub")
                        }
                    }
                }
            }
        }
    }
}
