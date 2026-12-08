package com.srautoclick.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.srautoclick.R
import com.srautoclick.service.ActiveOverlayMode
import com.srautoclick.settings.DispatchMode
import com.srautoclick.settings.ModeConfigState
import com.srautoclick.settings.SettingsState
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    settings: SettingsState,
    activeMode: ActiveOverlayMode,
    accessibilityReady: Boolean,
    overlayReady: Boolean,
    onStartMode: (ActiveOverlayMode) -> Unit,
    onStopMode: () -> Unit,
    onSingleConfigChange: (ModeConfigState) -> Unit,
    onMultiConfigChange: (ModeConfigState) -> Unit,
    onSwipeConfigChange: (ModeConfigState) -> Unit,
    onSelectPreset: (String, Int) -> Unit,
    onSavePreset: (String) -> Unit,
    onCreatePreset: (String, String) -> Unit,
    onRenamePreset: (String, Int, String) -> Unit,
    onTargetSizeChange: (Float) -> Unit,
    onControllerScaleChange: (Int) -> Unit,
    onAntiDetectionChange: (Boolean) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val needsPermission = when (settings.dispatchMode) {
        DispatchMode.ACCESSIBILITY -> !accessibilityReady
        DispatchMode.ROOT -> !overlayReady
    }

    var singleExpanded by rememberSaveable { mutableStateOf(true) }
    var multiExpanded by rememberSaveable { mutableStateOf(false) }
    var swipeExpanded by rememberSaveable { mutableStateOf(false) }
    var generalExpanded by rememberSaveable { mutableStateOf(false) }

    var presetDialogMode by remember { mutableStateOf<String?>(null) }
    var presetDialogId by remember { mutableStateOf<Int?>(null) }
    var presetDialogInitial by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(Unit) {
                    detectTapGestures { focusManager.clearFocus() }
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.height(40.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                val isRootMode = settings.dispatchMode == DispatchMode.ROOT
                Surface(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSettingsClick),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(if (isRootMode) R.string.mode_badge_root else R.string.mode_badge_non_root),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isRootMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onSettingsClick),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (needsPermission) {
                PermissionNoticeBanner(
                    isRoot = settings.dispatchMode == DispatchMode.ROOT,
                    onEnableClick = onOpenPermissionSettings
                )
            }

            ExpandableModeCard(
                icon = Icons.Rounded.TouchApp,
                title = stringResource(R.string.single_target),
                summary = modeSummaryText(settings.singleConfig, showSwipe = false),
                speedLabel = stringResource(R.string.speed),
                config = settings.singleConfig,
                presets = settings.singlePresets,
                activePresetId = settings.activeSinglePresetId,
                expanded = singleExpanded,
                isActive = activeMode == ActiveOverlayMode.SINGLE,
                showSwipeControls = false,
                onToggleExpand = { singleExpanded = !singleExpanded },
                onConfigChange = onSingleConfigChange,
                onSelectPreset = { id -> onSelectPreset("single", id) },
                onSavePreset = {
                    onSavePreset("single")
                    Toast.makeText(context, context.getString(R.string.preset_saved), Toast.LENGTH_SHORT).show()
                },
                onOpenNewPreset = {
                    presetDialogMode = "single"
                    presetDialogId = null
                    presetDialogInitial = ""
                },
                onOpenRenamePreset = { id, curName ->
                    presetDialogMode = "single"
                    presetDialogId = id
                    presetDialogInitial = curName
                },
                onToggleStart = {
                    if (activeMode == ActiveOverlayMode.SINGLE) onStopMode()
                    else onStartMode(ActiveOverlayMode.SINGLE)
                }
            )

            ExpandableModeCard(
                icon = Icons.Rounded.Layers,
                title = stringResource(R.string.multi_target),
                summary = modeSummaryText(settings.multiConfig, showSwipe = false),
                speedLabel = stringResource(R.string.speed),
                config = settings.multiConfig,
                presets = settings.multiPresets,
                activePresetId = settings.activeMultiPresetId,
                expanded = multiExpanded,
                isActive = activeMode == ActiveOverlayMode.MULTI,
                showSwipeControls = false,
                onToggleExpand = { multiExpanded = !multiExpanded },
                onConfigChange = onMultiConfigChange,
                onSelectPreset = { id -> onSelectPreset("multi", id) },
                onSavePreset = {
                    onSavePreset("multi")
                    Toast.makeText(context, context.getString(R.string.preset_saved), Toast.LENGTH_SHORT).show()
                },
                onOpenNewPreset = {
                    presetDialogMode = "multi"
                    presetDialogId = null
                    presetDialogInitial = ""
                },
                onOpenRenamePreset = { id, curName ->
                    presetDialogMode = "multi"
                    presetDialogId = id
                    presetDialogInitial = curName
                },
                onToggleStart = {
                    if (activeMode == ActiveOverlayMode.MULTI) onStopMode()
                    else onStartMode(ActiveOverlayMode.MULTI)
                }
            )

            ExpandableModeCard(
                icon = Icons.Rounded.SwapVert,
                title = stringResource(R.string.auto_swipe),
                summary = modeSummaryText(settings.swipeConfig, showSwipe = true),
                speedLabel = stringResource(R.string.interval),
                config = settings.swipeConfig,
                presets = settings.swipePresets,
                activePresetId = settings.activeSwipePresetId,
                expanded = swipeExpanded,
                isActive = activeMode == ActiveOverlayMode.SWIPE,
                showSwipeControls = true,
                onToggleExpand = { swipeExpanded = !swipeExpanded },
                onConfigChange = onSwipeConfigChange,
                onSelectPreset = { id -> onSelectPreset("swipe", id) },
                onSavePreset = {
                    onSavePreset("swipe")
                    Toast.makeText(context, context.getString(R.string.preset_saved), Toast.LENGTH_SHORT).show()
                },
                onOpenNewPreset = {
                    presetDialogMode = "swipe"
                    presetDialogId = null
                    presetDialogInitial = ""
                },
                onOpenRenamePreset = { id, curName ->
                    presetDialogMode = "swipe"
                    presetDialogId = id
                    presetDialogInitial = curName
                },
                onToggleStart = {
                    if (activeMode == ActiveOverlayMode.SWIPE) onStopMode()
                    else onStartMode(ActiveOverlayMode.SWIPE)
                }
            )

            ExpandableGeneralCard(
                targetSizeDp = settings.targetSizeDp,
                controllerScalePct = settings.controllerScalePct,
                antiDetection = settings.antiDetection,
                expanded = generalExpanded,
                onToggleExpand = { generalExpanded = !generalExpanded },
                onTargetSizeChange = onTargetSizeChange,
                onControllerScaleChange = onControllerScaleChange,
                onAntiDetectionChange = onAntiDetectionChange
            )
        }
    }

    val dialogMode = presetDialogMode
    if (dialogMode != null) {
        PresetNameDialog(
            title = stringResource(if (presetDialogId == null) R.string.preset_new else R.string.preset_rename),
            initialName = presetDialogInitial,
            onSave = { entered ->
                val targetId = presetDialogId
                if (targetId == null) onCreatePreset(dialogMode, entered)
                else onRenamePreset(dialogMode, targetId, entered)
                presetDialogMode = null
            },
            onDismiss = { presetDialogMode = null }
        )
    }
}

@Composable
private fun ExpandableGeneralCard(
    targetSizeDp: Float,
    controllerScalePct: Int,
    antiDetection: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onTargetSizeChange: (Float) -> Unit,
    onControllerScaleChange: (Int) -> Unit,
    onAntiDetectionChange: (Boolean) -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "generalChevron"
    )
    val headerShape = if (expanded) {
        RoundedCornerShape(20.dp, 20.dp, 4.dp, 4.dp)
    } else {
        RoundedCornerShape(20.dp)
    }

    var draftTargetSize by remember(targetSizeDp) { mutableFloatStateOf(targetSizeDp) }
    var draftControllerScale by remember(controllerScalePct) { mutableIntStateOf(controllerScalePct) }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .clickable(onClick = onToggleExpand),
            shape = headerShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeIconBadge(icon = Icons.Rounded.Tune, highlighted = expanded)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.general_settings),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${draftTargetSize.roundToInt()}dp · $draftControllerScale%",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp, 4.dp, 20.dp, 20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF14161A))
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(68.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(draftTargetSize.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x38000000))
                                        .border(2.2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .border(0.8.dp, Color(0x88000000), CircleShape)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clipToBounds()
                                    .horizontalScroll(rememberScrollState()),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                val barScale = 1f + ((draftControllerScale - 100) / 200f) * 1.1f
                                val previewBtnSize = (22f * barScale).dp
                                val previewIconSize = (13f * barScale).dp
                                val previewPadH = (5f * barScale).dp
                                val previewPadV = (4f * barScale).dp

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(Color(0xEB1B1E24))
                                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
                                        .padding(horizontal = previewPadH, vertical = previewPadV),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(previewBtnSize), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF66BB6A), modifier = Modifier.size(previewIconSize))
                                    }
                                    Box(modifier = Modifier.size(previewBtnSize), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(previewIconSize))
                                    }
                                    Box(modifier = Modifier.size(previewBtnSize), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null, tint = Color.White, modifier = Modifier.size(previewIconSize))
                                    }
                                    Box(modifier = Modifier.size(previewBtnSize), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(previewIconSize))
                                    }
                                    Box(modifier = Modifier.size(previewBtnSize), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFFEF5350), modifier = Modifier.size(previewIconSize))
                                    }
                                    Box(modifier = Modifier.size(previewBtnSize), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.DragIndicator, contentDescription = null, tint = Color.White, modifier = Modifier.size(previewIconSize))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.target_size),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${draftTargetSize.roundToInt()}dp",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    draftTargetSize = 44f
                                    onTargetSizeChange(44f)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    CompactSlider(
                        value = draftTargetSize,
                        valueRange = 28f..64f,
                        onValueChange = { raw -> draftTargetSize = raw.roundToInt().toFloat() },
                        onValueChangeFinished = { onTargetSizeChange(draftTargetSize) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.controller_size),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$draftControllerScale%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    draftControllerScale = 100
                                    onControllerScaleChange(100)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    CompactSlider(
                        value = draftControllerScale.toFloat(),
                        valueRange = 100f..300f,
                        onValueChange = { raw -> draftControllerScale = raw.roundToInt() },
                        onValueChangeFinished = { onControllerScaleChange(draftControllerScale) }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAntiDetectionChange(!antiDetection) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.anti_detection),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.anti_detection_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = antiDetection, onCheckedChange = onAntiDetectionChange)
                    }
                }
            }
        }
    }
}
