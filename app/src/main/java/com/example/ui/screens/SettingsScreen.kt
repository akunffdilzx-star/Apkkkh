package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserSettings
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPink
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUpdateProfile: (String, Int) -> Unit,
    onPickProfilePhoto: (Uri) -> Unit,
    onClearProfilePhoto: () -> Unit,
    onAddProfile: (String, Int, Uri?) -> Unit,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onToggleMute: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onLightweightGlassChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickProfilePhoto(uri)
    }

    var nameInput by remember(settings.activeProfileId, settings.playerName) { mutableStateOf(settings.playerName) }
    var selectedAvatar by remember(settings.activeProfileId, settings.avatarIndex) { mutableIntStateOf(settings.avatarIndex) }
    var nameError by remember { mutableStateOf<String?>(null) }

    var newProfileName by remember { mutableStateOf("") }
    var newProfileAvatar by remember { mutableIntStateOf(1) }
    var addError by remember { mutableStateOf<String?>(null) }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "Pengaturan",
                subtitle = "Profil Pemain, Audio & Liquid Glass",
                onBack = onBack,
                isMuted = settings.isMuted,
                onToggleMute = onToggleMute
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Multi-Profile Switcher & Add Profile
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentColor = FluxMint
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Daftar Profil Tersimpan (${settings.profiles.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        settings.profiles.forEach { profile ->
                            val isActive = profile.id == settings.activeProfileId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isActive) FluxCyan.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                                    .border(
                                        1.dp,
                                        if (isActive) FluxCyan else Color.White.copy(alpha = 0.14f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectProfile(profile.id) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarBadge(index = profile.avatarIndex, photoPath = profile.photoPath, modifier = Modifier.size(38.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    if (isActive) {
                                        Text("Profil Aktif", style = MaterialTheme.typography.labelSmall, color = FluxCyan)
                                    }
                                }
                                if (isActive) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Aktif", tint = FluxCyan)
                                }
                                if (settings.profiles.size > 1) {
                                    IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus profil", tint = FluxCoral)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Tambah Profil Baru", style = MaterialTheme.typography.labelLarge, color = FluxMint)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            (0..5).forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .alpha(if (newProfileAvatar == idx) 1f else 0.45f)
                                        .clickable { newProfileAvatar = idx }
                                        .padding(2.dp)
                                ) {
                                    AvatarBadge(index = idx, modifier = Modifier.size(36.dp))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = newProfileName,
                            onValueChange = {
                                newProfileName = it.take(20)
                                addError = null
                            },
                            label = { Text("Nama Profil Baru") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_add_profile_input"),
                            colors = profileTextFieldColors()
                        )
                        if (addError != null) {
                            Text(addError!!, color = FluxCoral, style = MaterialTheme.typography.bodyMedium)
                        }
                        LiquidGlassSecondaryButton(
                            text = "Tambah Profil",
                            onClick = {
                                if (newProfileName.isBlank()) {
                                    addError = "Masukkan nama profil baru terlebih dahulu."
                                } else {
                                    onAddProfile(newProfileName, newProfileAvatar, null)
                                    newProfileName = ""
                                    addError = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            accentColor = FluxMint,
                            leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                            testTag = "settings_add_profile_button"
                        )
                    }
                }

                // Edit Active Profile
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentColor = FluxCyan
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Ubah Profil Aktif", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarBadge(
                                index = selectedAvatar,
                                photoPath = settings.photoPath,
                                modifier = Modifier.size(62.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiquidGlassSecondaryButton(
                                    text = if (settings.photoPath != null) "Ganti Foto Profil" else "Pilih Foto Profil",
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    accentColor = FluxCyan,
                                    leadingIcon = { Icon(Icons.Rounded.AddAPhoto, null, tint = FluxCyan, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "settings_pick_photo_button"
                                )
                                if (settings.photoPath != null) {
                                    LiquidGlassSecondaryButton(
                                        text = "Hapus Foto Profil",
                                        onClick = onClearProfilePhoto,
                                        accentColor = FluxCoral,
                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = FluxCoral, modifier = Modifier.size(18.dp)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "settings_clear_photo_button"
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            (0..5).forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .alpha(if (selectedAvatar == idx) 1f else 0.45f)
                                        .clickable { selectedAvatar = idx }
                                        .padding(2.dp)
                                ) {
                                    AvatarBadge(index = idx)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = {
                                nameInput = it.take(20)
                                nameError = null
                            },
                            label = { Text("Nama Pemain Aktif") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_name_input"),
                            colors = profileTextFieldColors()
                        )
                        if (nameError != null) {
                            Text(nameError!!, color = FluxCoral, style = MaterialTheme.typography.bodyMedium)
                        }
                        LiquidGlassButton(
                            text = "Simpan Perubahan Profil",
                            onClick = {
                                if (nameInput.isBlank()) {
                                    nameError = "Nama pemain tidak boleh kosong."
                                } else {
                                    onUpdateProfile(nameInput, selectedAvatar)
                                    nameError = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "settings_save_profile"
                        )
                    }
                }

                // Audio Controls
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentColor = FluxPink
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Sistem Audio & Mikrofon", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bisukan Semua Audio (Mute)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text("Semua timer & status tetap tampil secara visual.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Switch(
                                checked = settings.isMuted,
                                onCheckedChange = { onToggleMute() },
                                modifier = Modifier.testTag("settings_mute_switch")
                            )
                        }

                        Text("Volume Musik Latar (${(settings.musicVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Slider(
                            value = settings.musicVolume,
                            onValueChange = onMusicVolumeChange,
                            enabled = !settings.isMuted,
                            colors = SliderDefaults.colors(thumbColor = FluxCyan, activeTrackColor = FluxCyan)
                        )

                        Text("Volume Efek Suara (${(settings.sfxVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = onSfxVolumeChange,
                            enabled = !settings.isMuted,
                            colors = SliderDefaults.colors(thumbColor = FluxPink, activeTrackColor = FluxPink)
                        )

                        Text(
                            text = "Mikrofon On/Off tersedia di bilah atas setiap game (memakai izin RECORD_AUDIO untuk deteksi level suara lokal & status aktif di ruang online; streaming suara real-time antar jaringan memerlukan server WebRTC terpisah).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Visual Performance
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentColor = FluxPurple
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Performa & Tema Liquid Glass", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text("Mode Kaca Ringan (Nonaktifkan Blur)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text("Gunakan tampilan kaca padat tanpa blur latar jika animasi terasa berat.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Switch(
                                checked = settings.lightweightGlass,
                                onCheckedChange = onLightweightGlassChange,
                                modifier = Modifier.testTag("settings_lightweight_switch")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun profileTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FluxCyan,
    unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = FluxCyan,
    unfocusedLabelColor = TextSecondary
)
