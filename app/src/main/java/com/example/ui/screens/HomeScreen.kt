package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.LocalMicState
import com.example.audio.LocalOnRequestMicToggle
import com.example.data.GameCatalog
import com.example.data.GameCatalogItem
import com.example.data.GameId
import com.example.data.UserSettings
import com.example.ui.theme.FluxAmber
import com.example.ui.theme.FluxBlue
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPink
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.GameCustomIcon
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    settings: UserSettings,
    onSelectGame: (GameId) -> Unit,
    onOpenRules: (GameId) -> Unit,
    onOpenOnlineMabar: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onAddProfile: (String, Int, Uri?) -> Unit,
    onPickActivePhoto: (Uri) -> Unit,
    onClearActivePhoto: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleMute: () -> Unit
) {
    var showProfileModal by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }
    var newProfileAvatar by remember { mutableIntStateOf(0) }
    var pendingNewPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var profileError by remember { mutableStateOf<String?>(null) }

    val activePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickActivePhoto(uri)
    }

    val newProfilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingNewPhotoUri = uri
    }

    val micState = LocalMicState.current
    val onToggleMic = LocalOnRequestMicToggle.current

    LiquidGlassBackdrop {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val columns = 2
            val rows = GameCatalog.items.chunked(columns)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Bar: Flux Party Title + Switch/Add Profile + Mic + Audio + Settings
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        fillColor = GlassFillElevated,
                        accentColor = FluxCyan
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showProfileModal = true }
                                    .padding(4.dp)
                                    .testTag("home_profile_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarBadge(index = settings.avatarIndex, photoPath = settings.photoPath)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Flux Party",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${settings.playerName} (${settings.profiles.size} profil)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FluxCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = "Ganti atau tambah profil",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            if (onToggleMic != null) {
                                IconButton(
                                    onClick = onToggleMic,
                                    modifier = Modifier.testTag("home_mic_button")
                                ) {
                                    Icon(
                                        imageVector = if (micState.isMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                        contentDescription = if (micState.isMicOn) "Matikan mikrofon" else "Nyalakan mikrofon",
                                        tint = if (micState.isMicOn) FluxMint else TextMuted
                                    )
                                }
                            }

                            IconButton(
                                onClick = onToggleMute,
                                modifier = Modifier.testTag("home_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (settings.isMuted) {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = if (settings.isMuted) "Nyalakan audio" else "Bisukan audio",
                                    tint = if (settings.isMuted) TextSecondary else FluxCyan
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Pengaturan",
                                    tint = TextPrimary
                                )
                            }
                        }
                    }
                }

                // Hero Liquid Glass Banner + Quick Online Mabar CTA
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = FluxPink
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_aurora_1797613278807),
                                contentDescription = "Ilustrasi Flux Party Liquid Glass",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                                alpha = 0.75f
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xDD090F24),
                                                Color(0x99101633),
                                                Color(0x55101633)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(FluxCyan.copy(alpha = 0.24f))
                                        .border(1.dp, FluxCyan.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "7 GAME • MABAR ONLINE • LOKAL • BOT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Main Bareng Beda Jaringan!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "Buat ruang kode 6 huruf untuk mabar online lintas jaringan, atau main lokal & vs Bot.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE2E8F0)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LiquidGlassButton(
                                    text = "Buka Ruang Mabar Online",
                                    onClick = onOpenOnlineMabar,
                                    modifier = Modifier.fillMaxWidth(),
                                    accentStart = FluxCyan,
                                    accentEnd = FluxPurple,
                                    leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null) },
                                    testTag = "home_online_mabar_button"
                                )
                            }
                        }
                    }
                }

                // Game Cards Grid (2 Columns)
                items(rows.size) { rowIdx ->
                    val rowItems = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            GameHubCard(
                                item = item,
                                modifier = Modifier.weight(1f),
                                onPlay = { onSelectGame(item.id) },
                                onRules = { onOpenRules(item.id) }
                            )
                        }
                        if (rowItems.size < columns) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showProfileModal) {
        AlertDialog(
            onDismissRequest = { showProfileModal = false },
            containerColor = Color(0xEE111B3B),
            title = {
                Text("Foto & Profil Pemain", color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Active Photo Picker Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, FluxCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AvatarBadge(
                            index = settings.avatarIndex,
                            photoPath = settings.photoPath,
                            modifier = Modifier.size(54.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = settings.playerName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiquidGlassSecondaryButton(
                                    text = "Pilih Foto",
                                    onClick = {
                                        activePhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    accentColor = FluxCyan,
                                    leadingIcon = { Icon(Icons.Rounded.AddAPhoto, null, tint = FluxCyan, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "home_pick_photo_button"
                                )
                                if (settings.photoPath != null) {
                                    IconButton(onClick = onClearActivePhoto) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus foto", tint = FluxCoral)
                                    }
                                }
                            }
                        }
                    }

                    settings.profiles.forEach { profile ->
                        val isActive = profile.id == settings.activeProfileId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isActive) FluxCyan.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
                                .border(
                                    width = 1.dp,
                                    color = if (isActive) FluxCyan else Color.White.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSelectProfile(profile.id)
                                    showProfileModal = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarBadge(index = profile.avatarIndex, photoPath = profile.photoPath, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isActive) {
                                Icon(Icons.Rounded.Check, contentDescription = "Aktif", tint = FluxCyan)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Tambah Profil Baru", style = MaterialTheme.typography.labelLarge, color = FluxCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        (0..5).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .alpha(if (newProfileAvatar == idx) 1f else 0.4f)
                                    .clickable { newProfileAvatar = idx }
                                    .padding(2.dp)
                            ) {
                                AvatarBadge(index = idx, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newProfileName,
                            onValueChange = {
                                newProfileName = it.take(20)
                                profileError = null
                            },
                            label = { Text("Nama Profil") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FluxCyan,
                                unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = FluxCyan,
                                unfocusedLabelColor = TextSecondary
                            )
                        )
                        IconButton(
                            onClick = {
                                newProfilePhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(
                                Icons.Rounded.AddAPhoto,
                                contentDescription = "Pilih foto profil baru",
                                tint = if (pendingNewPhotoUri != null) FluxMint else FluxCyan
                            )
                        }
                    }
                    if (pendingNewPhotoUri != null) {
                        Text("Foto dipilih untuk profil baru ✓", color = FluxMint, style = MaterialTheme.typography.labelSmall)
                    }
                    if (profileError != null) {
                        Text(profileError!!, color = FluxCoral, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newProfileName.isBlank()) {
                            profileError = "Masukkan nama profil terlebih dahulu."
                        } else {
                            onAddProfile(newProfileName, newProfileAvatar, pendingNewPhotoUri)
                            newProfileName = ""
                            pendingNewPhotoUri = null
                            profileError = null
                            showProfileModal = false
                        }
                    }
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = FluxCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah", color = FluxCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingNewPhotoUri = null
                    showProfileModal = false
                }) {
                    Text("Tutup", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun GameHubCard(
    item: GameCatalogItem,
    modifier: Modifier = Modifier,
    onPlay: () -> Unit,
    onRules: () -> Unit
) {
    LiquidGlassCard(
        modifier = modifier.testTag("game_card_${item.id.routeKey}"),
        shape = RoundedCornerShape(22.dp),
        accentColor = item.accentStart,
        onClick = onPlay
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(item.accentStart, item.accentEnd))
                        )
                        .border(1.2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    GameCustomIcon(
                        gameId = item.id,
                        modifier = Modifier.size(30.dp)
                    )
                }
                IconButton(
                    onClick = onRules,
                    modifier = Modifier.testTag("game_rules_${item.id.routeKey}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Petunjuk ${item.title}",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.playersLabel,
                style = MaterialTheme.typography.labelSmall,
                color = item.accentStart,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.tagline,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = TextSecondary,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))

            LiquidGlassButton(
                text = "Main",
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth(),
                accentStart = item.accentStart,
                accentEnd = item.accentEnd,
                leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp)) },
                testTag = "play_button_${item.id.routeKey}"
            )
        }
    }
}

@Composable
fun AvatarBadge(
    index: Int,
    modifier: Modifier = Modifier,
    photoPath: String? = null
) {
    val decodedPhoto = remember(photoPath) {
        if (!photoPath.isNullOrBlank()) {
            runCatching { BitmapFactory.decodeFile(photoPath)?.asImageBitmap() }.getOrNull()
        } else null
    }

    val colors = listOf(
        FluxBlue to FluxCyan,
        FluxPurple to FluxPink,
        FluxMint to FluxCyan,
        FluxAmber to FluxPink,
        FluxPink to FluxBlue,
        FluxCyan to FluxPurple
    )
    val icons = listOf(
        Icons.Rounded.Casino,
        Icons.Rounded.Psychology,
        Icons.Rounded.Style,
        Icons.Rounded.Brush,
        Icons.Rounded.Flip,
        Icons.Rounded.LocalFireDepartment
    )
    val pair = colors[index % colors.size]
    val icon = icons[index % icons.size]
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(pair.first, pair.second)))
            .border(1.6.dp, Color.White.copy(alpha = 0.78f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (decodedPhoto != null) {
            Image(
                bitmap = decodedPhoto,
                contentDescription = "Foto profil pemain",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(icon, contentDescription = "Avatar pemain", tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}
