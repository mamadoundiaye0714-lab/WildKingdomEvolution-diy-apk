package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.model.GameCatalog
import com.example.model.LifeStage
import com.example.model.UserProfile
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.DeepCanopy
import com.example.ui.theme.MossSurface
import com.example.ui.theme.OasisTeal
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.SavannaGold
import com.example.ui.theme.TerracottaFang

private data class TvGameModeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val bannerRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val onLaunch: () -> Unit,
)

@Composable
fun TvGameHubScreen(
    profileState: UiState<UserProfile>,
    familyCount: Int,
    onToggleTvView: () -> Unit,
    onSelectEcosystem: (String) -> Unit,
    onNavigateOpenWorld: (godMode: Boolean) -> Unit,
    onNavigateSpecies: () -> Unit,
    onNavigateFamily: () -> Unit,
    onNavigateArena: () -> Unit,
    onNavigateBattleRoyale: () -> Unit,
    onNavigateMultiplayer: () -> Unit,
    innerPadding: PaddingValues,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    when (profileState) {
        UiState.Loading -> {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SavannaGold)
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(profileState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val profile = profileState.data
            val activeSpecies = GameCatalog.findSpecies(profile.activeSpeciesId)
            val activeEco = GameCatalog.findEcosystem(profile.activeEcosystemId)
            val stage = LifeStage.fromRaw(profile.lifeStage)

            val modes = remember(familyCount, activeEco.id) {
                listOf(
                    TvGameModeItem(
                        id = "open_world",
                        title = "Open World Survival",
                        subtitle = "Explore 8 living ecosystems, track scents, hunt prey, drink, sleep, and survive weather cycles.",
                        bannerRes = activeEco.bannerRes,
                        icon = Icons.Default.Explore,
                        accent = OasisTeal,
                        onLaunch = { onNavigateOpenWorld(false) },
                    ),
                    TvGameModeItem(
                        id = "arena",
                        title = "1v1 Animal Arena",
                        subtitle = "Broadcast ranked duels & 3-round apex tournaments with critical fangs and bleed effects.",
                        bannerRes = R.drawable.bg_arena_tiger_croc,
                        icon = Icons.Default.SportsMma,
                        accent = TerracottaFang,
                        onLaunch = onNavigateArena,
                    ),
                    TvGameModeItem(
                        id = "battle_royale",
                        title = "Animal Battle Royale",
                        subtitle = "50 to 100 animals in a shrinking Wild Zone. Form survival alliances or betray rivals.",
                        bannerRes = R.drawable.bg_battle_royale,
                        icon = Icons.Default.Whatshot,
                        accent = Color(0xFFEF5350),
                        onLaunch = onNavigateBattleRoyale,
                    ),
                    TvGameModeItem(
                        id = "species",
                        title = "30 Species & Evolution",
                        subtitle = "Unlock mammals, birds, reptiles, marine & insects and evolve genetic attributes.",
                        bannerRes = R.drawable.bg_jungle_oasis,
                        icon = Icons.Default.Pets,
                        accent = SavannaGold,
                        onLaunch = onNavigateSpecies,
                    ),
                    TvGameModeItem(
                        id = "family",
                        title = "Family & Dynasty ($familyCount)",
                        subtitle = "Court compatible mates, raise babies across life stages, and inherit traits across generations.",
                        bannerRes = R.drawable.bg_arctic_pack,
                        icon = Icons.Default.Groups,
                        accent = Color(0xFFFF758F),
                        onLaunch = onNavigateFamily,
                    ),
                    TvGameModeItem(
                        id = "multiplayer",
                        title = "Multiplayer & Leaderboards",
                        subtitle = "Join live public servers, create private friend rooms, manage clans & climb global ranks.",
                        bannerRes = R.drawable.bg_savanna_pride,
                        icon = Icons.Default.Public,
                        accent = OasisTeal,
                        onLaunch = onNavigateMultiplayer,
                    ),
                    TvGameModeItem(
                        id = "god_mode",
                        title = "God Mode Sandbox",
                        subtitle = "Control weather, seasons, day/night cycles, and spawn wildlife freely on the big screen.",
                        bannerRes = R.drawable.bg_savanna_pride,
                        icon = Icons.Default.AutoAwesome,
                        accent = AmberGlow,
                        onLaunch = { onNavigateOpenWorld(true) },
                    ),
                )
            }

            var focusedModeId by remember { mutableStateOf("open_world") }
            val featuredMode = modes.firstOrNull { it.id == focusedModeId } ?: modes.first()

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 28.dp,
                    end = 28.dp,
                    top = innerPadding.calculateTopPadding() + 14.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize().testTag("tv_hub_root"),
            ) {
                // 1. 10-Foot Living Room Console Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 1200.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                color = DeepCanopy,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, SavannaGold.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Icon(Icons.Default.Tv, contentDescription = null, tint = SavannaGold, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text("WILD KINGDOM TV", style = MaterialTheme.typography.titleLarge, color = AmberGlow)
                                        Text("${activeSpecies.name} • ${stage.label} • Gen ${profile.generation}", style = MaterialTheme.typography.labelSmall, color = OasisTeal)
                                    }
                                }
                            }
                            Surface(
                                color = MossSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Text(
                                    "XP ${profile.xp} • Dominance ${profile.dominanceRating}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SavannaGold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = onToggleTvView,
                                color = DeepCanopy,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, OasisTeal.copy(alpha = 0.65f)),
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)).testTag("tv_toggle_mobile_btn"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Icon(Icons.Default.Smartphone, contentDescription = "Switch to Mobile View", tint = OasisTeal, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mobile View", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                            IconButton(
                                onClick = { signOutUser(credentialManager, scope) },
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)).testTag("tv_sign_out_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // 2. Widescreen 10-Foot Featured Game Showcase
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, featuredMode.accent.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 1200.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                            Image(
                                painter = painterResource(id = featuredMode.bannerRes),
                                contentDescription = featuredMode.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                ObsidianForest.copy(alpha = 0.96f),
                                                ObsidianForest.copy(alpha = 0.78f),
                                                Color.Transparent,
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .widthIn(max = 620.dp)
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SpeciesAvatarBadge(activeSpecies, size = 44.dp)
                                    RarityBadge(activeSpecies.rarity)
                                    Text(activeEco.name.uppercase(), style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                                }
                                Text(featuredMode.title, style = MaterialTheme.typography.headlineMedium, color = AmberGlow)
                                Text(featuredMode.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.92f))
                                Button(
                                    onClick = featuredMode.onLaunch,
                                    colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .tvFocusHighlight(RoundedCornerShape(14.dp))
                                        .testTag("tv_launch_featured_btn"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play ${featuredMode.title}")
                                }
                            }
                        }
                    }
                }

                // 3. Horizontal Shelf: Playable Game Modes (10-foot D-Pad Carousel)
                item {
                    Column(modifier = Modifier.fillMaxWidth().widthIn(max = 1200.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("GAME MODES • SELECT ON TV", style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("tv_modes_row"),
                        ) {
                            items(modes, key = { it.id }) { mode ->
                                Surface(
                                    color = MossSurface,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(
                                        if (mode.id == focusedModeId) 2.dp else 1.dp,
                                        if (mode.id == focusedModeId) mode.accent else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .width(248.dp)
                                        .height(148.dp)
                                        .tvFocusHighlight(
                                            shape = RoundedCornerShape(20.dp),
                                            glowColor = mode.accent,
                                            onFocused = { focusedModeId = mode.id },
                                        )
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            focusedModeId = mode.id
                                            mode.onLaunch()
                                        }
                                        .testTag("tv_mode_${mode.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(mode.accent.copy(alpha = 0.2f)),
                                            ) {
                                                Icon(mode.icon, contentDescription = mode.title, tint = mode.accent)
                                            }
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = mode.accent.copy(alpha = 0.8f))
                                        }
                                        Column {
                                            Text(mode.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                                            Spacer(Modifier.height(4.dp))
                                            Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Horizontal Shelf: 8 Living Ecosystems
                item {
                    Column(modifier = Modifier.fillMaxWidth().widthIn(max = 1200.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("8 LIVING ECOSYSTEMS", style = MaterialTheme.typography.titleMedium, color = OasisTeal)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("tv_ecosystems_row"),
                        ) {
                            items(GameCatalog.ecosystems, key = { it.id }) { eco ->
                                val selected = eco.id == profile.activeEcosystemId
                                Surface(
                                    color = DeepCanopy,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) SavannaGold else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .width(230.dp)
                                        .height(126.dp)
                                        .tvFocusHighlight(RoundedCornerShape(18.dp))
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onSelectEcosystem(eco.id) }
                                        .testTag("tv_eco_${eco.id}"),
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        Image(
                                            painter = painterResource(id = eco.bannerRes),
                                            contentDescription = eco.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            Modifier.fillMaxSize().background(
                                                Brush.verticalGradient(listOf(Color.Transparent, ObsidianForest.copy(alpha = 0.92f)))
                                            )
                                        )
                                        if (selected) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = "Active Ecosystem",
                                                tint = SavannaGold,
                                                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(20.dp),
                                            )
                                        }
                                        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                                            Text(eco.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text("${eco.climateTag} • ${eco.defaultWeather.label}", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Remote Navigation Legend
                item {
                    TvControllerHintBar(
                        hints = listOf(
                            "D-Pad" to "Navigate Shelves",
                            "OK / Enter" to "Launch Game",
                            "Back" to "Return",
                        ),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}
