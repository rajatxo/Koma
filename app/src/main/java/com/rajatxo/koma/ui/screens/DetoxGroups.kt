package com.rajatxo.koma.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.rajatxo.koma.data.BlockerPrefs
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import com.rajatxo.koma.ui.theme.PoppinsFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Every launchable app on the phone, sorted by label, for feature app pickers. */
internal fun loadInstalledApps(context: Context): List<Pair<String, String>> = runCatching {
    val pm = context.packageManager
    val homePackage = pm.resolveActivity(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
        PackageManager.MATCH_DEFAULT_ONLY,
    )?.activityInfo?.packageName
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    pm.queryIntentActivities(launcherIntent, 0)
        .asSequence()
        .mapNotNull { it.activityInfo?.applicationInfo }
        .filter { it.packageName != context.packageName && it.packageName != homePackage }
        .distinctBy { it.packageName }
        .map { info ->
            val label = runCatching { pm.getApplicationLabel(info).toString() }
                .getOrDefault(info.packageName)
                .ifBlank { info.packageName }
            info.packageName to label
        }
        .sortedBy { it.second.lowercase() }
        .toList()
}.getOrDefault(emptyList())

private val DetoxIconCache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

internal fun loadIcon(pm: PackageManager, packageName: String): ImageBitmap? {
    DetoxIconCache[packageName]?.let { return it }
    return runCatching {
        val info = pm.getApplicationInfo(packageName, 0)
        val side = 144
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        pm.getApplicationIcon(info).apply { setBounds(0, 0, side, side) }
            .draw(android.graphics.Canvas(bitmap))
        bitmap.asImageBitmap().also { DetoxIconCache[packageName] = it }
    }.getOrNull()
}

@Composable
internal fun DetoxGroupsSection(width: Dp) {
    val context = LocalContext.current
    val blockedApps = remember { BlockerPrefs.blockedApps(context) }
    val blockedWebsites = remember { BlockerPrefs.blockedWebsites(context) }

    val cardWidth = width * 0.41f
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = width * 0.005f),
        contentPadding = PaddingValues(horizontal = width * 0.065f),
        horizontalArrangement = Arrangement.spacedBy(width * 0.026f),
    ) {
        item(key = "block_apps") {
            BlockAppsCard(cardWidth = cardWidth, blockedApps = blockedApps)
        }
        item(key = "block_websites") {
            BlockWebsiteCard(cardWidth = cardWidth, blockedWebsites = blockedWebsites)
        }
        item(key = "custom") {
            DetoxCustomGroupCard(cardWidth = cardWidth)
        }
    }
}

@Composable
internal fun ComingSoonOverlay(
    modifier: Modifier = Modifier,
    shape: Shape,
    iconSize: Dp,
    textSize: Dp,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Coming Soon",
                tint = KomaColors.Gold,
                modifier = Modifier.size(iconSize),
            )
            Spacer(Modifier.height(iconSize * 0.2f))
            Text(
                text = "Coming Soon",
                color = KomaColors.Gold,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { textSize.toSp() },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BlockAppsCard(cardWidth: Dp, blockedApps: Set<String>) {
    val packages = remember(blockedApps) { blockedApps.sorted() }
    BlockGroupCard(cardWidth = cardWidth, title = "Block apps") {
        CardPreviewGrid(cardWidth = cardWidth, extra = packages.size - 3) { slot ->
            AppIconSlot(packages.getOrNull(slot), iconSize(cardWidth))
        }
    }
}

@Composable
private fun BlockWebsiteCard(cardWidth: Dp, blockedWebsites: Set<String>) {
    val sites = remember(blockedWebsites) { blockedWebsites.sorted() }
    BlockGroupCard(cardWidth = cardWidth, title = "Block website") {
        CardPreviewGrid(cardWidth = cardWidth, extra = sites.size - 3) { slot ->
            WebsiteSlot(sites.getOrNull(slot), iconSize(cardWidth))
        }
    }
}

private fun iconSize(cardWidth: Dp): Dp = cardWidth * 0.315f * 0.93f

@Composable
private fun BlockGroupCard(
    cardWidth: Dp,
    title: String,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val titleSize = with(density) { (cardWidth * 0.092f).toSp() }
    val cardScale = 0.93f
    Column(
        modifier = Modifier.width(cardWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(cardScale)
                .aspectRatio(1.02f)
                .detoxCard()
                .glossyRim(DetoxCardShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(cardWidth * 0.10f * cardScale),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
            ComingSoonOverlay(
                modifier = Modifier.matchParentSize(),
                shape = DetoxCardShape,
                iconSize = cardWidth * 0.18f,
                textSize = cardWidth * 0.098f,
            )
        }
        Spacer(Modifier.height(cardWidth * 0.085f))
        Text(
            text = title,
            color = KomaColors.Cream,
            fontFamily = PoppinsFamily,
            fontSize = titleSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun CardPreviewGrid(
    cardWidth: Dp,
    extra: Int,
    slot: @Composable (Int) -> Unit,
) {
    val cardScale = 0.93f
    val gap = cardWidth * 0.085f * cardScale
    val size = iconSize(cardWidth)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            slot(0)
            slot(1)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            slot(2)
            if (extra > 0) OverflowSlot(extra, size) else EmptySlot(size)
        }
    }
}

@Composable
private fun AppIconSlot(packageName: String?, size: Dp) {
    if (packageName == null) {
        EmptySlot(size)
        return
    }
    val context = LocalContext.current
    val icon by produceState(
        initialValue = DetoxIconCache[packageName],
        key1 = packageName,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                loadIcon(context.packageManager, packageName)
            }
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = packageName,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun WebsiteSlot(host: String?, size: Dp) {
    if (host == null) {
        EmptySlot(size)
        return
    }
    val fontSize = with(LocalDensity.current) { (size * 0.38f).toSp() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = host.substringBefore('.').take(1).uppercase(),
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptySlot(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.05f)),
    )
}

@Composable
private fun OverflowSlot(extra: Int, size: Dp) {
    val fontSize = with(LocalDensity.current) { (size * 0.34f).toSp() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF2C2C2E)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "+$extra",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun DetoxCustomGroupCard(cardWidth: Dp) {
    val density = LocalDensity.current
    val titleSize = with(density) { (cardWidth * 0.092f).toSp() }
    Column(
        modifier = Modifier.width(cardWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .aspectRatio(1.02f)
                .detoxCard()
                .glossyRim(DetoxCardShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Create group block",
                    color = KomaColors.Cream,
                    fontFamily = CalSansFamily,
                    fontSize = with(density) { (cardWidth * 0.084f).toSp() },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(cardWidth * 0.09f))
                Box(
                    modifier = Modifier
                        .size(cardWidth * 0.26f)
                        .clip(CircleShape)
                        .background(Color(0xFF2A2A2D)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(cardWidth * 0.12f)) {
                        val stroke = size.minDimension * 0.11f
                        val color = KomaColors.Cream
                        drawLine(
                            color,
                            androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.12f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.88f),
                            stroke,
                            StrokeCap.Round,
                        )
                        drawLine(
                            color,
                            androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.5f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.88f, size.height * 0.5f),
                            stroke,
                            StrokeCap.Round,
                        )
                    }
                }
            }
            ComingSoonOverlay(
                modifier = Modifier.matchParentSize(),
                shape = DetoxCardShape,
                iconSize = cardWidth * 0.18f,
                textSize = cardWidth * 0.098f,
            )
        }
        Spacer(Modifier.height(cardWidth * 0.085f))
        Text(
            text = "Custom blocking",
            color = KomaColors.Cream,
            fontFamily = PoppinsFamily,
            fontSize = titleSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
