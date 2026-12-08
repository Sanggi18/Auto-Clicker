package com.srautoclick.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.srautoclick.R
import com.srautoclick.root.ModeSwitch
import com.srautoclick.settings.DispatchMode
import com.srautoclick.settings.SettingsStore
import com.srautoclick.settings.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ItemPosition { TOP, MIDDLE, BOTTOM, SINGLE }

private fun groupItemShape(
    position: ItemPosition,
    cornerRadius: Dp = 20.dp,
    innerRadius: Dp = 4.dp
): RoundedCornerShape = when (position) {
    ItemPosition.SINGLE -> RoundedCornerShape(cornerRadius)
    ItemPosition.TOP -> RoundedCornerShape(cornerRadius, cornerRadius, innerRadius, innerRadius)
    ItemPosition.MIDDLE -> RoundedCornerShape(innerRadius)
    ItemPosition.BOTTOM -> RoundedCornerShape(innerRadius, innerRadius, cornerRadius, cornerRadius)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsStore: SettingsStore,
    accessibilityReady: Boolean,
    overlayReady: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onStopActiveOverlay: () -> Unit,
    onLanguageChanged: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var themeExpanded by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var rootAvailable by remember { mutableStateOf<Boolean?>(null) }
    var switchingRoot by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        rootAvailable = withContext(Dispatchers.IO) { ModeSwitch.isRootAvailable() }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (themeExpanded) 180f else 0f,
        label = "themeChevron"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FlatGroupCard(
                    shape = groupItemShape(ItemPosition.TOP),
                    onClick = {
                        if (settings.dispatchMode != DispatchMode.ACCESSIBILITY) {
                            onStopActiveOverlay()
                            settingsStore.setDispatchMode(DispatchMode.ACCESSIBILITY)
                        } else if (!accessibilityReady) {
                            onRequestAccessibility()
                        }
                    }
                ) {
                    ModeSelectionRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = stringResource(R.string.mode_accessibility),
                        subtitle = stringResource(R.string.mode_accessibility_sub),
                        selected = settings.dispatchMode == DispatchMode.ACCESSIBILITY
                    )
                }

                FlatGroupCard(
                    shape = groupItemShape(ItemPosition.MIDDLE),
                    onClick = {
                        if (settings.dispatchMode == DispatchMode.ROOT || switchingRoot) return@FlatGroupCard
                        switchingRoot = true
                        scope.launch {
                            val rootOk = withContext(Dispatchers.IO) { ModeSwitch.isRootAvailable() }
                            rootAvailable = rootOk
                            if (!rootOk) {
                                switchingRoot = false
                                Toast.makeText(context, context.getString(R.string.root_unavailable), Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            val overlayOk = withContext(Dispatchers.IO) { ModeSwitch.grantOverlayWithRoot(context) }
                            switchingRoot = false
                            onRefreshPermissions()
                            if (overlayOk) {
                                onStopActiveOverlay()
                                settingsStore.setDispatchMode(DispatchMode.ROOT)
                            } else {
                                Toast.makeText(context, context.getString(R.string.overlay_permission_needed), Toast.LENGTH_SHORT).show()
                                onRequestOverlayPermission()
                            }
                        }
                    }
                ) {
                    ModeSelectionRow(
                        icon = Icons.Rounded.Security,
                        title = stringResource(R.string.mode_root),
                        subtitle = stringResource(R.string.mode_root_sub),
                        selected = settings.dispatchMode == DispatchMode.ROOT
                    )
                }

                Surface(
                    shape = groupItemShape(ItemPosition.BOTTOM),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isRootMode = settings.dispatchMode == DispatchMode.ROOT
                        StatusChip(
                            label = stringResource(R.string.status_accessibility),
                            valueText = stringResource(
                                when {
                                    isRootMode -> R.string.status_disabled
                                    accessibilityReady -> R.string.status_ready
                                    else -> R.string.status_inactive
                                }
                            ),
                            ok = !isRootMode && accessibilityReady,
                            enabled = !isRootMode,
                            onClick = { if (!isRootMode) onRequestAccessibility() },
                            modifier = Modifier.weight(1f)
                        )
                        StatusChip(
                            label = stringResource(R.string.status_overlay),
                            valueText = stringResource(if (overlayReady) R.string.status_ready else R.string.status_inactive),
                            ok = overlayReady,
                            enabled = true,
                            onClick = onRequestOverlayPermission,
                            modifier = Modifier.weight(1f)
                        )
                        StatusChip(
                            label = stringResource(R.string.status_root),
                            valueText = stringResource(if (rootAvailable == true) R.string.status_ready else R.string.status_inactive),
                            ok = rootAvailable == true,
                            enabled = true,
                            onClick = {
                                scope.launch {
                                    rootAvailable = withContext(Dispatchers.IO) { ModeSwitch.isRootAvailable() }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FlatGroupCard(
                    shape = groupItemShape(if (themeExpanded) ItemPosition.TOP else ItemPosition.SINGLE),
                    onClick = { themeExpanded = !themeExpanded }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingIconBadge(icon = Icons.Rounded.Palette, highlighted = themeExpanded)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.theme),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = themeDisplayName(settings.themeMode),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.rotate(chevronRotation)
                        )
                    }
                }

                AnimatedVisibility(visible = themeExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf(
                            Triple(ThemeMode.SYSTEM, R.string.follow_system, Icons.Rounded.BrightnessAuto),
                            Triple(ThemeMode.LIGHT, R.string.light_mode, Icons.Rounded.LightMode),
                            Triple(ThemeMode.DARK, R.string.dark_mode, Icons.Rounded.DarkMode),
                            Triple(ThemeMode.AMOLED, R.string.amoled_mode, Icons.Rounded.Contrast)
                        ).forEachIndexed { idx, (mode, labelRes, icon) ->
                            val pos = if (idx == 3) ItemPosition.BOTTOM else ItemPosition.MIDDLE
                            val selected = settings.themeMode == mode
                            SelectableGroupRow(
                                position = pos,
                                label = stringResource(labelRes),
                                selected = selected,
                                icon = icon,
                                onClick = {
                                    settingsStore.setThemeMode(mode)
                                    themeExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            FlatGroupCard(
                shape = groupItemShape(ItemPosition.SINGLE),
                onClick = { showLanguageDialog = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingIconBadge(icon = Icons.Rounded.Language)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.language),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = languageDisplayName(settings.languageCode),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguageDialog(
            current = settings.languageCode,
            onSelect = { code ->
                val changed = code != settings.languageCode
                settingsStore.setLanguage(code)
                showLanguageDialog = false
                if (changed) onLanguageChanged()
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun ModeSelectionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIconBadge(icon = icon, highlighted = selected)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusChip(
    label: String,
    valueText: String,
    ok: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)
        ok -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        ok -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun FlatGroupCard(
    shape: RoundedCornerShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        content()
    }
}

@Composable
private fun SettingIconBadge(
    icon: ImageVector,
    highlighted: Boolean = false
) {
    val bg = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val tint = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SelectableGroupRow(
    position: ItemPosition,
    label: String,
    selected: Boolean,
    icon: ImageVector? = null,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    },
    onClick: () -> Unit
) {
    FlatGroupCard(
        shape = groupItemShape(position, cornerRadius = cornerRadius),
        containerColor = containerColor,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageDialog(
    current: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.language),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(
                    Triple(ItemPosition.TOP, stringResource(R.string.follow_system_language), null),
                    Triple(ItemPosition.MIDDLE, stringResource(R.string.indonesian), "in"),
                    Triple(ItemPosition.BOTTOM, stringResource(R.string.english), "en")
                ).forEach { (pos, label, code) ->
                    val selected = current == code
                    SelectableGroupRow(
                        position = pos,
                        label = label,
                        selected = selected,
                        onClick = { onSelect(code) },
                        cornerRadius = 16.dp,
                        containerColor = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    )
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun themeDisplayName(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.follow_system)
    ThemeMode.LIGHT -> stringResource(R.string.light_mode)
    ThemeMode.DARK -> stringResource(R.string.dark_mode)
    ThemeMode.AMOLED -> stringResource(R.string.amoled_mode)
}

@Composable
private fun languageDisplayName(code: String?): String = when (code) {
    "in" -> stringResource(R.string.indonesian)
    "en" -> stringResource(R.string.english)
    else -> stringResource(R.string.follow_system_language)
}
