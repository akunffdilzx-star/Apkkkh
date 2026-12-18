package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import com.example.data.GameCatalog
import com.example.data.GameId
import com.example.data.PlayerProfile
import com.example.data.WordDifficulty
import com.example.games.drawguess.DrawGuessMode
import com.example.games.wordguess.WordChainCategory
import com.example.ui.theme.FluxAmber
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassChip
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
    config: ActiveLobbyConfig,
    savedProfiles: List<PlayerProfile>,
    isMuted: Boolean,
    onUpdateConfig: ((ActiveLobbyConfig) -> ActiveLobbyConfig) -> Unit,
    onOpenOnlineMabar: () -> Unit,
    onBack: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartGame: () -> Unit
) {
    val game = remember(config.gameId) { GameCatalog.getById(config.gameId) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun validateAndStart() {
        val namesToCheck = if (config.vsBot) {
            listOf(config.playerNames.firstOrNull().orEmpty())
        } else {
            config.playerNames
        }

        if (namesToCheck.any { it.isBlank() }) {
            validationError = "Semua nama pemain harus diisi dan tidak boleh kosong."
            return
        }
        val normalized = namesToCheck.map { it.trim().lowercase() }
        if (normalized.distinct().size != normalized.size) {
            validationError = "Nama pemain tidak boleh sama persis."
            return
        }
        if (!config.vsBot && config.playerNames.size < game.minPlayers) {
            validationError = "Minimal ${game.minPlayers} pemain untuk game ini."
            return
        }
        validationError = null
        onStartGame()
    }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "Lobby • ${game.title}",
                subtitle = game.playersLabel,
                onBack = onBack,
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onHelp = onOpenRules
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mode Selection Card (Local, Bot, Online Mabar)
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentColor = game.accentStart
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Pilih Mode Bermain", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassChip(
                                label = "Lokal (Pass & Play)",
                                selected = !config.vsBot,
                                onClick = { onUpdateConfig { it.copy(vsBot = false) } },
                                accentColor = FluxCyan,
                                modifier = Modifier.weight(1f)
                            )
                            if (game.supportsBot) {
                                LiquidGlassChip(
                                    label = "Lawan Bot",
                                    selected = config.vsBot,
                                    onClick = { onUpdateConfig { it.copy(vsBot = true) } },
                                    accentColor = FluxPurple,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Real Cross-Network Online Multiplayer Entry
                        LiquidGlassSecondaryButton(
                            text = "Mabar Online (Beda Jaringan)",
                            onClick = onOpenOnlineMabar,
                            accentColor = FluxMint,
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = FluxMint) },
                            testTag = "lobby_online_mabar_button"
                        )

                        if (config.vsBot && game.supportsBot) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = FluxCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(game.botHonestyNote, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }

                // Players Setup Card
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentColor = FluxCyan
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = FluxCyan, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (config.vsBot) "Pengaturan Pemain & Bot" else "Daftar Pemain (${config.playerNames.size}/${game.maxPlayers})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                        }

                        if (!config.vsBot && savedProfiles.size > 1) {
                            Text("Isi cepat dari Profil Tersimpan:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                savedProfiles.forEach { prof ->
                                    LiquidGlassChip(
                                        label = "+ ${prof.name}",
                                        selected = config.playerNames.any { it.equals(prof.name, ignoreCase = true) },
                                        onClick = {
                                            onUpdateConfig { c ->
                                                if (c.playerNames.any { it.equals(prof.name, ignoreCase = true) }) {
                                                    c
                                                } else if (c.playerNames.size < game.maxPlayers) {
                                                    c.copy(playerNames = c.playerNames + prof.name)
                                                } else c
                                            }
                                        },
                                        accentColor = FluxMint
                                    )
                                }
                            }
                        }

                        if (config.vsBot) {
                            OutlinedTextField(
                                value = config.playerNames.firstOrNull().orEmpty(),
                                onValueChange = { newVal ->
                                    onUpdateConfig { c ->
                                        val list = c.playerNames.toMutableList()
                                        if (list.isEmpty()) list.add(newVal) else list[0] = newVal
                                        c.copy(playerNames = list)
                                    }
                                    validationError = null
                                },
                                label = { Text("Nama Anda") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = lobbyTextFieldColors()
                            )

                            if (game.id != GameId.CHESS) {
                                Text(
                                    text = if (game.id == GameId.POKER) {
                                        "Jumlah Lawan Bot: ${config.botCount} (Total ${config.botCount + 1} Pemain)"
                                    } else {
                                        "Jumlah Lawan Bot: ${config.botCount}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                                val botOptions = if (game.id == GameId.POKER) listOf(2, 3) else listOf(1, 2, 3, 5, 7)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    botOptions.forEach { count ->
                                        LiquidGlassChip(
                                            label = if (game.id == GameId.POKER) "$count Bot (${count + 1}P)" else "$count Bot",
                                            selected = config.botCount == count,
                                            onClick = { onUpdateConfig { it.copy(botCount = count) } },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        } else {
                            config.playerNames.forEachIndexed { idx, name ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { newVal ->
                                            onUpdateConfig { c ->
                                                val updated = c.playerNames.toMutableList()
                                                updated[idx] = newVal.take(20)
                                                c.copy(playerNames = updated)
                                            }
                                            validationError = null
                                        },
                                        label = { Text("Pemain ${idx + 1}") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        colors = lobbyTextFieldColors()
                                    )
                                    if (config.playerNames.size > game.minPlayers) {
                                        IconButton(onClick = {
                                            onUpdateConfig { c ->
                                                c.copy(playerNames = c.playerNames.filterIndexed { i, _ -> i != idx })
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus pemain", tint = FluxCoral)
                                        }
                                    }
                                }
                            }

                            if (config.playerNames.size < game.maxPlayers) {
                                LiquidGlassSecondaryButton(
                                    text = "Tambah Pemain (Maks ${game.maxPlayers})",
                                    onClick = {
                                        onUpdateConfig { c ->
                                            c.copy(playerNames = c.playerNames + "Pemain ${c.playerNames.size + 1}")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    testTag = "lobby_add_player"
                                )
                            }
                        }
                    }
                }

                // Game-specific Rules & Options
                when (game.id) {
                    GameId.WORD_GUESS -> {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp), accentColor = FluxMint) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Pengaturan Sambung Huruf (Tebak Kata)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "Wajib sesuai kategori (Hewan, Benda, Negara, Buah, dll.)! Contoh: Hewan D → DOMBA, pemain berikutnya huruf A.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Text("Kategori Wajib", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WordChainCategory.entries.forEach { cat ->
                                        LiquidGlassChip(
                                            label = cat.label,
                                            selected = config.wordCategory == cat,
                                            onClick = { onUpdateConfig { it.copy(wordCategory = cat) } },
                                            accentColor = FluxMint
                                        )
                                    }
                                }
                                Text("Batas Waktu per Giliran", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WordDifficulty.entries.forEach { diff ->
                                        LiquidGlassChip(
                                            label = "${diff.label} (${diff.seconds}s)",
                                            selected = config.wordDifficulty == diff,
                                            onClick = { onUpdateConfig { it.copy(wordDifficulty = diff) } },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    GameId.UNO -> {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp), accentColor = FluxAmber) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Opsi Aturan UNO", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                SwitchRow(
                                    title = "Penalti Lupa UNO (+2 Kartu)",
                                    subtitle = "Aturan resmi: wajib tekan tombol UNO saat sisa 1 kartu.",
                                    checked = config.unoRules.enforceUnoPenalty,
                                    onCheckedChange = { checked ->
                                        onUpdateConfig { it.copy(unoRules = it.unoRules.copy(enforceUnoPenalty = checked)) }
                                    }
                                )
                                SwitchRow(
                                    title = "Tumpuk +2 / +4 (House Rule)",
                                    subtitle = "Aturan opsional non-resmi: kartu +2/+4 dapat ditumpuk.",
                                    checked = config.unoRules.allowDrawStacking,
                                    onCheckedChange = { checked ->
                                        onUpdateConfig { it.copy(unoRules = it.unoRules.copy(allowDrawStacking = checked)) }
                                    }
                                )
                            }
                        }
                    }

                    GameId.UNO_NO_MERCY -> {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp), accentColor = FluxPurple) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Ruleset UNO No Mercy", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                SwitchRow(
                                    title = "Tumpuk Penalti (+2/+4/+6/+10)",
                                    subtitle = "Pemain dapat menumpuk kartu penalti dengan nilai ≥ kartu sebelumnya.",
                                    checked = config.noMercyConfig.allowStacking,
                                    onCheckedChange = { checked ->
                                        onUpdateConfig { it.copy(noMercyConfig = it.noMercyConfig.copy(allowStacking = checked)) }
                                    }
                                )
                                Text(
                                    text = "Mercy Rule aktif: pemain dengan ≥25 kartu otomatis tereliminasi.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FluxCyan
                                )
                            }
                        }
                    }

                    GameId.DRAW_GUESS -> {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp), accentColor = FluxCyan) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Mode Tebak Gambar (15 Ronde)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DrawGuessMode.entries.forEach { m ->
                                        LiquidGlassChip(
                                            label = m.label,
                                            selected = config.drawMode == m,
                                            onClick = { onUpdateConfig { it.copy(drawMode = m) } },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Text(
                                    text = "Semua pemain memilih kata, gambar 50 detik (tunggu semua selesai), lalu fase jawab 40 detik menampilkan gambar + pembuat gambar.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    else -> Unit
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FluxCoral
                    )
                }

                LiquidGlassButton(
                    text = "Mulai Permainan Lokal",
                    onClick = { validateAndStart() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentStart = game.accentStart,
                    accentEnd = game.accentEnd,
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                    testTag = "lobby_start_game"
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun lobbyTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FluxCyan,
    unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = FluxCyan,
    unfocusedLabelColor = TextSecondary
)
