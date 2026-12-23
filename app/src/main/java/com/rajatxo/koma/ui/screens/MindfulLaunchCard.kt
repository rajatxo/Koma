package com.rajatxo.koma.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.PoppinsFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** One card's look. Order below matches the icon / option order (0..6). */
private class BlockerSkin(
    val title: String,
    val subtitle: String,
    val art: Int,
    val artX: Float,
    val artY: Float,
    val artW: Float,
    val artH: Float,
    val ink: Color,
    val sub: Color,
    val accent: Color,
    val light: Boolean,
    /** 12 x 5 colour mesh sampled from the reference design. */
    val mesh: String,
)

private val BlockerSkins = listOf(
    BlockerSkin(
        title = "Mindful\nLaunch",
        subtitle = "Think before\nyou open",
        art = R.drawable.blocker_art_mindful,
        artX = 0.603f, artY = 0.07f, artW = 0.351f, artH = 0.869f,
        ink = Color(0xFFFFFFFF),
        sub = Color(0xFFA9C4C0),
        accent = Color(0xFF3FA374),
        light = false,
        mesh =
            "315751 2C4E48 213E39 162E2A 122723 112621 132C25 193C2E 1E4A37 23573F 255E45 27644C " +
            "31554F 22403B 172E29 112521 10251F 112922 143227 1A4030 214C38 26553F 275943 265C48 " +
            "2A4B45 1A322D 11221F 0F231E 122B23 15352A 173D2F 1D4A36 23513A 26503B 274E3C 234F40 " +
            "223F39 142824 0F1F1B 112721 18392D 214E3C 275E46 2D694A 26583B 1F412D 1E372A 1D3D32 " +
            "172D29 0F1F1C 0F221D 143127 1F4B3A 347257 4E9D74 4EA06E 265D38 0E2614 09170F 113829 ",
    ),
    BlockerSkin(
        title = "Porn\nBlocker",
        subtitle = "Shield yourself\nfrom adult content",
        art = R.drawable.blocker_art_porn,
        artX = 0.687f, artY = 0.065f, artW = 0.269f, artH = 0.902f,
        ink = Color(0xFFFFFFFF),
        sub = Color(0xFFFFD9C7),
        accent = Color(0xFFE8551A),
        light = false,
        mesh =
            "FE8D40 F87E33 EC6B27 D7581D CA4D18 C64C18 CA4F19 DC5F23 F37B36 FF8E42 FF994A FE9F51 " +
            "FD8C42 F1752E DD5D1F C94C16 BF4412 C14513 CC4E18 E66929 FD893F FF9647 FF9949 FF984A " +
            "F68340 E16729 C74F1A BA4212 BA4010 C34512 D5551B F17731 FF9344 FF9647 FD9043 FC893E " +
            "E5733A C55623 AE4216 AD3D11 BA4313 CE521A E56926 FB893B FF9544 F48A3F E77B36 E26E2E " +
            "CA5C2D A74119 993611 A33A11 BE4A18 DE6526 F88336 FF943F FA893A E2742F C25A24 A94319 ",
    ),
    BlockerSkin(
        title = "Social Media\nBlocker",
        subtitle = "Less scrolling,\nmore living",
        art = R.drawable.blocker_art_social,
        artX = 0.636f, artY = 0.032f, artW = 0.328f, artH = 0.968f,
        ink = Color(0xFFFFFFFF),
        sub = Color(0xFFCDBBF0),
        accent = Color(0xFF9B5DE5),
        light = false,
        mesh =
            "995ADD 7D44C1 5F309E 4A257E 40216D 40216B 472477 5A2E96 743FB7 8F56D1 AB74E6 C594F5 " +
            "8C52CF 6736A5 4D2680 3E1F69 381C5F 3B1D62 442271 592D92 7642B9 9158D4 A972E4 C08DF0 " +
            "7C45BE 572D8E 42216E 381C5F 381B5E 3F1E6A 4E2681 6838A8 814AC5 9159D3 A16ADE B580EA " +
            "6A38A8 4D287D 3C1F63 371C5D 3E1E67 4C267E 62349F 804AC2 8C55CF 8C56CD 8E59CC 9D65D9 " +
            "53298A 40206A 371D5B 3A1D5F 472375 5F3198 7E48BF 9A60DA 975FD6 8451C2 7141AE 723FB2 ",
    ),
    BlockerSkin(
        title = "Notification\nBlocker",
        subtitle = "Silence the\nnoise",
        art = R.drawable.blocker_art_notif,
        artX = 0.668f, artY = 0.04f, artW = 0.259f, artH = 0.884f,
        ink = Color(0xFF0B0F0D),
        sub = Color(0xFF12251D),
        accent = Color(0xFF1F6B4C),
        light = true,
        mesh =
            "BAE1CB B2DDC5 A7D7BE 99D0B4 82C5A5 65B190 4C9B7E 4E9B7E 5CA888 56A382 4E9C7E 61AF90 " +
            "B5DEC7 A4D6BA 99D0B3 8AC8A8 77BC9B 5EA989 479577 449274 4D997A 489174 458E73 56A285 " +
            "A2D5BA 8DC9A9 83C4A2 7ABE9B 6DB593 5CA887 4A9979 429071 428B6D 3B7E64 36765F 3D8169 " +
            "84C4A3 73B694 6BB38E 6CB490 6AB48F 62AE8B 55A482 489777 3E8366 306B53 265D49 28624E " +
            "63AA86 549D79 56A17B 63AE87 6BB690 6DBA93 6ABA93 62B38C 499470 276046 154231 225C48 ",
    ),
    BlockerSkin(
        title = "General\nBlocker",
        subtitle = "Lock down\nyour phone",
        art = R.drawable.blocker_art_general,
        artX = 0.671f, artY = 0.044f, artW = 0.256f, artH = 0.956f,
        ink = Color(0xFFFFFFFF),
        sub = Color(0xFFB7BCD0),
        accent = Color(0xFFE0814A),
        light = false,
        mesh =
            "5C5A68 4D4A57 3F3D48 33313B 2C2B34 292830 26252D 2E2D35 413C46 47404A 413B45 383641 " +
            "595664 413F4A 2F2E37 23232A 1D1D23 1A1B20 1D1D23 302D35 4A424B 504650 49414B 3E3A44 " +
            "4F4C59 35343D 23232A 1A1A1F 15161B 15161B 1D1D23 35313A 4F454F 544953 4D444E 3F3A44 " +
            "43414D 2C2B33 1D1C22 16161A 15151A 1A1A20 28262E 403B45 514852 524852 4B424C 403C46 " +
            "34323C 222127 19181D 16161A 19191E 24232A 3A3741 4E4954 524A54 4E454F 48404A 46424C ",
    ),
    BlockerSkin(
        title = "Custom\nBlocking",
        subtitle = "Your rules,\nyour way",
        art = R.drawable.blocker_art_custom,
        artX = 0.641f, artY = 0.078f, artW = 0.288f, artH = 0.881f,
        ink = Color(0xFFFFFFFF),
        sub = Color(0xFFA9C6F2),
        accent = Color(0xFF3F7FDB),
        light = false,
        mesh =
            "2A5CAE 2656A5 204A93 1A3D7A 17356A 153265 153368 183974 1C4387 23519E 2E62B6 3B76CC " +
            "2D61B4 24529D 1C4383 17376D 153163 143164 15356C 1A3F7F 214B93 2655A3 2C5EB1 3871C5 " +
            "2A5CAD 20488C 183970 153264 153265 17376F 1A4080 224F99 2858A5 2A5AA7 2D5FB0 346BC0 " +
            "234E97 1A3C74 15305E 142F5D 17376C 1E4586 2757A3 3368B9 3062AE 2A58A0 2C5CA6 3A74C7 " +
            "1A3C78 142D59 12284E 142C58 1B3C76 2957A2 4079CB 4E88D6 3869AD 264D89 234A84 437AC4 ",
    ),
    BlockerSkin(
        title = "Alerts &\nReminder",
        subtitle = "Stay on track\nevery day",
        art = R.drawable.blocker_art_alerts,
        artX = 0.677f, artY = 0.017f, artW = 0.23f, artH = 0.952f,
        ink = Color(0xFF0F0C0A),
        sub = Color(0xFF5E5250),
        accent = Color(0xFFA8682F),
        light = true,
        mesh =
            "F6E2D2 F3DCCA F1DAC6 F2DBC8 F4DECD F6E3D3 F8E3D3 F7E0CC F4D7BE EECAAC E9C2A0 E6BE9A " +
            "F7E4D5 F3DDCA F1DAC7 F1D9C5 F0D8C4 F0D7C2 EFD4BE EBCBB0 E4BD9C DDB28D D6A881 CFA07A " +
            "F4DFCD F1DAC6 F0D7C2 EFD4BD EDD0B8 E9C9AE E2BF9F D9AE8A D2A47B D09F75 CA986E C28F68 " +
            "ECD0B8 EACCB1 E9CAAF E9C9AD E9C8AA E5C09F DAAE88 D0A076 CC9B71 C6966E C5936A C69369 " +
            "DFBA9A DCB390 DDB591 E1B996 E6BE9B EAC39F EDC49E EBC29A D2A881 BC926F BA9270 E4B68C ",
    ),
)

private val LocalSkin = compositionLocalOf { BlockerSkins[0] }

/** Stretches the small colour mesh over the card; bilinear filtering makes it a smooth gradient. */
private fun meshBitmap(mesh: String): ImageBitmap {
    val colors = mesh.trim().split(" ")
        .map { it.toInt(16) or 0xFF000000.toInt() }
        .toIntArray()
    return android.graphics.Bitmap
        .createBitmap(colors, 12, 5, android.graphics.Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}

@Composable
fun BlockerCard(
    width: Dp,
    modifier: Modifier = Modifier,
    onCenter: (top: Float, height: Float) -> Unit = { _, _ -> },
) {
    val u = width / 390f // one design unit
    var open by rememberSaveable { mutableStateOf(-1) }
    var panelTop by remember { mutableStateOf(0f) }
    var panelHeight by remember { mutableStateOf(0f) }
    // Keeps toggle states alive while a card is collapsed.
    val stateHolder = rememberSaveableStateHolder()
    LaunchedEffect(open) {
        if (open >= 0) {
            delay(380)
            onCenter(panelTop, panelHeight)
        }
    }

    val cardWidth = u * 390f * 0.92f
    Column(
        modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .width(cardWidth),
        verticalArrangement = Arrangement.spacedBy(u * 12),
    ) {
        BlockerSkins.forEachIndexed { i, skin ->
            val expanded = open == i
            val shape = RoundedCornerShape(u * 28)
            val background = remember(skin) { meshBitmap(skin.mesh) }
            CompositionLocalProvider(LocalSkin provides skin) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .drawBehind {
                            drawImage(
                                image = background,
                                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                filterQuality = FilterQuality.Low,
                            )
                        }
                        .border(
                            u,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.02f),
                                    Color.White.copy(alpha = 0.14f),
                                ),
                            ),
                            shape,
                        ),
                ) {
                    BlockerHeader(u, cardWidth, i, skin, expanded) {
                        open = if (expanded) -1 else i
                    }
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(tween(320)) + fadeIn(tween(220)),
                        exit = shrinkVertically(tween(320)) + fadeOut(tween(180)),
                    ) {
                        stateHolder.SaveableStateProvider(i) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = u * 10, end = u * 10, bottom = u * 10)
                                    .clip(RoundedCornerShape(u * 20))
                                    .background(
                                        if (skin.light) Color.White.copy(alpha = 0.38f)
                                        else Color.Black.copy(alpha = 0.30f),
                                    )
                                    .onGloballyPositioned {
                                        panelTop = it.positionInRoot().y
                                        panelHeight = it.size.height.toFloat()
                                    }
                                    .padding(start = u * 14, end = u * 14, bottom = u * 6),
                            ) {
                                when (i) {
                                    0 -> MindfulOptions(u)
                                    1 -> ToggleListOptions(u, PornBlockOptions)
                                    2 -> ToggleListOptions(u, SocialBlockOptions)
                                    3 -> ToggleListOptions(u, NotificationBlockOptions)
                                    4 -> ToggleListOptions(u, GeneralBlockOptions)
                                    5 -> ToggleListOptions(u, CustomBlockOptions)
                                    else -> ToggleListOptions(u, AlertsReminderOptions)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Arrow button, small title + subtitle, faded logo stamp and 3D art. */
@Composable
private fun BlockerHeader(
    u: Dp,
    w: Dp,
    index: Int,
    skin: BlockerSkin,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val h = w * (228f / 726f)
    val turn by animateFloatAsState(if (expanded) -45f else 0f, label = "arrow")
    Box(
        Modifier
            .fillMaxWidth()
            .height(h)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        // Big faded logo stamp, bleeding off the top edge.
        BlockerSectionIcon(
            index,
            Modifier
                .offset(w * 0.45f, -(h * 0.12f))
                .size(h * 0.80f)
                .graphicsLayer {
                    alpha = 0.10f
                    rotationZ = -12f
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    drawRect(skin.ink, blendMode = BlendMode.SrcIn)
                },
        )
        Image(
            painter = painterResource(skin.art),
            contentDescription = null,
            modifier = Modifier
                .offset(w * skin.artX, h * skin.artY)
                .size(w * skin.artW, h * skin.artH),
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
        )
        // Glass arrow button
        val d = w * 0.105f
        Box(
            Modifier
                .offset(w * 0.11f - d / 2, h * 0.705f - d / 2)
                .size(d)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (skin.light) 0.28f else 0.07f))
                .border(u, Color.White.copy(alpha = if (skin.light) 0.45f else 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(d * 0.48f).graphicsLayer { rotationZ = turn }) {
                scale(size.width / 24f, pivot = Offset.Zero) {
                    val arrow = PathParser()
                        .parsePathString("M6 18L18 6M8 6H18V16").toPath()
                    drawPath(arrow, skin.ink, style = Stroke(2.2f))
                }
            }
        }
        Column(Modifier.offset(w * 0.24f, h * 0.20f).width(w * 0.42f)) {
            Label(skin.title, u * 17, maxLines = 2)
            Spacer(Modifier.height(u * 6))
            Label(
                skin.subtitle,
                u * 11,
                color = skin.sub,
                fontFamily = PoppinsFamily,
                maxLines = 2,
            )
        }
    }
}

/** Row list inside the Mindful Launch card. */
@Composable
private fun MindfulOptions(u: Dp) {
    var breathe by rememberSaveable { mutableStateOf(true) }
    var askWhy by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(true) }
    var holdToOpen by rememberSaveable { mutableStateOf(false) }
    var wait by rememberSaveable { mutableStateOf("10s") }
    var allowance by rememberSaveable { mutableStateOf("5") }
    var selectedApps by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    Divider(u)
    AppPickerRow(u, selectedApps) { selectedApps = it }
    ToggleRow(u, "Breathing pause", "A short breath before the app opens", breathe) { breathe = it }
    ToggleRow(u, "Ask why", "Pick a reason before continuing", askWhy) { askWhy = it }
    ToggleRow(u, "Hold to open", "Press and hold instead of a tap", holdToOpen) { holdToOpen = it }
    ToggleRow(u, "Time spent today", "Show it on the pause screen", showTime) { showTime = it }
    Divider(u)
    OptionRow(u, "Wait time", listOf("5s", "10s", "20s"), wait) { wait = it }
    OptionRow(u, "Daily allowance", listOf("3", "5", "Unlimited"), allowance) { allowance = it }
}

private data class ToggleSpec(val title: String, val sub: String = "")

@Composable
private fun ToggleListOptions(u: Dp, options: List<ToggleSpec>) {
    var mask by rememberSaveable { mutableStateOf(0) }
    Divider(u)
    options.forEachIndexed { i, spec ->
        val bit = 1 shl i
        ToggleRow(u, spec.title, spec.sub, mask and bit != 0) { mask = mask xor bit }
    }
}

private val SocialBlockOptions = listOf(
    ToggleSpec("Block Whatsapp Channels"),
    ToggleSpec("Block Telegram Search"),
    ToggleSpec("Block Facebook Search"),
    ToggleSpec("Block Instagram Search"),
    ToggleSpec("Block Instagram Reels"),
    ToggleSpec("Block X (Twitter) Search"),
    ToggleSpec("Block Snapchat Search"),
    ToggleSpec("Block Snapchat Stories"),
    ToggleSpec("Block Youtube Search"),
    ToggleSpec("Block Youtube Shorts"),
    ToggleSpec("Block Youtube Incognito"),
)

private val PornBlockOptions = listOf(
    ToggleSpec("Standard Porn Blocker", "Blocks adult content using a system service"),
    ToggleSpec("AI Powered Blocking", "Blocks all adult content on your phone"),
    ToggleSpec("Block Semi-Nude Content", "AI blocking for semi-nude content"),
    ToggleSpec("Block VPN", "Blocks adult content across the internet"),
    ToggleSpec("Block adult websites"),
    ToggleSpec("Block adult apps"),
    ToggleSpec("Block adult search results"),
    ToggleSpec("Block explicit images"),
    ToggleSpec("Block private browsing"),
    ToggleSpec("Block Reddit"),
    ToggleSpec("Block Reddit NSFW"),
)

private val NotificationBlockOptions = listOf(
    ToggleSpec("Block all notifications", "Silence every app alert while focusing"),
    ToggleSpec("Block push notifications", "Stop banner and sound alerts"),
    ToggleSpec("Block lock screen notifications", "Hide notification content when locked"),
    ToggleSpec("Block notification badges", "Remove unread count dots"),
    ToggleSpec("Block heads-up alerts", "Stop alerts popping over apps"),
)

private val GeneralBlockOptions = listOf(
    ToggleSpec("Block Setting Section", "Blocks keywords in phone settings"),
    ToggleSpec("Block Phone Reboot", "Stops restarting your phone"),
    ToggleSpec("Block In-App Browsing", "Blocks browsers inside all apps"),
    ToggleSpec("Block Split Screen", "Stops split-screen multitasking"),
    ToggleSpec("Prevent Uninstall", "Stops removing the app"),
    ToggleSpec("Block Newly Installed Apps", "Blocks apps installed after setup"),
    ToggleSpec("Block Newly Installed Browsers", "Blocks new browser installs"),
    ToggleSpec("Block Unsupported Browsers", "Only allows Chrome, Edge, Brave, Opera and Firefox"),
)

private val CustomBlockOptions = listOf(
    ToggleSpec("Lock Koma", "Password locks the Koma app"),
    ToggleSpec("Custom block screen text", "Message shown when a site is blocked"),
    ToggleSpec("Custom redirect", "Redirect blocked sites to a URL"),
)

private val AlertsReminderOptions = listOf(
    ToggleSpec("Accountability partner", "A partner approves changes to blocking settings"),
    ToggleSpec("Daily Affirmations", "Phone locks each morning until affirmations are spoken"),
    ToggleSpec("Streak reminders", "Alerts to keep your detox streak going"),
    ToggleSpec("Daily usage report", "Summary of focused and blocked time"),
)

/** First row of an expanded card: pick which apps the feature applies to. */
@Composable
private fun AppPickerRow(
    u: Dp,
    selected: ArrayList<String>,
    onChange: (ArrayList<String>) -> Unit,
) {
    val skin = LocalSkin.current
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(picking) {
        if (picking && apps.isEmpty()) {
            apps = withContext(Dispatchers.IO) { loadInstalledApps(context) }
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = u * 10)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label("Apps", u * 14)
                Label(
                    when (selected.size) {
                        0 -> "No apps selected"
                        1 -> "1 app selected"
                        else -> "${selected.size} apps selected"
                    },
                    u * 12,
                    color = skin.sub,
                    fontFamily = PoppinsFamily,
                )
            }
            Box(
                Modifier
                    .height(u * 36)
                    .clip(RoundedCornerShape(u * 12))
                    .background(
                        if (picking) SolidColor(skin.accent)
                        else SolidColor(skin.ink.copy(alpha = 0.12f)),
                    )
                    .clickable(role = Role.Button) { picking = !picking }
                    .padding(horizontal = u * 14),
                contentAlignment = Alignment.Center,
            ) {
                Label(
                    if (picking) "Done" else "Choose",
                    u * 14,
                    color = if (picking) Color.White else skin.ink,
                    fontFamily = PoppinsFamily,
                )
            }
        }
        if (picking) {
            if (apps.isEmpty()) {
                Label(
                    "Loading apps…",
                    u * 12,
                    modifier = Modifier.padding(top = u * 10),
                    color = skin.sub,
                    fontFamily = PoppinsFamily,
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(top = u * 10),
                    horizontalArrangement = Arrangement.spacedBy(u * 10),
                ) {
                    items(apps, key = { it.first }) { (pkg, name) ->
                        val on = pkg in selected
                        Column(
                            modifier = Modifier.width(u * 58).clickable {
                                val next = ArrayList(selected)
                                if (on) next.remove(pkg) else next.add(pkg)
                                onChange(next)
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .size(u * 48)
                                    .clip(CircleShape)
                                    .background(
                                        if (on) SolidColor(skin.accent)
                                        else SolidColor(skin.ink.copy(alpha = 0.12f)),
                                    )
                                    .padding(u * 2),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(pkg, name, Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.height(u * 4))
                            Label(
                                name,
                                u * 10,
                                color = if (on) skin.ink else skin.sub,
                                fontFamily = PoppinsFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(pkg: String, label: String, modifier: Modifier = Modifier) {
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
        Box(modifier.clip(CircleShape).background(Color.Gray.copy(alpha = 0.35f)))
    }
}

/** Primary labels use Cal Sans; secondary copy uses Poppins. */
@Composable
private fun Label(
    text: String,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = LocalSkin.current.ink,
    fontFamily: FontFamily = CalSansFamily,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val density = LocalDensity.current
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = fontFamily,
        fontSize = with(density) { size.toSp() },
        lineHeight = with(density) { (size * 1.2f).toSp() },
        maxLines = maxLines,
        overflow = overflow,
    )
}

/** Row of single-choice chips under a section's primary label. */
@Composable
private fun OptionRow(
    u: Dp,
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val skin = LocalSkin.current
    Row(
        Modifier.fillMaxWidth().padding(top = u * 12),
        horizontalArrangement = Arrangement.spacedBy(u * 6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(title, u * 14, Modifier.weight(1f))
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier
                    .height(u * 34)
                    .widthIn(min = u * 38)
                    .clip(RoundedCornerShape(u * 14))
                    .background(
                        if (on) SolidColor(skin.accent)
                        else SolidColor(skin.ink.copy(alpha = 0.12f)),
                    )
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = u * 8),
                contentAlignment = Alignment.Center,
            ) {
                Label(
                    option,
                    u * 12,
                    color = if (on) Color.White else skin.ink,
                    fontFamily = PoppinsFamily,
                )
            }
        }
    }
}

@Composable
private fun Divider(u: Dp) {
    Box(Modifier.fillMaxWidth().height(u).background(LocalSkin.current.ink.copy(alpha = 0.14f)))
}

@Composable
private fun ToggleRow(u: Dp, title: String, sub: String = "", checked: Boolean, onChange: (Boolean) -> Unit) {
    val skin = LocalSkin.current
    val thumb by animateDpAsState(if (checked) u * 23 else u * 3, label = "thumb")
    Divider(u)
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Label(title, u * 14)
            if (sub.isNotEmpty()) {
                Label(sub, u * 11, color = skin.sub, fontFamily = PoppinsFamily)
            }
        }
        Spacer(Modifier.width(u * 12))
        Box(
            Modifier
                .size(u * 48, u * 28)
                .clip(CircleShape)
                .background(
                    if (checked) SolidColor(skin.accent)
                    else SolidColor(skin.ink.copy(alpha = 0.22f)),
                ),
        ) {
            Box(
                Modifier
                    .offset(thumb, u * 3)
                    .size(u * 22)
                    .background(SolidColor(Color.White), CircleShape),
            )
        }
    }
}
