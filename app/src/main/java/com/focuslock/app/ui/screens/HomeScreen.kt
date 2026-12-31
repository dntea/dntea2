package com.focuslock.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.core.InstalledAppsProvider
import com.focuslock.app.core.LockConfigAndState
import com.focuslock.app.core.PermissionStatus
import com.focuslock.app.ui.theme.FocusColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val QUICK_PRESETS = listOf(15, 25, 45, 60, 90, 120)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: LockConfigAndState,
    permissionStatus: PermissionStatus,
    onDurationChange: (Int) -> Unit,
    onFocusNoteChange: (String) -> Unit,
    onOpenWhitelist: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit,
    onStartLock: () -> Unit
) {
    val context = LocalContext.current
    var showPermissionDialog by remember { mutableStateOf(false) }
    var previewIcons by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }

    LaunchedEffect(state.whitelistedPackages) {
        val samplePackages = state.whitelistedPackages.toList().take(5)
        previewIcons = withContext(Dispatchers.IO) {
            samplePackages.mapNotNull { InstalledAppsProvider.getAppIcon(context, it) }
        }
    }

    Scaffold(
        containerColor = FocusColors.LightBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "dntea2",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = FocusColors.CharcoalInk
                    )
                    Text(
                        text = "放下干扰，只留必要工具",
                        fontSize = 13.sp,
                        color = FocusColors.MutedInk
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = FocusColors.LightSurface,
                    shadowElevation = 1.dp
                ) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            tint = FocusColors.CharcoalInk
                        )
                    }
                }
            }

            // Conditional Permission Banner
            if (!permissionStatus.allCoreGranted || !permissionStatus.notificationGranted) {
                PermissionBannerCard(
                    permissionStatus = permissionStatus,
                    onRequestAccessibility = onRequestAccessibility,
                    onRequestOverlay = onRequestOverlay,
                    onRequestNotification = onRequestNotification
                )
            }

            // Duration Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = FocusColors.LightSurface,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "锁屏专注时长",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = FocusColors.MutedInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "${state.selectedDurationMinutes}",
                            fontSize = 60.sp,
                            fontWeight = FontWeight.Bold,
                            color = FocusColors.CharcoalInk,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "分钟",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = FocusColors.MutedInk,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = state.selectedDurationMinutes.toFloat(),
                        onValueChange = { onDurationChange(it.roundToInt().coerceIn(1, 240)) },
                        valueRange = 1f..240f,
                        colors = SliderDefaults.colors(
                            thumbColor = FocusColors.TomatoPrimary,
                            activeTrackColor = FocusColors.TomatoPrimary,
                            inactiveTrackColor = FocusColors.LightSurfaceVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUICK_PRESETS.forEach { preset ->
                            val selected = state.selectedDurationMinutes == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onDurationChange(preset) },
                                label = {
                                    Text(
                                        text = if (preset >= 60 && preset % 60 == 0) {
                                            "${preset / 60} 小时"
                                        } else {
                                            "$preset 分钟"
                                        },
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FocusColors.TomatoPrimarySoft,
                                    selectedLabelColor = FocusColors.TomatoPrimary,
                                    containerColor = FocusColors.LightBackground,
                                    labelColor = FocusColors.CharcoalInk
                                ),
                                border = null
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = state.focusNote,
                        onValueChange = onFocusNoteChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "专注目标（可选，例如：背单词 / 写论文）",
                                fontSize = 14.sp,
                                color = FocusColors.MutedInk
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FocusColors.TomatoPrimary,
                            unfocusedBorderColor = FocusColors.DividerLight,
                            focusedContainerColor = FocusColors.LightBackground,
                            unfocusedContainerColor = FocusColors.LightBackground
                        )
                    )
                }
            }

            // Whitelist Preview Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenWhitelist),
                shape = RoundedCornerShape(20.dp),
                color = FocusColors.LightSurface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FocusColors.TomatoPrimarySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = FocusColors.TomatoPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "白名单应用",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FocusColors.CharcoalInk
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val count = state.whitelistedPackages.size
                        Text(
                            text = if (count == 0) {
                                "未添加应用（电话与输入法默认可用）"
                            } else {
                                "已允许 $count 款应用在锁屏期间使用"
                            },
                            fontSize = 12.sp,
                            color = FocusColors.MutedInk
                        )
                        if (previewIcons.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                previewIcons.forEach { bmp ->
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                    )
                                }
                                if (count > previewIcons.size) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(FocusColors.LightSurfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+${count - previewIcons.size}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FocusColors.MutedInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "进入白名单",
                        tint = FocusColors.MutedInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Start Lock CTA
            Button(
                onClick = {
                    if (permissionStatus.allCoreGranted) {
                        onStartLock()
                    } else {
                        showPermissionDialog = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusColors.TomatoPrimary,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "开始锁屏专注",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            val exitHint = when (state.emergencyExitMode) {
                com.focuslock.app.core.EmergencyExitMode.PHRASE ->
                    "标准严格模式 · 提前退出需手动输入口令"
                com.focuslock.app.core.EmergencyExitMode.LONG_PRESS ->
                    "标准严格模式 · 提前退出需长按按钮 ${state.longPressSeconds} 秒"
            }
            Text(
                text = exitHint,
                fontSize = 12.sp,
                color = FocusColors.MutedInk,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            containerColor = FocusColors.LightSurface,
            title = {
                Text(
                    text = "尚未开启锁屏拦截权限",
                    fontWeight = FontWeight.SemiBold,
                    color = FocusColors.CharcoalInk
                )
            },
            text = {
                Text(
                    text = "要拦截非白名单应用并自动拉回锁屏界面，需要先开启「无障碍服务」和「悬浮窗/显示在其他应用上层」权限。\n\n你也可以先仅开启计时锁屏体验界面。",
                    fontSize = 14.sp,
                    color = FocusColors.MutedInk,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionDialog = false
                        if (!permissionStatus.accessibilityEnabled) {
                            onRequestAccessibility()
                        } else {
                            onRequestOverlay()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusColors.TomatoPrimary
                    )
                ) {
                    Text("去授权")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        onStartLock()
                    }
                ) {
                    Text("仅开启计时锁屏", color = FocusColors.MutedInk)
                }
            }
        )
    }
}

@Composable
private fun PermissionBannerCard(
    permissionStatus: PermissionStatus,
    onRequestAccessibility: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = FocusColors.WarningAmberSoft
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = FocusColors.WarningAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "完成以下授权以启用完整锁机拦截",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FocusColors.CharcoalInk
                )
            }

            PermissionActionRow(
                title = "无障碍服务（检测非白名单应用）",
                granted = permissionStatus.accessibilityEnabled,
                onClick = onRequestAccessibility
            )
            PermissionActionRow(
                title = "悬浮窗权限（切回锁屏界面）",
                granted = permissionStatus.overlayGranted,
                onClick = onRequestOverlay
            )
            if (!permissionStatus.notificationGranted) {
                PermissionActionRow(
                    title = "通知权限（显示倒计时与快捷返回）",
                    granted = false,
                    onClick = onRequestNotification
                )
            }
        }
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.72f))
            .clickable(enabled = !granted, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            color = FocusColors.CharcoalInk,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = FocusColors.SuccessGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "已开启",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = FocusColors.SuccessGreen
                )
            }
        } else {
            Text(
                text = "去开启 →",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = FocusColors.TomatoPrimary
            )
        }
    }
}
