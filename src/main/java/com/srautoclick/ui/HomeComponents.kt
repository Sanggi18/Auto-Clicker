package com.srautoclick.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.srautoclick.R
import com.srautoclick.model.PresetItem
import com.srautoclick.settings.ModeConfigState
import com.srautoclick.settings.SwipeDirection

private enum class PopupPos { TOP, MIDDLE, BOTTOM, SINGLE }

private fun popupItemShape(pos: PopupPos): RoundedCornerShape = when (pos) {
    PopupPos.SINGLE -> RoundedCornerShape(18.dp)
    PopupPos.TOP -> RoundedCornerShape(18.dp, 18.dp, 4.dp, 4.dp)
    PopupPos.MIDDLE -> RoundedCornerShape(4.dp)
    PopupPos.BOTTOM -> RoundedCornerShape(4.dp, 4.dp, 18.dp, 18.dp)
}

@Composable
internal fun modeSummaryText(config: ModeConfigState, showSwipe: Boolean): String {
    val unitLabel = when (config.speedUnit) {
        1 -> stringResource(R.string.unit_sec)
        2 -> stringResource(R.string.unit_min)
        else -> stringResource(R.string.unit_ms)
    }
    val stopLabel = when (config.stopCondition) {
        1 -> "${config.timeSeconds}${stringResource(R.string.seconds_unit)}"
        2 -> "${config.cycles}×"
        else -> stringResource(R.string.stop_infinite)
    }
    return if (showSwipe) {
        val dirLabel = when (config.swipeDirection) {
            SwipeDirection.UP -> stringResource(R.string.dir_up)
            SwipeDirection.DOWN -> stringResource(R.string.dir_down)
            SwipeDirection.LEFT -> stringResource(R.string.dir_left)
            SwipeDirection.RIGHT -> stringResource(R.string.dir_right)
        }
        val durUnitLabel = when (config.swipeDurationUnit) {
            1 -> stringResource(R.string.unit_sec)
            2 -> stringResource(R.string.unit_min)
            else -> stringResource(R.string.unit_ms)
        }
        "$dirLabel · ${config.swipeDurationMs} $durUnitLabel · ${config.speedValue} $unitLabel"
    } else {
        "${config.speedValue} $unitLabel · $stopLabel"
    }
}

@Composable
internal fun PermissionNoticeBanner(
    isRoot: Boolean,
    onEnableClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (isRoot) R.string.permission_overlay_title else R.string.permission_accessibility_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(if (isRoot) R.string.permission_overlay_sub else R.string.permission_accessibility_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onEnableClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(
                    text = stringResource(R.string.enable),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
internal fun ExpandableModeCard(
    icon: ImageVector,
    title: String,
    summary: String,
    speedLabel: String,
    config: ModeConfigState,
    presets: List<PresetItem>,
    activePresetId: Int,
    expanded: Boolean,
    isActive: Boolean,
    showSwipeControls: Boolean,
    onToggleExpand: () -> Unit,
    onConfigChange: (ModeConfigState) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onSavePreset: () -> Unit,
    onOpenNewPreset: () -> Unit,
    onOpenRenamePreset: (Int, String) -> Unit,
    onToggleStart: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "modeChevron"
    )
    val headerShape = if (expanded) {
        RoundedCornerShape(20.dp, 20.dp, 4.dp, 4.dp)
    } else {
        RoundedCornerShape(20.dp)
    }

    var showDirMenu by remember { mutableStateOf(false) }
    var showSwipeDurUnitMenu by remember { mutableStateOf(false) }
    var showUnitMenu by remember { mutableStateOf(false) }
    var showStopMenu by remember { mutableStateOf(false) }
    var showPresetMenu by remember { mutableStateOf(false) }
    val activePreset = presets.firstOrNull { it.id == activePresetId } ?: presets.firstOrNull()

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
                HomeIconBadge(icon = icon, highlighted = expanded || isActive)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))

                val btnBg = if (isActive) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primary
                val btnFg = if (isActive) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimary
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(btnBg)
                        .clickable(onClick = onToggleStart)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = btnFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(if (isActive) R.string.stop else R.string.start),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = btnFg,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))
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
                    if (showSwipeControls) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.swipe_direction),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val dirText = when (config.swipeDirection) {
                                SwipeDirection.UP -> stringResource(R.string.dir_up)
                                SwipeDirection.DOWN -> stringResource(R.string.dir_down)
                                SwipeDirection.LEFT -> stringResource(R.string.dir_left)
                                SwipeDirection.RIGHT -> stringResource(R.string.dir_right)
                            }
                            Box {
                                ChevronDropdownTrigger(text = dirText, onClick = { showDirMenu = true })
                                OptionPopup(
                                    expanded = showDirMenu,
                                    items = listOf(
                                        Triple(stringResource(R.string.dir_up), config.swipeDirection == SwipeDirection.UP) {
                                            onConfigChange(config.copy(swipeDirection = SwipeDirection.UP))
                                            showDirMenu = false
                                        },
                                        Triple(stringResource(R.string.dir_down), config.swipeDirection == SwipeDirection.DOWN) {
                                            onConfigChange(config.copy(swipeDirection = SwipeDirection.DOWN))
                                            showDirMenu = false
                                        },
                                        Triple(stringResource(R.string.dir_left), config.swipeDirection == SwipeDirection.LEFT) {
                                            onConfigChange(config.copy(swipeDirection = SwipeDirection.LEFT))
                                            showDirMenu = false
                                        },
                                        Triple(stringResource(R.string.dir_right), config.swipeDirection == SwipeDirection.RIGHT) {
                                            onConfigChange(config.copy(swipeDirection = SwipeDirection.RIGHT))
                                            showDirMenu = false
                                        }
                                    ),
                                    onDismiss = { showDirMenu = false }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.swipe_duration),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val durUnitText = when (config.swipeDurationUnit) {
                                1 -> stringResource(R.string.unit_sec)
                                2 -> stringResource(R.string.unit_min)
                                else -> stringResource(R.string.unit_ms)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CompactNumberInput(
                                    value = config.swipeDurationMs,
                                    minValue = if (config.swipeDurationUnit == 0) 100 else 1,
                                    onValueChange = { next ->
                                        val safe = if (config.swipeDurationUnit == 0) next.coerceAtLeast(100) else next.coerceAtLeast(1)
                                        onConfigChange(config.copy(swipeDurationMs = safe))
                                    },
                                    width = 72
                                )
                                Box {
                                    ChevronDropdownTrigger(text = durUnitText, onClick = { showSwipeDurUnitMenu = true })
                                    OptionPopup(
                                        expanded = showSwipeDurUnitMenu,
                                        items = listOf(
                                            Triple(stringResource(R.string.unit_ms), config.swipeDurationUnit == 0) {
                                                onConfigChange(
                                                    config.copy(
                                                        swipeDurationUnit = 0,
                                                        swipeDurationMs = config.swipeDurationMs.coerceAtLeast(100)
                                                    )
                                                )
                                                showSwipeDurUnitMenu = false
                                            },
                                            Triple(stringResource(R.string.unit_sec), config.swipeDurationUnit == 1) {
                                                onConfigChange(config.copy(swipeDurationUnit = 1, swipeDurationMs = 1))
                                                showSwipeDurUnitMenu = false
                                            },
                                            Triple(stringResource(R.string.unit_min), config.swipeDurationUnit == 2) {
                                                onConfigChange(config.copy(swipeDurationUnit = 2, swipeDurationMs = 1))
                                                showSwipeDurUnitMenu = false
                                            }
                                        ),
                                        onDismiss = { showSwipeDurUnitMenu = false }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val unitText = when (config.speedUnit) {
                            1 -> stringResource(R.string.unit_sec)
                            2 -> stringResource(R.string.unit_min)
                            else -> stringResource(R.string.unit_ms)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactNumberInput(
                                value = config.speedValue,
                                onValueChange = { onConfigChange(config.copy(speedValue = it.coerceAtLeast(1))) },
                                width = 72
                            )
                            Box {
                                ChevronDropdownTrigger(text = unitText, onClick = { showUnitMenu = true })
                                OptionPopup(
                                    expanded = showUnitMenu,
                                    items = listOf(
                                        Triple(stringResource(R.string.unit_ms), config.speedUnit == 0) {
                                            onConfigChange(config.copy(speedUnit = 0))
                                            showUnitMenu = false
                                        },
                                        Triple(stringResource(R.string.unit_sec), config.speedUnit == 1) {
                                            onConfigChange(config.copy(speedUnit = 1))
                                            showUnitMenu = false
                                        },
                                        Triple(stringResource(R.string.unit_min), config.speedUnit == 2) {
                                            onConfigChange(config.copy(speedUnit = 2))
                                            showUnitMenu = false
                                        }
                                    ),
                                    onDismiss = { showUnitMenu = false }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.stop_condition),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val stopText = when (config.stopCondition) {
                            1 -> stringResource(R.string.stop_timer)
                            2 -> stringResource(R.string.stop_cycles)
                            else -> stringResource(R.string.stop_infinite)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (config.stopCondition != 0) {
                                CompactNumberInput(
                                    value = if (config.stopCondition == 1) config.timeSeconds else config.cycles,
                                    onValueChange = { next ->
                                        val safe = next.coerceAtLeast(1)
                                        onConfigChange(
                                            if (config.stopCondition == 1) config.copy(timeSeconds = safe)
                                            else config.copy(cycles = safe)
                                        )
                                    },
                                    width = 68
                                )
                            }
                            Box {
                                ChevronDropdownTrigger(text = stopText, onClick = { showStopMenu = true })
                                OptionPopup(
                                    expanded = showStopMenu,
                                    items = listOf(
                                        Triple(stringResource(R.string.stop_infinite), config.stopCondition == 0) {
                                            onConfigChange(config.copy(stopCondition = 0))
                                            showStopMenu = false
                                        },
                                        Triple(stringResource(R.string.stop_timer), config.stopCondition == 1) {
                                            onConfigChange(config.copy(stopCondition = 1))
                                            showStopMenu = false
                                        },
                                        Triple(stringResource(R.string.stop_cycles), config.stopCondition == 2) {
                                            onConfigChange(config.copy(stopCondition = 2))
                                            showStopMenu = false
                                        }
                                    ),
                                    onDismiss = { showStopMenu = false }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.preset),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable(onClick = onSavePreset),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = stringResource(R.string.save),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { activePreset?.let { onOpenRenamePreset(it.id, it.name) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.preset_rename),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box {
                                ChevronDropdownTrigger(
                                    text = activePreset?.name ?: stringResource(R.string.preset_default),
                                    onClick = { showPresetMenu = true }
                                )
                                val presetOptions = presets.map { item ->
                                    Triple(item.name, item.id == activePresetId) {
                                        onSelectPreset(item.id)
                                        showPresetMenu = false
                                    }
                                } + listOf(
                                    Triple("+ ${stringResource(R.string.preset_new)}", false) {
                                        showPresetMenu = false
                                        onOpenNewPreset()
                                    }
                                )
                                OptionPopup(
                                    expanded = showPresetMenu,
                                    items = presetOptions,
                                    onDismiss = { showPresetMenu = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChevronDropdownTrigger(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun OptionPopup(
    expanded: Boolean,
    items: List<Triple<String, Boolean, () -> Unit>>,
    onDismiss: () -> Unit
) {
    val visibleState = remember { MutableTransitionState(false) }
    visibleState.targetState = expanded
    if (!visibleState.currentState && !visibleState.targetState) return

    val offsetPx = with(LocalDensity.current) { IntOffset(0, 40.dp.roundToPx()) }

    Popup(
        alignment = Alignment.TopEnd,
        offset = offsetPx,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(140, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0f),
                    animationSpec = tween(160, easing = FastOutSlowInEasing)
                ),
            exit = fadeOut(tween(110)) +
                scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0f),
                    animationSpec = tween(110)
                )
        ) {
            Column(
                modifier = Modifier.width(176.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                items.forEachIndexed { idx, (label, selected, onClick) ->
                    val pos = when {
                        items.size == 1 -> PopupPos.SINGLE
                        idx == 0 -> PopupPos.TOP
                        idx == items.lastIndex -> PopupPos.BOTTOM
                        else -> PopupPos.MIDDLE
                    }
                    val shape = popupItemShape(pos)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable(onClick = onClick),
                        shape = shape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PresetNameDialog(
    title: String,
    initialName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.preset_name_hint)) }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) onSave(trimmed)
                }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CompactSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sliderInteractionSource = remember { MutableInteractionSource() }
    val sliderColors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
    )
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            interactionSource = sliderInteractionSource,
            colors = sliderColors,
            thumb = {
                SliderDefaults.Thumb(
                    interactionSource = sliderInteractionSource,
                    colors = sliderColors,
                    thumbSize = DpSize(4.dp, 18.dp)
                )
            },
            modifier = modifier
                .fillMaxWidth()
                .height(28.dp)
        )
    }
}

@Composable
internal fun HomeIconBadge(icon: ImageVector, highlighted: Boolean) {
    val bg = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun CompactNumberInput(
    value: Int,
    minValue: Int = 1,
    onValueChange: (Int) -> Unit,
    width: Int
) {
    val focusManager = LocalFocusManager.current
    var text by remember { mutableStateOf(value.toString()) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(value, isFocused) {
        if (!isFocused && text.toIntOrNull() != value) {
            text = value.toString()
        }
    }

    Surface(
        modifier = Modifier
            .width(width.dp)
            .height(34.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(6)
                    text = digits
                    digits.toIntOrNull()?.let { parsed ->
                        if (parsed >= minValue) onValueChange(parsed)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                textStyle = MaterialTheme.typography.labelLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        isFocused = focusState.isFocused
                        if (!focusState.isFocused) {
                            val clamped = (text.toIntOrNull() ?: value).coerceAtLeast(minValue)
                            text = clamped.toString()
                            if (clamped != value) onValueChange(clamped)
                        }
                    }
            )
        }
    }
}
