package com.rajatxo.koma.ui.screens

import android.app.usage.UsageStatsManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rajatxo.koma.R
import com.rajatxo.koma.data.BlockerPrefs
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import com.rajatxo.koma.ui.theme.PoppinsFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class BlockPickerMode { Apps, Websites }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun BlockPickerDialog(
    mode: BlockPickerMode,
    blockedApps: Set<String>,
    blockedWebsites: Set<String>,
    onAppsChange: (Set<String>) -> Unit,
    onWebsitesChange: (Set<String>) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var showAllApps by remember { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var mostUsedApps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    LaunchedEffect(mode) {
        if (mode == BlockPickerMode.Apps && installedApps == null) {
            val result = withContext(Dispatchers.IO) {
                val apps = loadInstalledApps(context)
                apps to loadMostUsedApps(context, apps)
            }
            installedApps = result.first
            mostUsedApps = result.second
        }
    }

    Dialog(
        onDismissRequest = {
            if (showAllApps) showAllApps = false else onClose()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(KomaColors.Canvas),
        ) {
            val h = maxHeight
            val w = komaDesignWidth(maxWidth, h)
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + h * 0.012f
            val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                h * 0.012f
            when {
                mode == BlockPickerMode.Websites -> WebsitePicker(
                    w = w,
                    h = h,
                    top = top,
                    bottom = bottom,
                    blockedWebsites = blockedWebsites,
                    onWebsitesChange = onWebsitesChange,
                    onBack = onClose,
                )
                showAllApps -> AllAppsPicker(
                    w = w,
                    h = h,
                    top = top,
                    bottom = bottom,
                    apps = installedApps,
                    blockedApps = blockedApps,
                    onAppsChange = onAppsChange,
                    onBack = { showAllApps = false },
                )
                else -> AppsPickerHome(
                    w = w,
                    h = h,
                    top = top,
                    bottom = bottom,
                    mostUsedApps = mostUsedApps,
                    loading = installedApps == null,
                    blockedApps = blockedApps,
                    onAppsChange = onAppsChange,
                    onBack = onClose,
                    onSelectApps = { showAllApps = true },
                )
            }
        }
    }
}

@Composable
private fun AppsPickerHome(
    w: Dp,
    h: Dp,
    top: Dp,
    bottom: Dp,
    mostUsedApps: List<Pair<String, String>>,
    loading: Boolean,
    blockedApps: Set<String>,
    onAppsChange: (Set<String>) -> Unit,
    onBack: () -> Unit,
    onSelectApps: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = w * 0.065f, end = w * 0.065f, top = top, bottom = bottom),
    ) {
        PickerHeader(
            w = w,
            title = "Block apps",
            subtitle = "Tap an app to block it when opened",
            onBack = onBack,
        )
        Spacer(Modifier.height(h * 0.032f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Most used apps",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (w * 0.05f).toSp() },
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (blockedApps.isNotEmpty()) {
                Text(
                    text = "${blockedApps.size} blocked",
                    color = KomaColors.Muted,
                    fontFamily = PoppinsFamily,
                    fontSize = with(LocalDensity.current) { (w * 0.036f).toSp() },
                )
            }
        }
        Spacer(Modifier.height(h * 0.018f))
        if (mostUsedApps.isEmpty()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (loading) "Loading apps…" else "No apps found",
                    color = KomaColors.Muted,
                    fontFamily = PoppinsFamily,
                    fontSize = with(LocalDensity.current) { (w * 0.04f).toSp() },
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(w * 0.02f),
                verticalArrangement = Arrangement.spacedBy(h * 0.022f),
            ) {
                gridItems(mostUsedApps, key = { it.first }) { (pkg, label) ->
                    PickerAppTile(
                        w = w,
                        pkg = pkg,
                        label = label,
                        selected = pkg in blockedApps,
                    ) {
                        val next = if (pkg in blockedApps) blockedApps - pkg else blockedApps + pkg
                        onAppsChange(next)
                    }
                }
            }
        }
        Spacer(Modifier.height(h * 0.02f))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(w * 0.045f))
                .background(KomaColors.Card)
                .clickable(role = Role.Button, onClick = onSelectApps)
                .padding(horizontal = w * 0.045f, vertical = h * 0.018f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(w * 0.10f)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = KomaColors.Cream,
                    modifier = Modifier.size(w * 0.055f),
                )
            }
            Spacer(Modifier.width(w * 0.035f))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Select app",
                    color = KomaColors.Cream,
                    fontFamily = CalSansFamily,
                    fontSize = with(LocalDensity.current) { (w * 0.045f).toSp() },
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Choose from all installed apps",
                    color = KomaColors.Muted,
                    fontFamily = PoppinsFamily,
                    fontSize = with(LocalDensity.current) { (w * 0.032f).toSp() },
                )
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = KomaColors.Muted,
                modifier = Modifier.size(w * 0.065f),
            )
        }
    }
}

@Composable
private fun PickerAppTile(
    w: Dp,
    pkg: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val iconSize = w * 0.16f
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(w * 0.035f))
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(vertical = w * 0.012f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(iconSize)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(
                        width = if (selected) w * 0.008f else 0.dp,
                        color = if (selected) KomaColors.Cream else Color.Transparent,
                        shape = CircleShape,
                    )
                    .padding(w * 0.014f),
                contentAlignment = Alignment.Center,
            ) {
                AppBitmap(pkg = pkg, label = label, modifier = Modifier.fillMaxSize())
            }
            if (selected) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(w * 0.058f)
                        .clip(CircleShape)
                        .background(KomaColors.Sage),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = KomaColors.Ink,
                        modifier = Modifier.size(w * 0.038f),
                    )
                }
            }
        }
        Spacer(Modifier.height(w * 0.014f))
        Text(
            text = label,
            color = if (selected) KomaColors.Cream else KomaColors.Muted,
            fontFamily = PoppinsFamily,
            fontSize = with(LocalDensity.current) { (w * 0.03f).toSp() },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AllAppsPicker(
    w: Dp,
    h: Dp,
    top: Dp,
    bottom: Dp,
    apps: List<Pair<String, String>>?,
    blockedApps: Set<String>,
    onAppsChange: (Set<String>) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val trimmed = query.trim()
        val list = apps.orEmpty()
        if (trimmed.isEmpty()) {
            list
        } else {
            list.filter {
                it.second.contains(trimmed, ignoreCase = true) ||
                    it.first.contains(trimmed, ignoreCase = true)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = w * 0.065f, end = w * 0.065f, top = top, bottom = bottom),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = "Back",
                tint = KomaColors.Cream,
                modifier = Modifier
                    .size(w * 0.088f)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onBack),
            )
            Spacer(Modifier.width(w * 0.025f))
            Text(
                text = "Select apps",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (w * 0.075f).toSp() },
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (blockedApps.isNotEmpty()) {
                Text(
                    text = "${blockedApps.size} selected",
                    color = KomaColors.Muted,
                    fontFamily = PoppinsFamily,
                    fontSize = with(LocalDensity.current) { (w * 0.035f).toSp() },
                )
            }
        }
        Spacer(Modifier.height(h * 0.024f))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(w * 0.04f))
                .background(KomaColors.Card)
                .padding(horizontal = w * 0.04f, vertical = h * 0.014f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = KomaColors.Muted,
                modifier = Modifier.size(w * 0.055f),
            )
            Spacer(Modifier.width(w * 0.03f))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search apps",
                        color = KomaColors.Muted,
                        fontFamily = PoppinsFamily,
                        fontSize = with(LocalDensity.current) { (w * 0.04f).toSp() },
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = KomaColors.Cream,
                        fontFamily = PoppinsFamily,
                        fontSize = with(LocalDensity.current) { (w * 0.04f).toSp() },
                    ),
                    cursorBrush = SolidColor(KomaColors.Cream),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear search",
                    tint = KomaColors.Muted,
                    modifier = Modifier
                        .size(w * 0.05f)
                        .clickable { query = "" },
                )
            }
        }
        Spacer(Modifier.height(h * 0.018f))
        if (apps == null) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Loading apps…",
                    color = KomaColors.Muted,
                    fontFamily = PoppinsFamily,
                    fontSize = with(LocalDensity.current) { (w * 0.04f).toSp() },
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(h * 0.01f),
            ) {
                items(filtered, key = { it.first }) { (pkg, label) ->
                    val selected = pkg in blockedApps
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(w * 0.04f))
                            .background(
                                if (selected) Color.White.copy(alpha = 0.10f) else KomaColors.Card,
                            )
                            .clickable(role = Role.Checkbox) {
                                val next = if (selected) blockedApps - pkg else blockedApps + pkg
                                onAppsChange(next)
                            }
                            .padding(horizontal = w * 0.035f, vertical = h * 0.014f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(w * 0.105f)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(w * 0.01f),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppBitmap(
                                pkg = pkg,
                                label = label,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.width(w * 0.035f))
                        Text(
                            text = label,
                            color = KomaColors.Cream,
                            fontFamily = PoppinsFamily,
                            fontSize = with(LocalDensity.current) { (w * 0.041f).toSp() },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            Modifier
                                .size(w * 0.07f)
                                .clip(CircleShape)
                                .background(
                                    if (selected) KomaColors.Cream
                                    else Color.White.copy(alpha = 0.10f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = KomaColors.Ink,
                                    modifier = Modifier.size(w * 0.045f),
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
private fun WebsitePicker(
    w: Dp,
    h: Dp,
    top: Dp,
    bottom: Dp,
    blockedWebsites: Set<String>,
    onWebsitesChange: (Set<String>) -> Unit,
    onBack: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val sites = remember(blockedWebsites) { blockedWebsites.sorted() }

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = w * 0.065f, end = w * 0.065f, top = top, bottom = bottom),
    ) {
        PickerHeader(
            w = w,
            title = "Block website",
            subtitle = "Blocks typed or opened links in browsers",
            onBack = onBack,
        )
        Spacer(Modifier.height(h * 0.032f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Blocked websites",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (w * 0.05f).toSp() },
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (sites.isNotEmpty()) {
                Text(
                    text = "${sites.size} blocked",
                    color = KomaColors.Muted,
                    fontFamily = PoppinsFamily,
                    fontSize = with(LocalDensity.current) { (w * 0.036f).toSp() },
                )
            }
        }
        Spacer(Modifier.height(h * 0.018f))
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (sites.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No websites blocked yet",
                        color = KomaColors.Muted,
                        fontFamily = PoppinsFamily,
                        fontSize = with(LocalDensity.current) { (w * 0.04f).toSp() },
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(h * 0.01f),
                ) {
                    items(sites, key = { it }) { host ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(w * 0.04f))
                                .background(KomaColors.Card)
                                .padding(horizontal = w * 0.035f, vertical = h * 0.014f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(w * 0.09f)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = host.substringBefore('.').take(1).uppercase(),
                                    color = KomaColors.Cream,
                                    fontFamily = CalSansFamily,
                                    fontSize = with(LocalDensity.current) {
                                        (w * 0.04f).toSp()
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(Modifier.width(w * 0.035f))
                            Text(
                                text = host,
                                color = KomaColors.Cream,
                                fontFamily = PoppinsFamily,
                                fontSize = with(LocalDensity.current) { (w * 0.041f).toSp() },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove $host",
                                tint = KomaColors.Muted,
                                modifier = Modifier
                                    .size(w * 0.06f)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        onWebsitesChange(blockedWebsites - host)
                                    },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(h * 0.02f))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(w * 0.045f))
                .background(KomaColors.Card)
                .padding(start = w * 0.045f, end = w * 0.022f, top = h * 0.014f, bottom = h * 0.014f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (input.isEmpty()) {
                    Text(
                        text = "Add website (e.g. reddit.com)",
                        color = KomaColors.Muted,
                        fontFamily = PoppinsFamily,
                        fontSize = with(LocalDensity.current) { (w * 0.037f).toSp() },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        error = null
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = KomaColors.Cream,
                        fontFamily = PoppinsFamily,
                        fontSize = with(LocalDensity.current) { (w * 0.04f).toSp() },
                    ),
                    cursorBrush = SolidColor(KomaColors.Cream),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(w * 0.025f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(w * 0.03f))
                    .background(Color.White)
                    .clickable(role = Role.Button) {
                        val host = BlockerPrefs.normalizeWebsite(input)
                        if (host == null) {
                            error = "Enter a valid website address"
                        } else {
                            onWebsitesChange(blockedWebsites + host)
                            input = ""
                            error = null
                        }
                    }
                    .padding(horizontal = w * 0.04f, vertical = h * 0.012f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Add",
                    color = Color.Black,
                    fontFamily = PoppinsFamily,
                    fontSize = with(LocalDensity.current) { (w * 0.037f).toSp() },
                )
            }
        }
        if (error != null) {
            Spacer(Modifier.height(h * 0.01f))
            Text(
                text = error.orEmpty(),
                color = Color(0xFFFF8A80),
                fontFamily = PoppinsFamily,
                fontSize = with(LocalDensity.current) { (w * 0.035f).toSp() },
            )
        }
    }
}

@Composable
private fun PickerHeader(
    w: Dp,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = "Back",
            tint = KomaColors.Cream,
            modifier = Modifier
                .size(w * 0.088f)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack),
        )
        Spacer(Modifier.width(w * 0.025f))
        Column {
            Text(
                text = title,
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (w * 0.075f).toSp() },
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                color = KomaColors.Muted,
                fontFamily = PoppinsFamily,
                fontSize = with(LocalDensity.current) { (w * 0.033f).toSp() },
            )
        }
    }
}

@Composable
private fun AppBitmap(pkg: String, label: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = pkg) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { loadIcon(context.packageManager, pkg) }
        }
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            modifier = modifier.clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.08f)))
    }
}

private fun loadMostUsedApps(
    context: Context,
    installed: List<Pair<String, String>>,
): List<Pair<String, String>> {
    if (installed.isEmpty()) return emptyList()
    val byPackage = installed.toMap()
    val now = System.currentTimeMillis()
    val stats = runCatching {
        context.getSystemService(UsageStatsManager::class.java)
            ?.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                now - 24L * 60 * 60 * 1000,
                now,
            )
    }.getOrNull().orEmpty()
    val ranked = stats.asSequence()
        .filter { it.packageName in byPackage && it.totalTimeInForeground > 0L }
        .groupBy { it.packageName }
        .mapValues { (_, entries) -> entries.sumOf { it.totalTimeInForeground } }
        .entries
        .sortedByDescending { it.value }
        .map { it.key to byPackage.getValue(it.key) }
        .take(8)
        .toList()
    if (ranked.isNotEmpty()) return ranked
    val popular = listOf(
        "com.instagram.android", "com.facebook.katana", "com.google.android.youtube",
        "com.whatsapp", "com.snapchat.android", "com.twitter.android",
        "com.zhiliaoapp.musically", "com.android.chrome", "org.telegram.messenger",
    ).mapNotNull { pkg -> byPackage[pkg]?.let { pkg to it } }
    return (popular + installed).distinctBy { it.first }.take(8)
}
