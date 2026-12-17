package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AnimalCategory
import com.example.model.GameCatalog
import com.example.model.RarityTier
import com.example.model.UserProfile
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.DeepCanopy
import com.example.ui.theme.MossSurface
import com.example.ui.theme.OasisTeal
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.SavannaGold

@Composable
fun SpeciesSelectionScreen(
    profile: UserProfile,
    isTvView: Boolean = false,
    onSelectSpecies: (speciesId: String, ecosystemId: String) -> Unit,
    onEvolveStat: (EvolutionStat) -> Unit,
    onBack: () -> Unit,
    innerPadding: PaddingValues,
) {
    val maxW = if (isTvView) 1100.dp else 720.dp
    var selectedCategory by remember { mutableStateOf<AnimalCategory?>(null) }
    var selectedRarity by remember { mutableStateOf<RarityTier?>(null) }

    val filtered = remember(selectedCategory, selectedRarity) {
        GameCatalog.speciesList.filter { sp ->
            (selectedCategory == null || sp.category == selectedCategory) &&
                (selectedRarity == null || sp.rarity == selectedRarity)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = innerPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().widthIn(max = maxW),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)).testTag("species_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("SPECIES & EVOLUTION", style = MaterialTheme.typography.headlineMedium, color = AmberGlow)
                    Text("30 Earth Species • XP: ${profile.xp}", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                }
            }
        }

        item {
            // Evolution Upgrade Card
            Surface(
                color = DeepCanopy,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SavannaGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().widthIn(max = maxW),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Genetic Evolution (60 XP / rank)", style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                        Text("Available: ${profile.xp} XP", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        EvolveStatButton("STR +${profile.strengthBonus}", Icons.Default.FitnessCenter, Modifier.weight(1f)) {
                            onEvolveStat(EvolutionStat.STRENGTH)
                        }
                        EvolveStatButton("SPD +${profile.speedBonus}", Icons.Default.Bolt, Modifier.weight(1f)) {
                            onEvolveStat(EvolutionStat.SPEED)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        EvolveStatButton("END +${profile.enduranceBonus}", Icons.Default.Shield, Modifier.weight(1f)) {
                            onEvolveStat(EvolutionStat.ENDURANCE)
                        }
                        EvolveStatButton("HUNT +${profile.huntingBonus}", Icons.Default.GpsFixed, Modifier.weight(1f)) {
                            onEvolveStat(EvolutionStat.HUNTING)
                        }
                    }
                }
            }
        }

        item {
            // Category & Rarity Filters
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = maxW),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${GameCatalog.speciesList.size})") },
                    )
                    AnimalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RarityTier.entries.forEach { tier ->
                        FilterChip(
                            selected = selectedRarity == tier,
                            onClick = { selectedRarity = if (selectedRarity == tier) null else tier },
                            label = { Text(tier.label) },
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { species ->
            val isActive = species.id == profile.activeSpeciesId
            val homeEco = GameCatalog.findEcosystem(species.homeEcosystemId)
            Surface(
                color = if (isActive) DeepCanopy else MossSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) SavannaGold else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().widthIn(max = maxW).testTag("species_card_${species.id}"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SpeciesAvatarBadge(species, size = 50.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(species.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                RarityBadge(species.rarity)
                            }
                            Text(
                                "${species.category.label} • ${species.diet.label} • ${species.socialGroupName} • ${homeEco.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        "${species.specialAbilityName}: ${species.specialAbilityDesc}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberGlow,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "HP ${species.baseHealth} | STR ${species.baseStrength} | SPD ${species.baseSpeed} | INT ${species.baseIntelligence}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { onSelectSpecies(species.id, species.homeEcosystemId) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isActive) OasisTeal else SavannaGold,
                                contentColor = ObsidianForest,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)).testTag("select_species_${species.id}"),
                        ) {
                            if (isActive) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Active")
                            } else {
                                Text("Play")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvolveStatButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, SavannaGold.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(48.dp).tvFocusHighlight(RoundedCornerShape(12.dp)),
    ) {
        Icon(icon, contentDescription = label, tint = SavannaGold, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
