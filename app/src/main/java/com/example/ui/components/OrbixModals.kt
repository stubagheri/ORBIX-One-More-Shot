package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AchievementIds
import com.example.data.OrbixUserProgress
import com.example.game.ThemeMode
import com.example.ui.theme.LocalOrbixTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    progress: OrbixUserProgress,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrbixTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showResetConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface,
        contentColor = tokens.gameObject,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.gameObject
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = tokens.gameObject
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.setting_theme),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.mutedInk
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ThemeOptionChip(
                    label = stringResource(R.string.theme_system),
                    selected = progress.themeMode == ThemeMode.SYSTEM,
                    onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_system_option")
                )
                ThemeOptionChip(
                    label = stringResource(R.string.theme_light),
                    selected = progress.themeMode == ThemeMode.LIGHT,
                    onClick = { onSelectTheme(ThemeMode.LIGHT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_light_option")
                )
                ThemeOptionChip(
                    label = stringResource(R.string.theme_dark),
                    selected = progress.themeMode == ThemeMode.DARK,
                    onClick = { onSelectTheme(ThemeMode.DARK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_dark_option")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = tokens.hairline)
            Spacer(modifier = Modifier.height(12.dp))

            SettingSwitchRow(
                label = stringResource(R.string.setting_sound),
                checked = progress.soundEnabled,
                onCheckedChange = onToggleSound,
                testTag = "sound_toggle_switch"
            )

            SettingSwitchRow(
                label = stringResource(R.string.setting_vibration),
                checked = progress.vibrationEnabled,
                onCheckedChange = onToggleVibration,
                testTag = "vibration_toggle_switch"
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = tokens.hairline)
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                onClick = { showResetConfirm = true },
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceVariant,
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("reset_progress_button")
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.setting_reset_progress),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.collisionAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = tokens.surface,
            titleContentColor = tokens.gameObject,
            textContentColor = tokens.mutedInk,
            title = {
                Text(
                    text = stringResource(R.string.reset_confirm_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reset_confirm_message),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text(
                        text = stringResource(R.string.confirm_reset),
                        color = tokens.collisionAccent,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = tokens.gameObject,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }
}

@Composable
private fun ThemeOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrbixTokens.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) tokens.gameObject else tokens.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) tokens.onGameObject else tokens.mutedInk
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val tokens = LocalOrbixTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = tokens.gameObject
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.onGameObject,
                checkedTrackColor = tokens.gameObject,
                uncheckedThumbColor = tokens.mutedInk,
                uncheckedTrackColor = tokens.surfaceVariant,
                uncheckedBorderColor = tokens.hairline
            )
        )
    }
}

private data class AchievementSpec(
    val id: String,
    val titleRes: Int,
    val descRes: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsBottomSheet(
    unlockedIds: Set<String>,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrbixTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val specs = remember {
        listOf(
            AchievementSpec(AchievementIds.FIRST_ORBIT, R.string.ach_first_orbit_title, R.string.ach_first_orbit_desc),
            AchievementSpec(AchievementIds.LEVEL_10, R.string.ach_level_10_title, R.string.ach_level_10_desc),
            AchievementSpec(AchievementIds.LEVEL_25, R.string.ach_level_25_title, R.string.ach_level_25_desc),
            AchievementSpec(AchievementIds.STREAK_5, R.string.ach_streak_5_title, R.string.ach_streak_5_desc),
            AchievementSpec(AchievementIds.DAILY_CHALLENGER, R.string.ach_daily_title, R.string.ach_daily_desc),
            AchievementSpec(AchievementIds.CENTURION, R.string.ach_century_title, R.string.ach_century_desc)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface,
        contentColor = tokens.gameObject,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.achievements_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.gameObject
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("achievements_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = tokens.gameObject
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            specs.forEach { spec ->
                val unlocked = unlockedIds.contains(spec.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (unlocked) tokens.surfaceVariant else tokens.background)
                        .border(
                            width = 1.dp,
                            color = if (unlocked) tokens.gameObject.copy(alpha = 0.25f) else tokens.hairline,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (unlocked) tokens.gameObject else tokens.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Default.EmojiEvents else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = if (unlocked) tokens.onGameObject else tokens.mutedInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(spec.titleRes),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (unlocked) tokens.gameObject else tokens.mutedInk
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(spec.descRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.mutedInk
                        )
                    }
                    if (unlocked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.achievement_unlocked),
                            tint = tokens.gameObject,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
