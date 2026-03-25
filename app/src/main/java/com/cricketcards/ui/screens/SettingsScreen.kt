package com.cricketcards.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricketcards.data.SettingsManager
import com.cricketcards.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings = remember { SettingsManager.getInstance(context) }

    val sfxEnabled by settings.sfxEnabled.collectAsState()
    val musicEnabled by settings.musicEnabled.collectAsState()
    val sfxVolume by settings.sfxVolume.collectAsState()
    val musicVolume by settings.musicVolume.collectAsState()
    val hapticsEnabled by settings.hapticsEnabled.collectAsState()
    val themeId by settings.themeId.collectAsState()
    val fontScale by settings.fontScale.collectAsState()
    val highContrast by settings.highContrast.collectAsState()
    val colorBlindMode by settings.colorBlindMode.collectAsState()
    val confirmStatPick by settings.confirmStatPick.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF030B0F),
                        Color(0xFF071A12),
                        Color(0xFF0A1628),
                        Color(0xFF06101C)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF607D8B))
                }
                Text(
                    "SETTINGS",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldAccent,
                    letterSpacing = 3.sp
                )
                Spacer(modifier = Modifier.width(48.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ===== AUDIO SECTION =====
            SettingsSectionHeader(icon = Icons.Default.VolumeUp, title = "AUDIO")

            SettingsToggle(
                title = "Sound Effects",
                subtitle = "Victory, defeat, and interaction sounds",
                checked = sfxEnabled,
                onCheckedChange = { settings.setSfxEnabled(it) }
            )

            if (sfxEnabled) {
                SettingsSlider(
                    title = "SFX Volume",
                    value = sfxVolume,
                    onValueChange = { settings.setSfxVolume(it) }
                )
            }

            SettingsToggle(
                title = "Background Music",
                subtitle = "Stadium ambient and crowd sounds",
                checked = musicEnabled,
                onCheckedChange = { settings.setMusicEnabled(it) }
            )

            if (musicEnabled) {
                SettingsSlider(
                    title = "Music Volume",
                    value = musicVolume,
                    onValueChange = { settings.setMusicVolume(it) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ===== HAPTICS SECTION =====
            SettingsSectionHeader(icon = Icons.Default.Vibration, title = "HAPTICS")

            SettingsToggle(
                title = "Vibration Feedback",
                subtitle = "Vibrate on card flip, win, loss, and taps",
                checked = hapticsEnabled,
                onCheckedChange = { settings.setHapticsEnabled(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ===== THEME SECTION =====
            SettingsSectionHeader(icon = Icons.Default.Palette, title = "THEME")

            val themes = listOf(
                ThemeOption("dark", "Midnight Dark", Color(0xFF0A1628), Color(0xFF1B5E20)),
                ThemeOption("green", "Stadium Green", Color(0xFF0D2818), Color(0xFF4CAF50)),
                ThemeOption("blue", "Classic Blue", Color(0xFF0D1B3C), Color(0xFF1565C0)),
                ThemeOption("purple", "Midnight Purple", Color(0xFF1A0A2E), Color(0xFF7B1FA2))
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                themes.forEach { theme ->
                    val isSelected = themeId == theme.id
                    Surface(
                        onClick = { settings.setThemeId(theme.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = theme.bgColor,
                        border = BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) GoldAccent else Color(0xFF2A3A4A)
                        )
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .background(theme.accentColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    theme.name.split(" ").last(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) GoldAccent else Color(0xFF78909C)
                                )
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        null,
                                        modifier = Modifier.size(14.dp),
                                        tint = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ===== GAMEPLAY SECTION =====
            SettingsSectionHeader(icon = Icons.Default.SportsEsports, title = "GAMEPLAY")

            SettingsToggle(
                title = "Confirm Stat Pick",
                subtitle = "Show confirmation before locking in your choice",
                checked = confirmStatPick,
                onCheckedChange = { settings.setConfirmStatPick(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ===== ACCESSIBILITY SECTION =====
            SettingsSectionHeader(icon = Icons.Default.Accessibility, title = "ACCESSIBILITY")

            SettingsToggle(
                title = "High Contrast",
                subtitle = "Increase text and border contrast",
                checked = highContrast,
                onCheckedChange = { settings.setHighContrast(it) }
            )

            SettingsToggle(
                title = "Color Blind Mode",
                subtitle = "Use patterns and shapes alongside colors",
                checked = colorBlindMode,
                onCheckedChange = { settings.setColorBlindMode(it) }
            )

            // Font scale
            Text(
                "TEXT SIZE",
                fontSize = 10.sp,
                color = Color(0xFF607D8B),
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.85f to "Small", 1.0f to "Normal", 1.15f to "Large", 1.3f to "XL").forEach { (scale, label) ->
                    val isSelected = fontScale == scale
                    FilterChip(
                        selected = isSelected,
                        onClick = { settings.setFontScale(scale) },
                        label = {
                            Text(
                                label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CricketGreen,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF0E1A2B),
                            labelColor = Color(0xFF78909C)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = Color(0xFF2A3A4A),
                            selectedBorderColor = CricketGreenLight
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Match history clear
            SettingsSectionHeader(icon = Icons.Default.History, title = "DATA")

            var showClearConfirm by remember { mutableStateOf(false) }

            OutlinedButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF5350)),
                border = BorderStroke(1.dp, Color(0xFFEF5350).copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.DeleteForever, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Clear Match History", fontWeight = FontWeight.Bold)
            }

            if (showClearConfirm) {
                AlertDialog(
                    onDismissRequest = { showClearConfirm = false },
                    title = { Text("Clear History?", color = Color.White) },
                    text = { Text("This will permanently delete all match history.", color = Color(0xFF90A4AE)) },
                    confirmButton = {
                        TextButton(onClick = {
                            settings.clearMatchHistory()
                            showClearConfirm = false
                        }) {
                            Text("CLEAR", color = Color(0xFFEF5350))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearConfirm = false }) {
                            Text("CANCEL", color = Color(0xFF78909C))
                        }
                    },
                    containerColor = Color(0xFF0E1A2B),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // App version
            Text(
                "Cricket Cards v1.0",
                fontSize = 12.sp,
                color = Color(0xFF37474F),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsSectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = GoldAccent
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            title,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = GoldAccent,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(GoldAccent.copy(alpha = 0.3f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun SettingsToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1A2B).copy(alpha = 0.6f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = Color(0xFF78909C)
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = GoldAccent,
                    checkedTrackColor = CricketGreen,
                    uncheckedThumbColor = Color(0xFF546E7A),
                    uncheckedTrackColor = Color(0xFF1A2A3A)
                )
            )
        }
    }
}

@Composable
private fun SettingsSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1A2B).copy(alpha = 0.4f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp, horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                fontSize = 12.sp,
                color = Color(0xFF90A4AE),
                modifier = Modifier.width(80.dp)
            )
            Slider(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = GoldAccent,
                    activeTrackColor = CricketGreen,
                    inactiveTrackColor = Color(0xFF1A2A3A)
                )
            )
            Text(
                "${(value * 100).toInt()}%",
                fontSize = 11.sp,
                color = Color(0xFF78909C),
                modifier = Modifier.width(36.dp)
            )
        }
    }
}

private data class ThemeOption(
    val id: String,
    val name: String,
    val bgColor: Color,
    val accentColor: Color
)
