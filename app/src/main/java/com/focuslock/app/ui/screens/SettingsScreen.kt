package com.focuslock.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.core.EmergencyExitMode
import com.focuslock.app.core.LockConfigAndState
import com.focuslock.app.core.PermissionStatus
import com.focuslock.app.ui.theme.FocusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: LockConfigAndState,
    permissionStatus: PermissionStatus,
    onExitModeChange: (EmergencyExitMode) -> Unit,
    onEmergencyPhraseChange: (String) -> Boolean,
    onLongPressSecondsChange: (Int) -> Unit,
    onResumeOnBootChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onBack: () -> Unit
) {
    var phraseDraft by remember(state.emergencyPhrase) { mutableStateOf(state.emergencyPhrase) }
    var phraseMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = FocusColors.LightBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "设置与权限",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FocusColors.CharcoalInk
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = FocusColors.CharcoalInk
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = FocusColors.LightBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section: Emergency Exit
            SectionHeader("紧急退出方式")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = FocusColors.LightSurface
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onExitModeChange(EmergencyExitMode.PHRASE) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.emergencyExitMode == EmergencyExitMode.PHRASE,
                            onClick = { onExitModeChange(EmergencyExitMode.PHRASE) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = FocusColors.TomatoPrimary
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "输入口令解锁（推荐）",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = FocusColors.CharcoalInk
                            )
                            Text(
                                text = "禁止粘贴，需完整手输口令才能提前结束",
                                fontSize = 12.sp,
                                color = FocusColors.MutedInk
                            )
                        }
                    }

                    if (state.emergencyExitMode == EmergencyExitMode.PHRASE) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = phraseDraft,
                                onValueChange = {
                                    phraseDraft = it.take(40)
                                    phraseMessage = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("解锁口令") },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = FocusColors.TomatoPrimary,
                                    unfocusedBorderColor = FocusColors.DividerLight
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        val def = LockConfigAndState.DEFAULT_EMERGENCY_PHRASE
                                        phraseDraft = def
                                        onEmergencyPhraseChange(def)
                                        phraseMessage = "已恢复默认口令"
                                    }
                                ) {
                                    Text("恢复默认", color = FocusColors.MutedInk)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val saved = onEmergencyPhraseChange(phraseDraft)
                                        phraseMessage = if (saved) "口令已保存" else "口令不能为空"
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("保存口令", color = FocusColors.TomatoPrimary)
                                }
                            }
                            phraseMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    fontSize = 12.sp,
                                    color = if (msg.contains("不能")) FocusColors.WarningAmber else FocusColors.SuccessGreen
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = FocusColors.DividerLight, modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onExitModeChange(EmergencyExitMode.LONG_PRESS) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.emergencyExitMode == EmergencyExitMode.LONG_PRESS,
                            onClick = { onExitModeChange(EmergencyExitMode.LONG_PRESS) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = FocusColors.TomatoPrimary
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "长按按钮解锁",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = FocusColors.CharcoalInk
                            )
                            Text(
                                text = "连续按住解锁按钮不松开，中途松开自动重置",
                                fontSize = 12.sp,
                                color = FocusColors.MutedInk
                            )
                        }
                    }

                    if (state.emergencyExitMode == EmergencyExitMode.LONG_PRESS) {
                        Row(
                            modifier = Modifier.padding(start = 48.dp, top = 4.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10).forEach { seconds ->
                                FilterChip(
                                    selected = state.longPressSeconds == seconds,
                                    onClick = { onLongPressSecondsChange(seconds) },
                                    label = { Text("长按 $seconds 秒") },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FocusColors.TomatoPrimarySoft,
                                        selectedLabelColor = FocusColors.TomatoPrimary
                                    ),
                                    border = null
                                )
                            }
                        }
                    }
                }
            }

            // Section: Behavior
            SectionHeader("锁屏行为")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = FocusColors.LightSurface
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    ToggleRow(
                        title = "重启后自动恢复锁屏",
                        subtitle = "若倒计时未结束时重启手机，开机后继续锁屏",
                        checked = state.resumeOnBoot,
                        onCheckedChange = onResumeOnBootChange
                    )
                    HorizontalDivider(color = FocusColors.DividerLight)
                    ToggleRow(
                        title = "锁屏页保持屏幕常亮",
                        subtitle = "方便放在桌面当作番茄钟查看倒计时",
                        checked = state.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange
                    )
                }
            }

            // Section: Permissions
            SectionHeader("系统权限检查")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = FocusColors.LightSurface
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    PermissionCheckItem(
                        title = "无障碍服务",
                        subtitle = "仅读取前台应用包名，用于拦截非白名单应用",
                        granted = permissionStatus.accessibilityEnabled,
                        onClick = onRequestAccessibility
                    )
                    HorizontalDivider(color = FocusColors.DividerLight)
                    PermissionCheckItem(
                        title = "悬浮窗 / 上层显示",
                        subtitle = "用于将锁屏界面即时拉回前台",
                        granted = permissionStatus.overlayGranted,
                        onClick = onRequestOverlay
                    )
                    HorizontalDivider(color = FocusColors.DividerLight)
                    PermissionCheckItem(
                        title = "通知权限",
                        subtitle = "显示倒计时并支持点击返回锁屏界面",
                        granted = permissionStatus.notificationGranted,
                        onClick = onRequestNotification
                    )
                    HorizontalDivider(color = FocusColors.DividerLight)
                    PermissionCheckItem(
                        title = "忽略电池优化",
                        subtitle = "防止系统在长时间锁屏期间杀掉后台服务",
                        granted = permissionStatus.ignoringBatteryOptimizations,
                        onClick = onRequestBatteryOptimization
                    )
                }
            }

            // OEM ROM Tip Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAppDetails),
                shape = RoundedCornerShape(16.dp),
                color = FocusColors.LightSurfaceVariant.copy(alpha = 0.75f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = FocusColors.MutedInk,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "国产系统防杀后台提示",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FocusColors.CharcoalInk
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "在小米/澎湃OS、OPPO/ColorOS、vivo/OriginOS 等机型上，若切出后拉回变慢，请点此进入应用信息，开启「自启动」和「后台弹出界面」。",
                            fontSize = 12.sp,
                            color = FocusColors.MutedInk,
                            lineHeight = 18.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = FocusColors.MutedInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = FocusColors.MutedInk,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = FocusColors.CharcoalInk
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = FocusColors.MutedInk
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = FocusColors.TomatoPrimary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = FocusColors.DividerLight
            )
        )
    }
}

@Composable
private fun PermissionCheckItem(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = FocusColors.CharcoalInk
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = FocusColors.MutedInk
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = FocusColors.SuccessGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "已就绪",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = FocusColors.SuccessGreen
                )
            }
        } else {
            Text(
                text = "去设置",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = FocusColors.TomatoPrimary
            )
        }
    }
}
