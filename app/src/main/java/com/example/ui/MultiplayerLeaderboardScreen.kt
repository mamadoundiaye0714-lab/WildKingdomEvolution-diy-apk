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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GameCatalog
import com.example.model.LeaderboardEntry
import com.example.model.MultiplayerRoom
import com.example.model.RoomMode
import com.example.model.UserProfile
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.DeepCanopy
import com.example.ui.theme.MossSurface
import com.example.ui.theme.OasisTeal
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.SavannaGold

@Composable
fun MultiplayerLeaderboardScreen(
    currentUserId: String,
    profile: UserProfile,
    publicRoomsState: UiState<List<MultiplayerRoom>>,
    myRoomsState: UiState<List<MultiplayerRoom>>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    isTvView: Boolean = false,
    onCreateRoom: (roomName: String, mode: RoomMode, ecosystemId: String, publicRoom: Boolean, inviteCode: String) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onLeaveRoom: (MultiplayerRoom) -> Unit,
    onUpdateClan: (String) -> Unit,
    onBack: () -> Unit,
    innerPadding: PaddingValues,
) {
    val maxW = if (isTvView) 1100.dp else 720.dp
    var activeTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding(),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().widthIn(max = maxW).padding(horizontal = 12.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)).testTag("mp_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("MULTIPLAYER & RANKS", style = MaterialTheme.typography.headlineMedium, color = AmberGlow)
                Text("Live Servers, Private Lobbies, Clans & Global Leaderboard", style = MaterialTheme.typography.labelSmall, color = OasisTeal)
            }
        }

        TabRow(
            selectedTabIndex = activeTab,
            containerColor = DeepCanopy,
            contentColor = SavannaGold,
            modifier = Modifier.fillMaxWidth().widthIn(max = maxW),
        ) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Servers") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Clans") })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Leaderboards") })
        }

        when (activeTab) {
            0 -> ServersTab(
                currentUserId = currentUserId,
                profile = profile,
                publicRoomsState = publicRoomsState,
                myRoomsState = myRoomsState,
                onCreateRoom = onCreateRoom,
                onJoinRoom = onJoinRoom,
                onLeaveRoom = onLeaveRoom,
            )
            1 -> ClansTab(
                profile = profile,
                onUpdateClan = onUpdateClan,
            )
            2 -> LeaderboardTab(
                currentUserId = currentUserId,
                leaderboardState = leaderboardState,
            )
        }
    }
}

@Composable
private fun ServersTab(
    currentUserId: String,
    profile: UserProfile,
    publicRoomsState: UiState<List<MultiplayerRoom>>,
    myRoomsState: UiState<List<MultiplayerRoom>>,
    onCreateRoom: (String, RoomMode, String, Boolean, String) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onLeaveRoom: (MultiplayerRoom) -> Unit,
) {
    var roomName by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(RoomMode.OPEN_WORLD) }
    var publicRoom by remember { mutableStateOf(true) }
    var inviteCode by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                color = DeepCanopy,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SavannaGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Host Server / Matchmaking Lobby", style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { if (it.length <= 36) roomName = it },
                        label = { Text("Server or Lobby Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("room_name_input"),
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoomMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (publicRoom) "Public Matchmaking" else "Private Friends Server", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = publicRoom, onCheckedChange = { publicRoom = it })
                    }
                    if (!publicRoom) {
                        OutlinedTextField(
                            value = inviteCode,
                            onValueChange = { if (it.length <= 10) inviteCode = it.uppercase() },
                            label = { Text("Private Invite Code (e.g. WILD88)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Button(
                        onClick = {
                            onCreateRoom(roomName, selectedMode, profile.activeEcosystemId, publicRoom, inviteCode)
                            roomName = ""
                            inviteCode = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_room_btn"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create ${selectedMode.label} Room")
                    }
                }
            }
        }

        if (myRoomsState is UiState.Success && myRoomsState.data.isNotEmpty()) {
            item {
                Text("YOUR ACTIVE ROOMS", style = MaterialTheme.typography.labelMedium, color = OasisTeal, modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp))
            }
            items(myRoomsState.data, key = { "my_${it.id}" }) { room ->
                RoomRowCard(room = room, currentUserId = currentUserId, onJoin = onJoinRoom, onLeave = onLeaveRoom)
            }
        }

        item {
            Text("LIVE PUBLIC SERVERS", style = MaterialTheme.typography.labelMedium, color = AmberGlow, modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp))
        }

        when (publicRoomsState) {
            UiState.Loading -> item { CircularProgressIndicator(color = SavannaGold) }
            is UiState.Error -> item { Text(publicRoomsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                if (publicRoomsState.data.isEmpty()) {
                    item {
                        Text("No public servers active yet — host one above to start matchmaking!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(publicRoomsState.data, key = { "pub_${it.id}" }) { room ->
                        RoomRowCard(room = room, currentUserId = currentUserId, onJoin = onJoinRoom, onLeave = onLeaveRoom)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomRowCard(
    room: MultiplayerRoom,
    currentUserId: String,
    onJoin: (MultiplayerRoom) -> Unit,
    onLeave: (MultiplayerRoom) -> Unit,
) {
    val isMember = currentUserId in room.memberUids
    val eco = GameCatalog.findEcosystem(room.ecosystemId)
    val mode = RoomMode.fromRaw(room.mode)
    Surface(
        color = MossSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (room.publicRoom) Icons.Default.Public else Icons.Default.Lock, contentDescription = null, tint = OasisTeal, modifier = Modifier.size(16.dp))
                    Text(room.roomName, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "${mode.label} • ${eco.name} • Host: ${room.hostName} • ${room.playerCount}/${room.maxPlayers}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!room.publicRoom && room.inviteCode.isNotBlank()) {
                    Text("Code: ${room.inviteCode}", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                }
            }
            if (isMember) {
                OutlinedButton(onClick = { onLeave(room) }, modifier = Modifier.height(48.dp)) {
                    Text(if (room.hostId == currentUserId) "Close" else "Leave")
                }
            } else {
                Button(
                    onClick = { onJoin(room) },
                    colors = ButtonDefaults.buttonColors(containerColor = OasisTeal, contentColor = ObsidianForest),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Join")
                }
            }
        }
    }
}

@Composable
private fun ClansTab(
    profile: UserProfile,
    onUpdateClan: (String) -> Unit,
) {
    var clanInput by remember(profile.clanName) { mutableStateOf(profile.clanName) }
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).widthIn(max = 720.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = DeepCanopy,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, OasisTeal.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = OasisTeal)
                    Text("Animal Clan & Friends Group", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "Unite with friends in a shared clan tag for territorial Clan Wars and leaderboard glory.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = clanInput,
                    onValueChange = { if (it.length <= 28) clanInput = it },
                    label = { Text("Clan Name (e.g. SunPride, FrostPack)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("clan_name_input"),
                )
                Button(
                    onClick = { onUpdateClan(clanInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = SavannaGold, contentColor = ObsidianForest),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_clan_btn"),
                ) {
                    Text("Save Clan Tag")
                }
            }
        }
    }
}

@Composable
private fun LeaderboardTab(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize(),
    ) {
        when (leaderboardState) {
            UiState.Loading -> item { CircularProgressIndicator(color = SavannaGold) }
            is UiState.Error -> item { Text(leaderboardState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                itemsIndexed(leaderboardState.data, key = { _, e -> e.id }) { index, entry ->
                    val sp = GameCatalog.findSpecies(entry.speciesId)
                    val isMe = entry.userId == currentUserId
                    Surface(
                        color = if (isMe) DeepCanopy else MossSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(if (isMe) 2.dp else 1.dp, if (isMe) SavannaGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "#${index + 1}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (index < 3) SavannaGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                SpeciesAvatarBadge(sp, size = 40.dp)
                                Column {
                                    Text(
                                        entry.displayName + if (entry.clanName.isNotBlank()) " [${entry.clanName}]" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        "${sp.name} • Gen ${entry.generation} • 1v1: ${entry.arenaWins} • BR: ${entry.battleRoyaleWins}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                                Text("${entry.dominanceRating}", style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                            }
                        }
                    }
                }
            }
        }
    }
}
