package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.FamilyMember
import com.example.model.GameCatalog
import com.example.model.LifeStage
import com.example.model.UserProfile
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.DeepCanopy
import com.example.ui.theme.EmeraldVital
import com.example.ui.theme.MossSurface
import com.example.ui.theme.OasisTeal
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.SavannaGold

@Composable
fun FamilyScreen(
    profile: UserProfile,
    familyState: UiState<List<FamilyMember>>,
    isTvView: Boolean = false,
    onCourtPartner: (String) -> Unit,
    onCreateOffspring: (String) -> Unit,
    onTrainMember: (FamilyMember) -> Unit,
    onReleaseMember: (String) -> Unit,
    onAdvanceGeneration: () -> Unit,
    onBack: () -> Unit,
    innerPadding: PaddingValues,
) {
    val maxW = if (isTvView) 1100.dp else 720.dp
    val activeSpecies = GameCatalog.findSpecies(profile.activeSpeciesId)
    var nameInput by remember { mutableStateOf("") }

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
                IconButton(onClick = onBack, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)).testTag("family_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("${activeSpecies.socialGroupName.uppercase()} & DYNASTY", style = MaterialTheme.typography.headlineMedium, color = AmberGlow)
                    Text("Generation ${profile.generation} • ${activeSpecies.name}", style = MaterialTheme.typography.labelMedium, color = OasisTeal)
                }
            }
        }

        item {
            Surface(
                color = DeepCanopy,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SavannaGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().widthIn(max = maxW),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Grow Your ${activeSpecies.socialGroupName}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Find a compatible ${activeSpecies.name} partner, raise babies through life stages, pass genetic traits, and advance generations.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 32) nameInput = it },
                        label = { Text("Partner or Offspring Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("family_name_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onCourtPartner(nameInput)
                                nameInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF758F), contentColor = ObsidianForest),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("court_partner_btn"),
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Court Mate")
                        }
                        Button(
                            onClick = {
                                onCreateOffspring(nameInput)
                                nameInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("create_offspring_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Raise Baby")
                        }
                    }
                    OutlinedButton(
                        onClick = onAdvanceGeneration,
                        border = BorderStroke(1.dp, OasisTeal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("advance_generation_btn"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = OasisTeal, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Advance to Generation ${profile.generation + 1} (+2 All Stats)", color = OasisTeal)
                    }
                }
            }
        }

        when (familyState) {
            UiState.Loading -> item { CircularProgressIndicator(color = SavannaGold) }
            is UiState.Error -> item { Text(familyState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                val members = familyState.data
                if (members.isEmpty()) {
                    item {
                        Surface(
                            color = MossSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().widthIn(max = maxW),
                        ) {
                            Text(
                                "Your ${activeSpecies.socialGroupName.lowercase()} has no kin yet. Court a mate or raise offspring above to begin your dynasty!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                    }
                } else {
                    items(members, key = { it.id }) { member ->
                        val sp = GameCatalog.findSpecies(member.speciesId)
                        val stage = LifeStage.fromRaw(member.lifeStage)
                        Surface(
                            color = MossSurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().widthIn(max = maxW).testTag("family_member_${member.id}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SpeciesAvatarBadge(sp, size = 44.dp)
                                        Column {
                                            Text("${member.name} (${member.role.lowercase().replaceFirstChar { it.uppercase() }})", style = MaterialTheme.typography.titleMedium)
                                            Text("${stage.label} • Trait: ${member.geneticTrait} • Gen ${member.generation}", style = MaterialTheme.typography.bodyMedium, color = AmberGlow)
                                        }
                                    }
                                    IconButton(onClick = { onReleaseMember(member.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Release", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Survival Skill Lv.${member.skillLevel}/100", style = MaterialTheme.typography.labelSmall, color = OasisTeal)
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { (member.skillLevel / 100f).coerceIn(0f, 1f) },
                                            color = EmeraldVital,
                                            trackColor = ObsidianForest,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Button(
                                        onClick = { onTrainMember(member) },
                                        colors = ButtonDefaults.buttonColors(containerColor = OasisTeal, contentColor = ObsidianForest),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp).tvFocusHighlight(RoundedCornerShape(10.dp), OasisTeal).testTag("train_member_${member.id}"),
                                    ) {
                                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Train")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
