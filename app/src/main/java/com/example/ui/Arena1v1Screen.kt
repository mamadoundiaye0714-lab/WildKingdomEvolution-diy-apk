package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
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
import com.example.engine.ArenaCombatCanvas
import com.example.engine.ArenaFightState
import com.example.engine.ArenaOutcome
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
import com.example.ui.theme.TerracottaFang
import kotlinx.coroutines.delay

@Composable
fun Arena1v1Screen(
    profile: UserProfile,
    arenaState: ArenaFightState,
    isTvView: Boolean = false,
    onToggleTvView: () -> Unit = {},
    onStartFight: (enemyId: String, arenaEcoId: String, ranked: Boolean, tournament: Boolean, round: Int) -> Unit,
    onAttack: (special: Boolean) -> Unit,
    onDodge: () -> Unit,
    onStopArena: () -> Unit,
    onBack: () -> Unit,
    innerPadding: PaddingValues,
) {
    DisposableEffect(Unit) {
        onDispose { onStopArena() }
    }

    if (!arenaState.active) {
        var selectedEnemyId by remember { mutableStateOf("nile_crocodile") }
        var selectedArenaId by remember { mutableStateOf("rivers_lakes") }
        var ranked by remember { mutableStateOf(true) }
        var tournament by remember { mutableStateOf(false) }

        val playerSpecies = GameCatalog.findSpecies(profile.activeSpeciesId)
        val enemySpecies = GameCatalog.findSpecies(selectedEnemyId)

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
                val maxW = if (isTvView) 1100.dp else 720.dp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().widthIn(max = maxW),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)).testTag("arena_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text("1V1 ANIMAL ARENA", style = MaterialTheme.typography.headlineMedium, color = AmberGlow)
                            Text("Arena Wins: ${profile.arenaWins} • Rating ${profile.dominanceRating}", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                        }
                    }
                    TvModeTogglePill(isTvView = isTvView, onToggle = onToggleTvView, modifier = Modifier.testTag("arena_tv_toggle_btn"))
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, TerracottaFang.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp).height(180.dp),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.bg_arena_tiger_croc),
                            contentDescription = "1v1 Arena",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(Color.Transparent, ObsidianForest.copy(alpha = 0.92f)))
                            )
                        )
                        Row(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("YOUR FIGHTER", style = MaterialTheme.typography.labelSmall, color = OasisTeal)
                                Text(playerSpecies.name, style = MaterialTheme.typography.titleLarge)
                            }
                            Text("VS", style = MaterialTheme.typography.headlineMedium, color = SavannaGold)
                            Column(horizontalAlignment = Alignment.End) {
                                Text("CHALLENGER", style = MaterialTheme.typography.labelSmall, color = CrimsonDanger)
                                Text(enemySpecies.name, style = MaterialTheme.typography.titleLarge)
                            }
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
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Select Combat Arena", style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameCatalog.ecosystems.take(5).forEach { eco ->
                                FilterChip(
                                    selected = selectedArenaId == eco.id,
                                    onClick = { selectedArenaId = eco.id },
                                    label = { Text(eco.name) },
                                )
                            }
                        }

                        Text("Choose Opponent Species", style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameCatalog.speciesList.forEach { sp ->
                                FilterChip(
                                    selected = selectedEnemyId == sp.id,
                                    onClick = { selectedEnemyId = sp.id },
                                    label = { Text(sp.name) },
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Ranked Battle (+45 Dominance)", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = ranked, onCheckedChange = { ranked = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("3-Round Championship Tournament", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = tournament, onCheckedChange = { tournament = it })
                        }

                        Button(
                            onClick = { onStartFight(selectedEnemyId, selectedArenaId, ranked, tournament, 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaFang, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_arena_fight_btn"),
                        ) {
                            Icon(Icons.Default.SportsMma, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (tournament) "Enter Tournament (Round 1/3)" else "Start 1v1 Fight")
                        }
                    }
                }
            }
        }
    } else {
        // Active 1v1 Combat Arena
        val playerSp = GameCatalog.findSpecies(arenaState.playerSpeciesId)
        val enemySp = GameCatalog.findSpecies(arenaState.enemySpeciesId)
        var animTime by remember { mutableFloatStateOf(0f) }
        val fightFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            if (isTvView) {
                runCatching { fightFocus.requestFocus() }
            }
            while (true) {
                delay(33L)
                animTime += 0.033f
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(fightFocus)
                .focusable()
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.ButtonA, Key.DirectionCenter, Key.Enter -> {
                                onAttack(false)
                                true
                            }
                            Key.ButtonX, Key.Spacebar -> {
                                onAttack(true)
                                true
                            }
                            Key.ButtonB, Key.DirectionLeft -> {
                                onDodge()
                                true
                            }
                            else -> false
                        }
                    } else false
                },
        ) {
            ArenaCombatCanvas(arenaState = arenaState, animTimeSec = animTime, modifier = Modifier.fillMaxSize())

            // Top Health HUD
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = innerPadding.calculateTopPadding() + 8.dp, start = 14.dp, end = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(color = ObsidianForest.copy(alpha = 0.82f), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            IconButton(onClick = onStopArena, modifier = Modifier.testTag("arena_exit_fight_btn")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit Arena", tint = Color.White)
                            }
                            Text(
                                if (arenaState.tournamentMode) "TOURNAMENT ROUND ${arenaState.tournamentRound}/3" else if (arenaState.ranked) "RANKED 1V1 DUEL" else "EXHIBITION DUEL",
                                style = MaterialTheme.typography.labelMedium,
                                color = SavannaGold,
                            )
                            Text("Combo x${arenaState.comboCount}", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(playerSp.name, style = MaterialTheme.typography.labelLarge, color = EmeraldVital)
                                LinearProgressIndicator(
                                    progress = { (arenaState.playerHp / arenaState.playerMaxHp).coerceIn(0f, 1f) },
                                    color = EmeraldVital,
                                    trackColor = Color.Black,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                )
                                Text("HP ${arenaState.playerHp.toInt()} • STM ${arenaState.playerStamina.toInt()}", style = MaterialTheme.typography.labelSmall)
                            }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(enemySp.name, style = MaterialTheme.typography.labelLarge, color = CrimsonDanger)
                                LinearProgressIndicator(
                                    progress = { (arenaState.enemyHp / arenaState.enemyMaxHp).coerceIn(0f, 1f) },
                                    color = CrimsonDanger,
                                    trackColor = Color.Black,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                )
                                val bleedLabel = if (arenaState.enemyBleedSec > 0f) " • BLEED ${arenaState.enemyBleedSec.toInt() + 1}s" else ""
                                Text("HP ${arenaState.enemyHp.toInt()}$bleedLabel", style = MaterialTheme.typography.labelSmall, color = if (arenaState.enemyBleedSec > 0f) TerracottaFang else Color.Unspecified)
                            }
                        }
                        Text(arenaState.combatLog, style = MaterialTheme.typography.bodyMedium, color = AmberGlow)
                    }
                }
            }

            if (arenaState.outcome == ArenaOutcome.ONGOING) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = innerPadding.calculateBottomPadding() + 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isTvView) {
                        TvControllerHintBar(
                            hints = listOf(
                                "B / Left" to "Dodge",
                                "A / OK" to "Strike",
                                "X / Space" to "Special",
                            ),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = if (isTvView) 860.dp else 720.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDodge,
                            border = BorderStroke(1.dp, OasisTeal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(54.dp).tvFocusHighlight(RoundedCornerShape(14.dp), OasisTeal).testTag("arena_dodge_btn"),
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = OasisTeal, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTvView) "[B] Dodge" else "Dodge", color = OasisTeal)
                        }
                        Button(
                            onClick = { onAttack(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.2f).height(54.dp).tvFocusHighlight(RoundedCornerShape(14.dp)).testTag("arena_strike_btn"),
                        ) {
                            Icon(Icons.Default.SportsMma, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTvView) "[A] Strike" else "Strike")
                        }
                        Button(
                            onClick = { onAttack(true) },
                            enabled = arenaState.abilityCooldown <= 0f,
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaFang, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.3f).height(54.dp).tvFocusHighlight(RoundedCornerShape(14.dp), TerracottaFang).testTag("arena_special_btn"),
                        ) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            val spLabel = if (arenaState.abilityCooldown > 0f) "${arenaState.abilityCooldown.toInt() + 1}s" else if (isTvView) "[X] Special" else "Special"
                            Text(spLabel)
                        }
                    }
                }
            } else {
                // Victory / Defeat Overlay
                Surface(
                    color = MossSurface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, if (arenaState.outcome == ArenaOutcome.VICTORY) SavannaGold else CrimsonDanger),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp).widthIn(max = 420.dp),
                ) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (arenaState.outcome == ArenaOutcome.VICTORY) SavannaGold else CrimsonDanger,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            if (arenaState.outcome == ArenaOutcome.VICTORY) "APEX VICTORY!" else "DEFEATED IN ARENA",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AmberGlow,
                        )
                        Text(
                            if (arenaState.outcome == ArenaOutcome.VICTORY) "You earned XP & Dominance Rating!" else "Evolve your species or try a new strategy.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (arenaState.outcome == ArenaOutcome.VICTORY && arenaState.tournamentMode && arenaState.tournamentRound < 3) {
                            val nextEnemy = GameCatalog.speciesList[(arenaState.tournamentRound * 5) % GameCatalog.speciesList.size].id
                            Button(
                                onClick = {
                                    onStartFight(nextEnemy, arenaState.arenaEcosystemId, arenaState.ranked, true, arenaState.tournamentRound + 1)
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text("Next Round (${arenaState.tournamentRound + 1}/3)")
                            }
                        }
                        Button(
                            onClick = onStopArena,
                            colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("arena_done_btn"),
                        ) {
                            Text("Return to Arena Lobby")
                        }
                    }
                }
            }
        }
    }
}
