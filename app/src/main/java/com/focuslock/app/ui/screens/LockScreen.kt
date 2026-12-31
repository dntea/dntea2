package com.focuslock.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.core.AppInfo
import com.focuslock.app.core.EmergencyExitMode
import com.focuslock.app.core.InstalledAppsProvider
import com.focuslock.app.core.LockConfigAndState
import com.focuslock.app.core.LockSessionCalculator
import com.focuslock.app.ui.theme.FocusColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object EmptyTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden
    override fun hide() {}
    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        // Intentionally disabled to prevent pasting emergency phrase
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockScreen(
    state: LockConfigAndState,
    onSessionExpired: () -> Unit,
    onLaunchWhitelistApp: (String) -> Unit,
    onEmergencyUnlock: () -> Unit,
    onFinishCompleted: () -> Unit
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showEmergencyDialog by remember { mutableStateOf(false) }
    var showMoreAppsSheet by remember { mutableStateOf(false) }
    var whitelistApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }

    // Block back button while actively locked
    BackHandler(enabled = state.isLocked) { /* Intentionally blocked */ }

    // Smooth periodic countdown tick
    LaunchedEffect(state.isLocked, state.lockEndTimeMs) {
        while (state.isLocked && isActive) {
            val current = System.currentTimeMillis()
            nowMs = current
            if (current >= state.lockEndTimeMs) {
                onSessionExpired()
                break
            }
            delay(500L)
        }
    }

    // Load labels for whitelisted apps
    LaunchedEffect(state.whitelistedPackages) {
        val pkgs = state.whitelistedPackages.toList()
        whitelistApps = withContext(Dispatchers.IO) {
            pkgs.map { pkg ->
                AppInfo(
                    packageName = pkg,
                    label = InstalledAppsProvider.getAppLabel(context, pkg)
                )
            }.sortedBy { it.label }
        }
    }

    val snapshot = LockSessionCalculator.computeSnapshot(
        isLocked = state.isLocked,
        endTimestampMs = state.lockEndTimeMs,
        totalDurationMs = state.lockTotalDurationMs,
        nowMs = nowMs
    )

    val unlockTimeText = remember(state.lockEndTimeMs) {
        if (state.lockEndTimeMs > 0L) {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            "预计 ${fmt.format(Date(state.lockEndTimeMs))} 解锁"
        } else {
            ""
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.progress,
        animationSpec = tween(durationMillis = 450),
        label = "ring_progress"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = FocusColors.LockBackground
    ) {
        if (!state.isLocked && state.lastSessionCompleted) {
            CompletedView(
                focusNote = state.focusNote,
                onFinish = onFinishCompleted
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Status Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(FocusColors.LockSurface)
                        .border(1.dp, FocusColors.LockBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = FocusColors.LockAccentCoral,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "专注锁屏中",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = FocusColors.LockTextPrimary
                    )
                }

                // Center Ring & Countdown
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(264.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 10.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            val topLeft = Offset(inset, inset)

                            drawArc(
                                color = FocusColors.LockRingTrack,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )

                            val sweep = (1f - animatedProgress).coerceIn(0f, 1f) * 360f
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = FocusColors.LockAccentCoral,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = snapshot.formattedTime,
                                fontSize = if (snapshot.formattedTime.length > 5) 42.sp else 54.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FocusColors.LockTextPrimary,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = unlockTimeText,
                                fontSize = 13.sp,
                                color = FocusColors.LockTextSecondary
                            )
                        }
                    }

                    if (state.focusNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = state.focusNote,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = FocusColors.LockTextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // Bottom Section: Whitelist Dock + Subtle Emergency Exit
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    WhitelistDock(
                        apps = whitelistApps,
                        onAppClick = onLaunchWhitelistApp,
                        onMoreClick = { showMoreAppsSheet = true }
                    )

                    TextButton(onClick = { showEmergencyDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = FocusColors.LockTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "紧急解锁",
                            fontSize = 13.sp,
                            color = FocusColors.LockTextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showEmergencyDialog) {
        EmergencyExitDialog(
            mode = state.emergencyExitMode,
            expectedPhrase = state.emergencyPhrase,
            longPressSeconds = state.longPressSeconds,
            onDismiss = { showEmergencyDialog = false },
            onConfirmedUnlock = {
                showEmergencyDialog = false
                onEmergencyUnlock()
            }
        )
    }

    if (showMoreAppsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMoreAppsSheet = false },
            sheetState = sheetState,
            containerColor = FocusColors.LockSurface,
            contentColor = FocusColors.LockTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "白名单应用 (${whitelistApps.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FocusColors.LockTextPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(whitelistApps, key = { it.packageName }) { app ->
                        DockAppItem(
                            app = app,
                            onClick = {
                                showMoreAppsSheet = false
                                onLaunchWhitelistApp(app.packageName)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WhitelistDock(
    apps: List<AppInfo>,
    onAppClick: (String) -> Unit,
    onMoreClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = FocusColors.LockSurface.copy(alpha = 0.92f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, FocusColors.LockBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "白名单快捷入口",
                fontSize = 11.sp,
                color = FocusColors.LockTextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (apps.isEmpty()) {
                Text(
                    text = "未设置白名单应用（电话与输入法仍可正常使用）",
                    fontSize = 12.sp,
                    color = FocusColors.LockTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                val hasOverflow = apps.size > 4
                val visibleApps = if (hasOverflow) apps.take(3) else apps

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    visibleApps.forEach { app ->
                        DockAppItem(
                            app = app,
                            onClick = { onAppClick(app.packageName) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (hasOverflow) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onMoreClick)
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(FocusColors.LockSurfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "更多应用",
                                    tint = FocusColors.LockTextPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "更多(${apps.size - 3})",
                                fontSize = 11.sp,
                                color = FocusColors.LockTextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockAppItem(
    app: AppInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = withContext(Dispatchers.IO) {
            InstalledAppsProvider.getAppIcon(context, app.packageName)
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!,
                contentDescription = app.label,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(FocusColors.LockSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = FocusColors.LockTextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.label,
            fontSize = 11.sp,
            color = FocusColors.LockTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompletedView(
    focusNote: String,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(FocusColors.LockSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = FocusColors.LockAccentCoral,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "本次专注已完成",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = FocusColors.LockTextPrimary
        )
        if (focusNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = focusNote,
                fontSize = 15.sp,
                color = FocusColors.LockTextSecondary,
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FocusColors.LockAccentCoral,
                contentColor = FocusColors.LockBackground
            )
        ) {
            Text(
                text = "返回主页",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EmergencyExitDialog(
    mode: EmergencyExitMode,
    expectedPhrase: String,
    longPressSeconds: Int,
    onDismiss: () -> Unit,
    onConfirmedUnlock: () -> Unit
) {
    var activeMode by remember(mode) { mutableStateOf(mode) }

    when (activeMode) {
        EmergencyExitMode.PHRASE -> {
            var input by remember { mutableStateOf("") }
            val matched = LockSessionCalculator.isEmergencyPhraseMatch(input, expectedPhrase)

            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FocusColors.LockSurface,
                title = {
                    Text(
                        text = "紧急解锁确认",
                        fontWeight = FontWeight.SemiBold,
                        color = FocusColors.LockTextPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "如果确实需要提前退出，请输入以下口令：",
                            fontSize = 13.sp,
                            color = FocusColors.LockTextSecondary
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = FocusColors.LockSurfaceElevated
                        ) {
                            Text(
                                text = expectedPhrase,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FocusColors.LockAccentCoral,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        CompositionLocalProvider(LocalTextToolbar provides EmptyTextToolbar) {
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = "请输入上方口令",
                                        fontSize = 13.sp,
                                        color = FocusColors.LockTextSecondary
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = FocusColors.LockAccentCoral,
                                    unfocusedBorderColor = FocusColors.LockBorder,
                                    focusedTextColor = FocusColors.LockTextPrimary,
                                    unfocusedTextColor = FocusColors.LockTextPrimary
                                )
                            )
                        }
                        TextButton(
                            onClick = { activeMode = EmergencyExitMode.LONG_PRESS },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "输入不便？切换为长按 ${longPressSeconds} 秒解锁",
                                fontSize = 12.sp,
                                color = FocusColors.LockTextSecondary
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmedUnlock,
                        enabled = matched,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusColors.LockAccentCoral,
                            contentColor = FocusColors.LockBackground,
                            disabledContainerColor = FocusColors.LockSurfaceElevated,
                            disabledContentColor = FocusColors.LockTextSecondary
                        )
                    ) {
                        Text("确认退出")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("继续专注", color = FocusColors.LockTextSecondary)
                    }
                }
            )
        }

        EmergencyExitMode.LONG_PRESS -> {
            val scope = rememberCoroutineScope()
            var progress by remember { mutableFloatStateOf(0f) }
            var pressing by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FocusColors.LockSurface,
                title = {
                    Text(
                        text = "紧急解锁确认",
                        fontWeight = FontWeight.SemiBold,
                        color = FocusColors.LockTextPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "按住下方按钮不松开，持续 $longPressSeconds 秒即可提前退出。",
                            fontSize = 13.sp,
                            color = FocusColors.LockTextSecondary
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(FocusColors.LockSurfaceElevated)
                                .pointerInput(longPressSeconds) {
                                    detectTapGestures(
                                        onPress = {
                                            pressing = true
                                            val durationMs = longPressSeconds * 1000L
                                            val startMs = System.currentTimeMillis()
                                            val job = scope.launch {
                                                while (isActive) {
                                                    val elapsed = System.currentTimeMillis() - startMs
                                                    val next = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                                                    progress = next
                                                    if (next >= 1f) {
                                                        onConfirmedUnlock()
                                                        break
                                                    }
                                                    delay(32L)
                                                }
                                            }
                                            try {
                                                tryAwaitRelease()
                                            } finally {
                                                job.cancel()
                                                pressing = false
                                                if (progress < 1f) {
                                                    progress = 0f
                                                }
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .align(Alignment.CenterStart)
                                    .background(FocusColors.LockAccentCoral.copy(alpha = 0.85f))
                            )
                            Text(
                                text = if (pressing) {
                                    "保持按住... ${(progress * 100).toInt()}%"
                                } else {
                                    "长按 $longPressSeconds 秒解锁"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (progress > 0.55f) {
                                    FocusColors.LockBackground
                                } else {
                                    FocusColors.LockTextPrimary
                                }
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("继续专注", color = FocusColors.LockTextSecondary)
                    }
                }
            )
        }
    }
}
