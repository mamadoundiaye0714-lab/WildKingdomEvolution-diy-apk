package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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

@Composable
fun MainMenuScreen(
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
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(profileState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val profile = profileState.data
            val activeSpecies = GameCatalog.findSpecies(profile.activeSpeciesId)
            val activeEco = GameCatalog.findEcosystem(profile.activeEcosystemId)
            val stage = LifeStage.fromRaw(profile.lifeStage)

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 12.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    // Header Bar
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("WILD KINGDOM", style = MaterialTheme.typography.headlineLarge, color = AmberGlow)
                            Text("RISE OF SPECIES • GEN ${profile.generation}", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TvModeTogglePill(
                                isTvView = false,
                                onToggle = onToggleTvView,
                                modifier = Modifier.testTag("toggle_tv_view_btn"),
                            )
                            IconButton(
                                onClick = { signOutUser(credentialManager, scope) },
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)).testTag("sign_out_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sign Out",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                item {
                    // Hero Wildlife Banner Card
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, SavannaGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                            Image(
                                painter = painterResource(id = activeEco.bannerRes),
                                contentDescription = activeEco.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, ObsidianForest.copy(alpha = 0.92f))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SpeciesAvatarBadge(activeSpecies, size = 44.dp)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(activeSpecies.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                            RarityBadge(activeSpecies.rarity)
                                        }
                                        Text(
                                            "${stage.label} • ${activeEco.name} • ${profile.xp} XP",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AmberGlow,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Dominance ${profile.dominanceRating} • ${activeSpecies.socialGroupName}: $familyCount kin",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = { onNavigateOpenWorld(false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("launch_open_world_btn"),
                                    ) {
                                        Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Explore")
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    // 8 Ecosystems Horizontal Selector
                    Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                        Text("8 LIVING ECOSYSTEMS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GameCatalog.ecosystems.forEach { eco ->
                                val selected = eco.id == profile.activeEcosystemId
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectEcosystem(eco.id) },
                                    label = { Text(eco.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SavannaGold,
                                        selectedLabelColor = ObsidianForest,
                                    ),
                                    modifier = Modifier.testTag("eco_chip_${eco.id}"),
                                )
                            }
                        }
                    }
                }

                item {
                    // Core Mode Grid
                    Column(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ModeActionCard(
                            title = "Open World Survival",
                            subtitle = "Hunt prey, drink water, sleep in shelters, survive weather & seasons in 3rd/1st person.",
                            icon = Icons.Default.Explore,
                            accent = OasisTeal,
                            tag = "mode_open_world",
                            onClick = { onNavigateOpenWorld(false) },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeMiniCard(
                                title = "30 Species & Evolution",
                                subtitle = "Mammals, Birds, Reptiles, Marine, Insects",
                                icon = Icons.Default.Pets,
                                accent = SavannaGold,
                                tag = "mode_species",
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateSpecies,
                            )
                            ModeMiniCard(
                                title = "Family & Dynasty",
                                subtitle = "Mate, offspring, genetics ($familyCount)",
                                icon = Icons.Default.Groups,
                                accent = Color(0xFFFF758F),
                                tag = "mode_family",
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateFamily,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeMiniCard(
                                title = "1v1 Animal Fight",
                                subtitle = "Ranked duels & tournaments",
                                icon = Icons.Default.SportsMma,
                                accent = TerracottaFang,
                                tag = "mode_arena",
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateArena,
                            )
                            ModeMiniCard(
                                title = "Animal Battle Royale",
                                subtitle = "60-100 animals, shrinking zone",
                                icon = Icons.Default.Whatshot,
                                accent = Color(0xFFEF5350),
                                tag = "mode_battle_royale",
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateBattleRoyale,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeMiniCard(
                                title = "Multiplayer & Ranks",
                                subtitle = "Servers, Clans & Leaderboard",
                                icon = Icons.Default.Public,
                                accent = OasisTeal,
                                tag = "mode_multiplayer",
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateMultiplayer,
                            )
                            ModeMiniCard(
                                title = "God Mode Sandbox",
                                subtitle = "Shape weather, time & spawn life",
                                icon = Icons.Default.AutoAwesome,
                                accent = AmberGlow,
                                tag = "mode_god_mode",
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateOpenWorld(true) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = DeepCanopy,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(RoundedCornerShape(20.dp), glowColor = accent)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.18f)),
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ModeMiniCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = MossSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .tvFocusHighlight(RoundedCornerShape(18.dp), glowColor = accent)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
