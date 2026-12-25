package com.alertslider.macro.ui.screens.picker

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.AppShortcutInfo
import com.alertslider.macro.model.InstalledAppInfo
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.ui.design.MacroColors
import com.alertslider.macro.ui.design.components.ScreenHeader
import com.alertslider.macro.ui.design.components.rememberAppIcon

@Composable
fun AppShortcutPickerScreen(
    shortcutsOnly: Boolean,
    fetchInstalledApps: suspend () -> List<InstalledAppInfo>,
    fetchShortcuts: suspend (String) -> List<AppShortcutInfo>,
    onActionSelected: (SliderAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val apps by produceState<List<InstalledAppInfo>?>(initialValue = null) { value = fetchInstalledApps() }
    var query by remember { mutableStateOf("") }
    var expandedPackage by remember { mutableStateOf<String?>(null) }

    val matches = remember(apps, query) {
        val text = query.trim()
        apps?.filter {
            it.label.contains(text, ignoreCase = true) || it.packageName.contains(text, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = if (shortcutsOnly) "Choose a shortcut" else "Choose an app", onBack = onBack)
        SearchField(query = query, onQueryChange = { query = it })

        if (matches == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MacroColors.textPrimary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
            ) {
                if (matches.isEmpty()) {
                    item { Hint("No apps found", Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) }
                }
                items(matches, key = { it.packageName }) { app ->
                    val expanded = shortcutsOnly && expandedPackage == app.packageName
                    AppRow(
                        app = app,
                        expanded = expanded.takeIf { shortcutsOnly },
                        onClick = {
                            if (shortcutsOnly) {
                                expandedPackage = app.packageName.takeUnless { expanded }
                            } else {
                                onActionSelected(SliderAction.LaunchApp(app.packageName, app.label))
                            }
                        },
                    )
                    if (expanded) {
                        ShortcutList(
                            packageName = app.packageName,
                            fetchShortcuts = fetchShortcuts,
                            onSelect = { shortcut ->
                                onActionSelected(
                                    SliderAction.LaunchShortcut(
                                        packageName = shortcut.packageName,
                                        shortcutId = shortcut.shortcutId,
                                        shortcutLabel = "${app.label}: ${shortcut.shortLabel}",
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search apps", color = MacroColors.textDim) },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MacroColors.textSecondary)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = MacroColors.textSecondary)
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MacroColors.card,
            unfocusedContainerColor = MacroColors.card,
            focusedBorderColor = MacroColors.controlSelected,
            unfocusedBorderColor = MacroColors.cardBorder,
            cursorColor = MacroColors.textPrimary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    )
}

/** [expanded] is null when the row picks the app itself, which hides the expand arrow. */
@Composable
private fun AppRow(app: InstalledAppInfo, expanded: Boolean?, onClick: () -> Unit) {
    val icon = rememberAppIcon(app.packageName)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(11.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(MacroColors.control, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = MacroColors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.titleSmall,
            color = MacroColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (expanded != null) {
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Hide shortcuts" else "Show shortcuts",
                tint = MacroColors.textDim,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ShortcutList(
    packageName: String,
    fetchShortcuts: suspend (String) -> List<AppShortcutInfo>,
    onSelect: (AppShortcutInfo) -> Unit,
) {
    val shortcuts by produceState<List<AppShortcutInfo>?>(initialValue = null, packageName) {
        value = fetchShortcuts(packageName)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 80.dp, end = 22.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val loaded = shortcuts
        when {
            loaded == null -> Hint("Loading shortcuts…")
            loaded.isEmpty() -> Hint("No shortcuts found. Check that Shizuku is running.")
            else -> loaded.forEach { shortcut ->
                Text(
                    text = shortcut.shortLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MacroColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MacroColors.card)
                        .clickable(role = Role.Button) { onSelect(shortcut) }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                )
            }
        }
    }
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MacroColors.textSecondary,
        modifier = modifier,
    )
}
