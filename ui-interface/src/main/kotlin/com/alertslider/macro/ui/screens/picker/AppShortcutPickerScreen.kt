package com.alertslider.macro.ui.screens.picker

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.AppShortcutInfo
import com.alertslider.macro.model.InstalledAppInfo
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.ui.design.IosDivider
import com.alertslider.macro.ui.design.IosElevated
import com.alertslider.macro.ui.design.IosLabelPrimary
import com.alertslider.macro.ui.design.IosLabelSecondary
import com.alertslider.macro.ui.design.IosLabelTertiary
import com.alertslider.macro.ui.design.IosSurface
import com.alertslider.macro.ui.design.OledBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShortcutPickerScreen(
    shortcutsOnly: Boolean,
    fetchInstalledApps: suspend () -> List<InstalledAppInfo>,
    fetchShortcuts: suspend (String) -> List<AppShortcutInfo>,
    onActionSelected: (SliderAction) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    var expandedPackage by remember { mutableStateOf<String?>(null) }
    var shortcutsForExpanded by remember { mutableStateOf<List<AppShortcutInfo>>(emptyList()) }
    var isLoadingShortcuts by remember { mutableStateOf(false) }

    val iconCache = remember { mutableStateMapOf<String, ImageBitmap?>() }

    LaunchedEffect(Unit) {
        isLoadingApps = true
        apps = fetchInstalledApps()
        isLoadingApps = false
    }

    val filteredApps = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = OledBlack,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OledBlack),
                title = {
                    Column {
                        Text(
                            text = if (shortcutsOnly) "Pick Shortcut" else "Pick App",
                            style = MaterialTheme.typography.titleMedium,
                            color = IosLabelPrimary,
                        )
                        Text(
                            text = if (shortcutsOnly) {
                                "Tap an app to view shortcuts"
                            } else {
                                "${filteredApps.size} installed apps"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IosLabelSecondary,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = IosLabelPrimary,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search", color = IosLabelSecondary) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = IosLabelSecondary)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = IosLabelSecondary,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = IosSurface,
                    unfocusedContainerColor = IosSurface,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = IosLabelPrimary,
                    unfocusedTextColor = IosLabelPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            if (isLoadingApps) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IosLabelPrimary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                        val isExpanded = expandedPackage == app.packageName
                        val cachedIcon = iconCache[app.packageName]

                        LaunchedEffect(app.packageName) {
                            if (!iconCache.containsKey(app.packageName)) {
                                iconCache[app.packageName] = withContext(Dispatchers.IO) {
                                    loadAppIconBitmap(context, app.packageName)
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!shortcutsOnly) {
                                        onActionSelected(
                                            SliderAction.LaunchApp(
                                                packageName = app.packageName,
                                                appLabel = app.label,
                                            ),
                                        )
                                    } else {
                                        if (isExpanded) {
                                            expandedPackage = null
                                        } else {
                                            expandedPackage = app.packageName
                                            isLoadingShortcuts = true
                                            scope.launch {
                                                shortcutsForExpanded = fetchShortcuts(app.packageName)
                                                isLoadingShortcuts = false
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (cachedIcon != null) {
                                    Image(
                                        bitmap = cachedIcon,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(9.dp)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(IosSurface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Apps,
                                            contentDescription = null,
                                            tint = IosLabelSecondary,
                                        )
                                    }
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IosLabelPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IosLabelSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Icon(
                                    imageVector = if (shortcutsOnly && isExpanded) {
                                        Icons.Rounded.ExpandMore
                                    } else {
                                        Icons.Rounded.ChevronRight
                                    },
                                    contentDescription = null,
                                    tint = IosLabelTertiary,
                                )
                            }

                            if (shortcutsOnly && isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 50.dp, top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (isLoadingShortcuts) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = IosLabelPrimary,
                                        )
                                    } else if (shortcutsForExpanded.isEmpty()) {
                                        Text(
                                            text = "No exposed shortcuts found (ensure Shizuku is ready).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IosLabelSecondary,
                                        )
                                    } else {
                                        shortcutsForExpanded.forEach { sc ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = IosElevated,
                                                onClick = {
                                                    onActionSelected(
                                                        SliderAction.LaunchShortcut(
                                                            packageName = sc.packageName,
                                                            shortcutId = sc.shortcutId,
                                                            shortcutLabel = "${app.label}: ${sc.shortLabel}",
                                                        ),
                                                    )
                                                },
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Bolt,
                                                        contentDescription = null,
                                                        tint = IosLabelPrimary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Column {
                                                        Text(
                                                            text = sc.shortLabel,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Medium,
                                                            color = IosLabelPrimary,
                                                        )
                                                        if (sc.longLabel.isNotBlank() && sc.longLabel != sc.shortLabel) {
                                                            Text(
                                                                text = sc.longLabel,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = IosLabelSecondary,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (index < filteredApps.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 66.dp),
                                thickness = 0.5.dp,
                                color = IosDivider,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun loadAppIconBitmap(
    context: android.content.Context,
    packageName: String,
): ImageBitmap? = runCatching {
    val drawable = context.packageManager.getApplicationIcon(packageName)
    val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
        drawable.bitmap
    } else {
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bmp ->
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
        }
    }
    bitmap.asImageBitmap()
}.getOrNull()
