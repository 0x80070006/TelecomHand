package com.example.telecomhand

import android.net.Uri
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.telecomhand.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.min

// Modèle : ce que l'agent du Pi renvoie sur /tv-state.json.

internal data class TvApp(val id: String, val name: String, val color: Color?, val icon: String)
internal data class TvMedia(
    val title: String, val artist: String, val app: String, val position: Float, val duration: Float,
    val playing: Boolean, val artwork: String
)
internal data class TvOutput(val id: String, val name: String, val kind: String, val headset: Boolean, val active: Boolean)
internal data class TvBluetooth(val id: String, val name: String)
internal data class TvController(val battery: Int, val charging: Boolean)
internal data class TvAmbilight(val on: Boolean, val error: Boolean, val starting: Boolean)
internal data class TvState(
    val raspyTv: Boolean = false,
    val activeId: String? = null,
    val inGame: Boolean = false,
    val volume: Int = 0,
    val muted: Boolean = false,
    val apps: List<TvApp> = emptyList(),
    val media: TvMedia? = null,
    val outputs: List<TvOutput> = emptyList(),
    val bluetooth: List<TvBluetooth> = emptyList(),
    val controller: TvController? = null,
    val ambilight: TvAmbilight? = null,
    val receivedAt: Long = SystemClock.uptimeMillis()
)

private fun parseColor(value: String): Color? =
    runCatching { Color(android.graphics.Color.parseColor(value.trim())) }.getOrNull()

internal fun parseTvState(root: JSONObject, base: String): TvState {
    if (!root.optBoolean("raspyTv")) return TvState()
    val apps = root.optJSONArray("apps")?.let { array ->
        List(array.length()) { index -> array.getJSONObject(index) }.mapNotNull { item ->
            val id = item.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            TvApp(
                id, item.optString("name", id), parseColor(item.optString("color")),
                if (item.optBoolean("hasIcon")) "$base/app-icon?id=${Uri.encode(id)}" else ""
            )
        }
    } ?: emptyList()
    val media = root.optJSONObject("media")?.let { item ->
        val title = item.optString("title")
        // La jaquette change d'adresse avec le titre : Coil ne ressert pas l'ancienne image.
        val art = if (item.optBoolean("hasArtwork")) "$base/tv-art?k=${Uri.encode(title + item.optString("artist")).take(120)}" else ""
        TvMedia(
            title, item.optString("artist"), item.optString("app"),
            item.optDouble("position", 0.0).toFloat().coerceAtLeast(0f),
            item.optDouble("duration", 0.0).toFloat().coerceAtLeast(0f),
            item.optBoolean("playing"), art
        )
    }
    val outputs = root.optJSONArray("outputs")?.let { array ->
        List(array.length()) { index -> array.getJSONObject(index) }.map {
            TvOutput(it.optString("id"), it.optString("name"), it.optString("kind"), it.optBoolean("headset"), it.optBoolean("active"))
        }.filter { it.id.isNotBlank() }
    } ?: emptyList()
    val bluetooth = root.optJSONArray("bluetooth")?.let { array ->
        List(array.length()) { index -> array.getJSONObject(index) }.map {
            val id = it.optString("id")
            TvBluetooth(if (id.startsWith("bt:")) id else "bt:$id", it.optString("name", "Casque Bluetooth"))
        }.filter { it.id.length > 3 }
    } ?: emptyList()
    val controller = root.optJSONObject("controller")?.takeIf { it.has("battery") }?.let {
        TvController(it.optInt("battery").coerceIn(0, 100), it.optString("status").equals("Charging", true) || it.optString("status").equals("Full", true))
    }
    val ambilight = root.optJSONObject("ambilight")?.let {
        TvAmbilight(it.optBoolean("on"), it.optBoolean("error"), it.optBoolean("starting"))
    }
    return TvState(
        raspyTv = true,
        activeId = root.optString("activeId").takeIf { it.isNotBlank() && it != "null" },
        inGame = root.optBoolean("inGame"),
        volume = root.optInt("volume", 0).coerceIn(0, 100),
        muted = root.optBoolean("muted"),
        apps = apps, media = media, outputs = outputs, bluetooth = bluetooth, controller = controller, ambilight = ambilight
    )
}

// Écran principal en mode RaspyTV.

private enum class TvTab(val label: String, val icon: ImageVector) {
    REMOTE("Télécommande", Icons.Rounded.SettingsRemote),
    APPS("Apps", Icons.Rounded.Apps),
    MOUSE("Souris", Icons.Rounded.Mouse),
    KEYBOARD("Clavier", Icons.Rounded.Keyboard)
}

@Composable
internal fun RaspyTvHome(
    device: RemoteDevice, devices: List<RemoteDevice>, state: ConnectionState, issue: ConnectionIssue?, connection: RemoteConnection,
    tv: TvState, games: List<RemoteTile>,
    onLocalChange: (TvState) -> Unit, onRefresh: () -> Unit, onRetry: () -> Unit,
    onSelect: (RemoteDevice) -> Unit, onNavigate: (Screen) -> Unit
) {
    val connected = state == ConnectionState.CONNECTED
    var tab by rememberSaveable { mutableStateOf(TvTab.REMOTE) }
    var showAudio by remember { mutableStateOf(false) }
    var showPower by remember { mutableStateOf(false) }
    KeepScreenOn()

    Column(Modifier.fillMaxSize()) {
        DeviceHeader(device, devices, state, "RaspyTV", onSelect, onSettings = { onNavigate(Screen.SETTINGS) }) {
            tv.controller?.let { ControllerChip(it) }
            tv.ambilight?.let { lamp ->
                AmbilightButton(lamp, connected) {
                    connection.send("ambilight", "op" to "toggle")
                    onLocalChange(tv.copy(ambilight = lamp.copy(on = !lamp.on, error = false)))
                    onRefresh()
                }
            }
            IconButton(onClick = { showPower = true }, enabled = connected) {
                Icon(Icons.Rounded.PowerSettingsNew, "Alimentation", tint = if (connected) TextSecondary else TextMuted, modifier = Modifier.size(22.dp))
            }
        }
        OfflineBanner(state, issue, onRetry)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                TvTab.REMOTE -> RemoteTab(connection, connected, tv, onLocalChange, onRefresh, onAudio = { showAudio = true }, onNavigate = onNavigate)
                TvTab.APPS -> AppsTab(connected, tv, games,
                    onApp = { app ->
                        connection.send("launch_app", "id" to app.id)
                        onLocalChange(tv.copy(activeId = app.id))
                        onRefresh()
                        // L'appli ouverte se pilote à la croix : retour direct à la télécommande.
                        tab = TvTab.REMOTE
                    },
                    onGame = { game -> connection.send("launch_game", "id" to game.id); tab = TvTab.REMOTE }
                )
                TvTab.MOUSE -> Column(Modifier.fillMaxSize()) {
                    MousePad(connection, device, connected, Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ActionButton("Clic gauche", ActionBlue, connected, onClick = { connection.send("click", "button" to "left") }) { MouseGlyph(left = true, ActionBlue) }
                        ActionButton("Clic droit", ActionRed, connected, onClick = { connection.send("click", "button" to "right") }) { MouseGlyph(left = false, ActionRed) }
                        ActionButton("Retour", Raspberry, connected, onClick = { connection.send("tv", "action" to "back") }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Raspberry, modifier = Modifier.size(24.dp))
                        }
                    }
                }
                TvTab.KEYBOARD -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    // Le clavier à l'écran de RaspyTV capte Entrée pour « appuyer » sur sa touche en surbrillance.
                    // Ctrl+Entrée lui échappe et arrive au champ : la recherche est bien validée.
                    KeyboardScreen(connected, connection) { connection.send("hotkey", "keys" to JSONArray(listOf("ctrl", "enter"))) }
                }
            }
        }
        TabBar(tab) { tab = it }
    }

    if (showAudio) AudioSheet(tv, connected, onDismiss = { showAudio = false }) { id ->
        connection.send("audio_output", "id" to id)
        if (!id.startsWith("bt:")) onLocalChange(tv.copy(outputs = tv.outputs.map { it.copy(active = it.id == id) }))
        onRefresh()
    }
    if (showPower) PowerDialog(onDismiss = { showPower = false }) { op ->
        showPower = false
        connection.send("system_power", "op" to op)
    }
}

/** Onglets de même taille, libellés toujours visibles : repérables au toucher. */
@Composable
private fun TabBar(selected: TvTab, onSelect: (TvTab) -> Unit) {
    val haptics = rememberHaptics()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TvTab.entries.forEach { tab ->
            val active = tab == selected
            val background by animateColorAsState(if (active) Surface2 else Color.Transparent, tween(120), label = "tab")
            Column(
                Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(16.dp)).background(background)
                    .clickable(role = Role.Tab, onClickLabel = tab.label) { if (!active) haptics.tap(); onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                Icon(tab.icon, null, tint = if (active) Raspberry else TextSecondary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(3.dp))
                Text(
                    tab.label, color = if (active) TextPrimary else TextSecondary, fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AmbilightButton(lamp: TvAmbilight, connected: Boolean, onToggle: () -> Unit) {
    val state = when {
        lamp.error -> "erreur"
        lamp.starting -> "démarrage"
        lamp.on -> "allumée"
        else -> "éteinte"
    }
    val tint = when {
        !connected -> TextMuted
        lamp.error -> Danger
        lamp.on || lamp.starting -> Amber
        else -> TextSecondary
    }
    IconButton(onClick = onToggle, enabled = connected, modifier = Modifier.semantics { contentDescription = "Lampe Ambilight : $state" }) {
        Icon(if (lamp.on) Icons.Rounded.Lightbulb else Icons.Outlined.Lightbulb, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ControllerChip(controller: TvController) {
    val color = when {
        controller.charging -> ActionGreen
        controller.battery <= 15 -> Danger
        controller.battery <= 30 -> Amber
        else -> TextSecondary
    }
    Row(
        Modifier.clip(CircleShape).background(Surface1).padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics { contentDescription = "Manette : ${controller.battery} %" + if (controller.charging) ", en charge" else "" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.SportsEsports, null, tint = Amber, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text("${controller.battery} %", color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        if (controller.charging) Icon(Icons.Rounded.Bolt, null, tint = ActionGreen, modifier = Modifier.size(14.dp))
    }
}

/**
 * Télécommande sans défilement : chaque commande garde sa place, que la lecture soit en cours ou
 * non. Le haut (lecture, raccourcis) sert rarement ; la croix, le volume, Retour, Accueil et
 * Lecture sont dans la moitié basse, sous le pouce.
 */
@Composable
private fun RemoteTab(
    connection: RemoteConnection, connected: Boolean, tv: TvState,
    onLocalChange: (TvState) -> Unit, onRefresh: () -> Unit, onAudio: () -> Unit, onNavigate: (Screen) -> Unit
) {
    fun command(action: String) = connection.send("tv", "action" to action)
    var showMedia by remember { mutableStateOf(false) }
    val accent = tv.apps.firstOrNull { it.id == tv.activeId }?.color ?: Raspberry
    val mediaAccent = tv.media?.let { media -> tv.apps.firstOrNull { it.name == media.app }?.color } ?: accent
    val playing = tv.media?.playing == true

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (!connection.supportsRaspyTv && connected) Text(
            "Mettez à jour l’agent du Raspberry Pi pour activer toutes les commandes RaspyTV.",
            color = Amber, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp)
        )
        NowPlayingStrip(tv.media, mediaAccent, onOpen = { showMedia = true })
        Spacer(Modifier.height(8.dp))
        val output = tv.outputs.firstOrNull { it.active }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickAction("Panneau", Icons.Rounded.SpaceDashboard, connected, Modifier.weight(1f)) { command("panel") }
            QuickAction("Réglages", Icons.Rounded.Tune, connected, Modifier.weight(1f)) { command("settings") }
            QuickAction(output?.let(::shortOutputName) ?: "Son", outputIcon(output), connected, Modifier.weight(1f), onClick = onAudio)
            QuickAction("Écran", Icons.Rounded.ScreenshotMonitor, connected, Modifier.weight(1f)) { onNavigate(Screen.PREVIEW) }
        }

        // La croix prend la place libre, ancrée en bas ; elle rétrécit sur un petit écran.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp, bottom = 14.dp), contentAlignment = Alignment.BottomCenter) {
            val pad = minOf(maxHeight, maxWidth - 40.dp, 296.dp).coerceAtLeast(120.dp)
            Box(Modifier.fillMaxWidth().height(pad)) {
                DPad(connected, Modifier.align(Alignment.Center).size(pad)) { key -> connection.send("key", "value" to key) }
                CornerButton("Muet", Icons.AutoMirrored.Rounded.VolumeOff, connected, Modifier.align(Alignment.TopStart)) { command("mute"); onRefresh() }
                CornerButton("Options", Icons.Rounded.MoreHoriz, connected, Modifier.align(Alignment.TopEnd)) { command("context") }
            }
        }

        VolumeRocker(
            tv.volume, tv.muted, connected, Modifier.fillMaxWidth(),
            onStep = { delta ->
                connection.send("tv_volume", "delta" to delta)
                onLocalChange(tv.copy(volume = (tv.volume + delta).coerceIn(0, 100), muted = false))
            },
            onSet = { value ->
                connection.send("tv_volume", "value" to value)
                onLocalChange(tv.copy(volume = value, muted = false))
            },
            onMute = {
                connection.send("volume", "action" to "mute")
                onLocalChange(tv.copy(muted = !tv.muted))
                onRefresh()
            }
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigButton("Retour", Icons.AutoMirrored.Rounded.ArrowBack, connected, Modifier.weight(1f)) { command("back") }
            BigButton("Accueil", Icons.Rounded.Home, connected, Modifier.weight(1f)) { command("home") }
            BigButton(if (playing) "Pause" else "Lecture", if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, connected, Modifier.weight(1f)) {
                command("play-pause")
                tv.media?.let { onLocalChange(tv.copy(media = it.copy(playing = !it.playing))) }
                onRefresh()
            }
        }
    }

    val media = tv.media
    if (showMedia && media != null) MediaSheet(
        media, mediaAccent, tv.receivedAt, connected,
        onDismiss = { showMedia = false },
        onOp = { op, value -> connection.send("tv_media", "op" to op, "value" to value); onRefresh() },
        onLocalToggle = { onLocalChange(tv.copy(media = media.copy(playing = !media.playing))) }
    )
}

/** Applications et jeux, hors de la télécommande : la croix ne bouge plus quand la liste change. */
@Composable
private fun AppsTab(connected: Boolean, tv: TvState, games: List<RemoteTile>, onApp: (TvApp) -> Unit, onGame: (RemoteTile) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        if (tv.apps.isNotEmpty()) {
            SectionLabel("Applications", Modifier.padding(start = 4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tv.apps.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { app -> AppTile(app, app.id == tv.activeId, connected, Modifier.weight(1f)) { onApp(app) } }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (games.isNotEmpty()) {
            SectionLabel("Jeux Moonlight", Modifier.padding(start = 4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                games.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { game -> GameCard(game, connected, Modifier.weight(1f)) { onGame(game) } }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (tv.apps.isEmpty() && games.isEmpty()) Text(
            "Aucune application signalée par RaspyTV.", color = TextSecondary, fontSize = 13.sp,
            modifier = Modifier.padding(top = 24.dp, start = 4.dp)
        )
    }
}

// Croix directionnelle

private enum class PadZone(val key: String, val label: String) {
    UP("up", "Haut"), DOWN("down", "Bas"), LEFT("left", "Gauche"), RIGHT("right", "Droite"), OK("enter", "OK")
}

private fun padZone(position: Offset, size: Size): PadZone? {
    val center = Offset(size.width / 2f, size.height / 2f)
    val delta = position - center
    val radius = min(size.width, size.height) / 2f
    val distance = delta.getDistance()
    return when {
        distance > radius * 1.08f -> null
        distance < radius * OkRatio -> PadZone.OK
        abs(delta.x) > abs(delta.y) -> if (delta.x > 0) PadZone.RIGHT else PadZone.LEFT
        else -> if (delta.y > 0) PadZone.DOWN else PadZone.UP
    }
}

private const val OkRatio = .44f
private const val RepeatDelayMs = 420L
private const val RepeatIntervalMs = 115L

/**
 * Anneau directionnel et bouton OK au centre. Une direction maintenue se répète, comme une
 * touche de clavier : on parcourt une longue liste sans tapoter. OK vibre plus franchement que
 * les directions, pour les distinguer sans regarder.
 */
@Composable
private fun DPad(enabled: Boolean, modifier: Modifier, onKey: (String) -> Unit) {
    var pressed by remember { mutableStateOf<PadZone?>(null) }
    val haptics = rememberHaptics()
    val latestOnKey by rememberUpdatedState(onKey)
    val okScale by animateFloatAsState(if (pressed == PadZone.OK) .97f else 1f, spring(stiffness = 1500f), label = "ok")
    val ringAlpha by animateFloatAsState(if (pressed != null && pressed != PadZone.OK) 1f else 0f, spring(stiffness = 1400f), label = "ring")
    var lastZone by remember { mutableStateOf(PadZone.UP) }
    if (pressed != null && pressed != PadZone.OK) lastZone = pressed!!

    Box(
        modifier
            .graphicsLayer { alpha = if (enabled) 1f else .45f }
            .semantics { contentDescription = "Croix directionnelle" }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val zone = padZone(down.position, Size(size.width.toFloat(), size.height.toFloat())) ?: return@awaitEachGesture
                    down.consume()
                    pressed = zone
                    if (zone == PadZone.OK) haptics.confirm() else haptics.tap()
                    latestOnKey(zone.key)
                    var nextRepeat = SystemClock.uptimeMillis() + RepeatDelayMs
                    try {
                        while (true) {
                            // L'heure est vérifiée à chaque tour : un doigt qui tremble envoie sans
                            // cesse des mouvements, qui ne doivent pas retarder la répétition.
                            if (SystemClock.uptimeMillis() >= nextRepeat) {
                                if (zone != PadZone.OK) {
                                    latestOnKey(zone.key)
                                    haptics.tick()
                                }
                                nextRepeat = SystemClock.uptimeMillis() + RepeatIntervalMs
                            }
                            val wait = (nextRepeat - SystemClock.uptimeMillis()).coerceAtLeast(1L)
                            val event = withTimeoutOrNull(wait) { awaitPointerEvent() } ?: continue
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) break
                        }
                    } finally {
                        pressed = null
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Disque plat, sans dégradé ni repère : seule la zone touchée s'éclaircit.
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val inner = radius * OkRatio
            drawCircle(Surface1, radius)
            if (ringAlpha > 0f) {
                val start = when (lastZone) { PadZone.RIGHT -> -45f; PadZone.DOWN -> 45f; PadZone.LEFT -> 135f; else -> -135f }
                val middle = (radius + inner) / 2f
                drawArc(
                    Color.White.copy(alpha = .06f * ringAlpha), start, 90f, useCenter = false,
                    topLeft = Offset(center.x - middle, center.y - middle), size = Size(middle * 2, middle * 2),
                    style = Stroke(radius - inner)
                )
            }
        }
        val arrow = 28.dp
        PadArrow(Icons.Rounded.KeyboardArrowUp, pressed == PadZone.UP, Modifier.align(Alignment.TopCenter).padding(top = 18.dp).size(arrow))
        PadArrow(Icons.Rounded.KeyboardArrowDown, pressed == PadZone.DOWN, Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).size(arrow))
        PadArrow(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, pressed == PadZone.LEFT, Modifier.align(Alignment.CenterStart).padding(start = 18.dp).size(arrow))
        PadArrow(Icons.AutoMirrored.Rounded.KeyboardArrowRight, pressed == PadZone.RIGHT, Modifier.align(Alignment.CenterEnd).padding(end = 18.dp).size(arrow))
        val okBackground by animateColorAsState(if (pressed == PadZone.OK) Surface3 else Surface2, tween(90), label = "okBackground")
        Box(
            Modifier.fillMaxSize(OkRatio - .03f).graphicsLayer { scaleX = okScale; scaleY = okScale }
                .clip(CircleShape)
                .background(okBackground),
            contentAlignment = Alignment.Center
        ) {
            Text("OK", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium, letterSpacing = .5.sp)
        }
    }
}

@Composable
private fun PadArrow(icon: ImageVector, active: Boolean, modifier: Modifier) {
    val tint by animateColorAsState(if (active) TextPrimary else TextMuted, tween(90), label = "arrow")
    Icon(icon, null, tint = tint, modifier = modifier)
}

/** Bouton rond secondaire, posé dans un coin de la croix. */
@Composable
private fun CornerButton(label: String, icon: ImageVector, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptics = rememberHaptics()
    Column(modifier.graphicsLayer { alpha = if (enabled) 1f else .45f }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(52.dp).graphicsLayer { scaleX = if (pressed) .92f else 1f; scaleY = scaleX }
                .clip(CircleShape).background(if (pressed) Surface3 else Surface2)
                .clickable(source, null, enabled = enabled, role = Role.Button, onClickLabel = label) {
                    haptics.tap()
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) { Icon(icon, label, tint = TextPrimary, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(label, color = TextSecondary, fontSize = 11.sp)
    }
}

/** Grand bouton du bas de l'écran : Retour, Accueil, Lecture. */
@Composable
private fun BigButton(label: String, icon: ImageVector, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptics = rememberHaptics()
    Column(
        modifier.height(64.dp).graphicsLayer { alpha = if (enabled) 1f else .45f }
            .clip(RoundedCornerShape(20.dp)).background(if (pressed) Surface3 else Surface2)
            .clickable(source, null, enabled = enabled, role = Role.Button, onClickLabel = label) {
                haptics.confirm()
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = TextPrimary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptics = rememberHaptics()
    Column(
        modifier.height(60.dp).graphicsLayer { alpha = if (enabled) 1f else .45f }.clip(RoundedCornerShape(16.dp))
            .background(if (pressed) Surface2 else Surface1)
            .clickable(source, null, enabled = enabled, role = Role.Button, onClickLabel = label) { haptics.tap(); onClick() }
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// Volume

/**
 * − et + d'un cran, répétés tant qu'on appuie. La jauge se glisse pour régler directement ; un
 * appui long coupe le son. Un simple toucher ne fait rien : pas de coupure par mégarde.
 */
@Composable
private fun VolumeRocker(
    volume: Int, muted: Boolean, enabled: Boolean, modifier: Modifier,
    onStep: (Int) -> Unit, onSet: (Int) -> Unit, onMute: () -> Unit
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging?.let { (it * 100).toInt() } ?: volume
    val fill by animateFloatAsState(if (muted && dragging == null) 0f else shown / 100f, spring(stiffness = 700f), label = "volume")
    val latestSet by rememberUpdatedState(onSet)
    val latestMute by rememberUpdatedState(onMute)
    val haptics = rememberHaptics()

    Row(
        modifier.height(60.dp).graphicsLayer { alpha = if (enabled) 1f else .45f }.clip(RoundedCornerShape(30.dp)).background(Surface1),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton(Icons.Rounded.Remove, "Baisser le volume", enabled) { onStep(-5) }
        Box(
            Modifier.weight(1f).fillMaxHeight().padding(vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(Surface2)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val startedAt = SystemClock.uptimeMillis()
                        val slop = viewConfiguration.touchSlop
                        var moved = false
                        var muteDone = false
                        var cancelled = false
                        var x = down.position.x
                        while (true) {
                            val remaining = MuteHoldMs - (SystemClock.uptimeMillis() - startedAt)
                            if (!moved && !muteDone && remaining <= 0) {
                                muteDone = true
                                haptics.hold()
                                latestMute()
                            }
                            val event = (if (!moved && !muteDone) withTimeoutOrNull(remaining.coerceAtLeast(1L)) { awaitPointerEvent() } else awaitPointerEvent())
                                ?: continue
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (!moved && !muteDone) {
                                if (change.isConsumed) { cancelled = true; break }
                                val delta = change.position - down.position
                                if (abs(delta.y) > slop && abs(delta.y) > abs(delta.x)) { cancelled = true; break }
                                if (abs(delta.x) > slop) moved = true
                            }
                            if (moved) {
                                x = change.position.x
                                dragging = (x / size.width).coerceIn(0f, 1f)
                                change.consume()
                            }
                        }
                        dragging = null
                        if (moved && !cancelled) {
                            latestSet(((x / size.width).coerceIn(0f, 1f) * 100).toInt())
                            haptics.tick()
                        }
                    }
                }
                .semantics { contentDescription = if (muted) "Son coupé. Appui long pour rétablir." else "Volume $volume %. Appui long pour couper." },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(Lagoon.copy(alpha = .38f)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(if (muted && dragging == null) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, null, tint = TextPrimary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (muted && dragging == null) "Muet" else "$shown %", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        StepButton(Icons.Rounded.Add, "Monter le volume", enabled) { onStep(5) }
    }
}

private const val MuteHoldMs = 550L
private const val StepRepeatDelayMs = 400L
private const val StepRepeatIntervalMs = 160L

/** Bouton − ou + : un cran par appui, puis un cran toutes les 160 ms tant qu'on maintient. */
@Composable
private fun StepButton(icon: ImageVector, label: String, enabled: Boolean, onStep: () -> Unit) {
    val haptics = rememberHaptics()
    val latestStep by rememberUpdatedState(onStep)
    var pressed by remember { mutableStateOf(false) }
    Box(
        Modifier.size(56.dp).clip(CircleShape).background(if (pressed) Surface2 else Color.Transparent)
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick(label) { latestStep(); true }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown().consume()
                    pressed = true
                    latestStep()
                    haptics.tick()
                    var next = SystemClock.uptimeMillis() + StepRepeatDelayMs
                    try {
                        while (true) {
                            if (SystemClock.uptimeMillis() >= next) {
                                latestStep()
                                haptics.tick()
                                next = SystemClock.uptimeMillis() + StepRepeatIntervalMs
                            }
                            val wait = (next - SystemClock.uptimeMillis()).coerceAtLeast(1L)
                            val event = withTimeoutOrNull(wait) { awaitPointerEvent() } ?: continue
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) break
                        }
                    } finally {
                        pressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = TextPrimary, modifier = Modifier.size(22.dp)) }
}

// Lecture en cours

private fun formatTime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val hours = total / 3600
    return if (hours > 0) "%d:%02d:%02d".format(hours, total / 60 % 60, total % 60) else "%d:%02d".format(total / 60, total % 60)
}

/**
 * Lecture en cours sur une ligne de hauteur fixe, présente même sans lecture : la croix ne change
 * jamais de place. Un toucher ouvre la barre de lecture et les pistes.
 */
@Composable
private fun NowPlayingStrip(media: TvMedia?, accent: Color, onOpen: () -> Unit) {
    val haptics = rememberHaptics()
    Row(
        Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(18.dp)).background(Surface1)
            .then(if (media != null) Modifier.clickable(role = Role.Button, onClickLabel = "Ouvrir la lecture") { haptics.tap(); onOpen() } else Modifier)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (media == null) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Surface2), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MusicOff, null, tint = TextMuted, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text("Rien en lecture", color = TextSecondary, fontSize = 14.sp)
            return@Row
        }
        SubcomposeAsyncImage(
            model = authImage(media.artwork), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Surface2),
            error = { ArtworkFallback(accent) }, loading = { ArtworkFallback(accent) }
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(media.title.ifBlank { "Lecture en cours" }, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val detail = listOf(media.artist, media.app).filter(String::isNotBlank).joinToString(" · ")
            if (detail.isNotBlank()) Text(detail, color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (media.playing) Icon(Icons.Rounded.GraphicEq, "En lecture", tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Rounded.ExpandLess, null, tint = TextMuted, modifier = Modifier.size(22.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaSheet(
    media: TvMedia, accent: Color, receivedAt: Long, enabled: Boolean,
    onDismiss: () -> Unit, onOp: (String, Float) -> Unit, onLocalToggle: () -> Unit
) {
    // La position avance localement entre deux relevés de l'état.
    var now by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    LaunchedEffect(media.playing, receivedAt) {
        while (isActive && media.playing) {
            now = SystemClock.uptimeMillis()
            delay(500)
        }
    }
    val elapsed = if (media.playing) (now - receivedAt).coerceAtLeast(0) / 1000f else 0f
    val position = if (media.duration > 0) (media.position + elapsed).coerceAtMost(media.duration) else media.position
    var seeking by remember { mutableStateOf<Float?>(null) }
    val haptics = rememberHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Surface1, contentColor = TextPrimary) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SubcomposeAsyncImage(
                    model = authImage(media.artwork), contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(Surface2),
                    error = { ArtworkFallback(accent) }, loading = { ArtworkFallback(accent) }
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    if (media.app.isNotBlank()) Text(media.app, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(media.title.ifBlank { "Lecture en cours" }, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (media.artist.isNotBlank()) Text(media.artist, color = TextSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (media.duration > 0) {
                Spacer(Modifier.height(16.dp))
                SeekBar(
                    fraction = seeking ?: (position / media.duration), accent = accent, enabled = enabled,
                    onDrag = { seeking = it },
                    onCancel = { seeking = null },
                    onCommit = { fraction -> seeking = null; haptics.tick(); onOp("seek", fraction * media.duration) }
                )
                Row(Modifier.fillMaxWidth()) {
                    Text(formatTime(seeking?.let { it * media.duration } ?: position), color = TextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(formatTime(media.duration), color = TextSecondary, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("Précédent", Icons.Rounded.SkipPrevious, enabled, Modifier.weight(1f)) { onOp("previous", 0f) }
                BigButton(if (media.playing) "Pause" else "Lecture", if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, enabled, Modifier.weight(1f)) {
                    onOp("toggle", 0f); onLocalToggle()
                }
                BigButton("Suivant", Icons.Rounded.SkipNext, enabled, Modifier.weight(1f)) { onOp("next", 0f) }
            }
        }
    }
}

@Composable
private fun ArtworkFallback(accent: Color) {
    Box(Modifier.fillMaxSize().background(Surface2), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.MusicNote, null, tint = accent, modifier = Modifier.size(22.dp))
    }
}

/**
 * Suit un glissé horizontal et renvoie la dernière abscisse et s'il y a eu glissé. Renvoie null si
 * le doigt part à la verticale ou si le geste est déjà pris : il appartient alors au défilement.
 */
private suspend fun AwaitPointerEventScope.trackHorizontal(down: PointerInputChange, slop: Float, onMove: (Float) -> Unit): Pair<Float, Boolean>? {
    var moved = false
    var x = down.position.x
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return null
        if (!change.pressed) return x to moved
        if (!moved) {
            if (change.isConsumed) return null
            val delta = change.position - down.position
            if (abs(delta.y) > slop && abs(delta.y) > abs(delta.x)) return null
            if (abs(delta.x) > slop) moved = true
        }
        if (moved) {
            x = change.position.x
            onMove(x)
            change.consume()
        }
    }
}

/** Barre de lecture : seul un glissé déplace la lecture, au relâchement. Un toucher ne fait rien. */
@Composable
private fun SeekBar(fraction: Float, accent: Color, enabled: Boolean, onDrag: (Float) -> Unit, onCancel: () -> Unit, onCommit: (Float) -> Unit) {
    val latestDrag by rememberUpdatedState(onDrag)
    val latestCancel by rememberUpdatedState(onCancel)
    val latestCommit by rememberUpdatedState(onCommit)
    var active by remember { mutableStateOf(false) }
    Canvas(
        Modifier.fillMaxWidth().height(48.dp).pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown()
                val result = trackHorizontal(down, viewConfiguration.touchSlop) { x ->
                    active = true
                    latestDrag((x / size.width).coerceIn(0f, 1f))
                }
                active = false
                if (result == null || !result.second) latestCancel() else latestCommit((result.first / size.width).coerceIn(0f, 1f))
            }
        }
    ) {
        val y = size.height / 2f
        val track = (if (active) 6.dp else 4.dp).toPx()
        val x = size.width * fraction.coerceIn(0f, 1f)
        drawLine(Color.White.copy(alpha = .14f), Offset(0f, y), Offset(size.width, y), track, StrokeCap.Round)
        drawLine(accent, Offset(0f, y), Offset(x, y), track, StrokeCap.Round)
        drawCircle(TextPrimary, (if (active) 9.dp else 7.dp).toPx(), Offset(x, y))
    }
}

// Applications et jeux

@Composable
private fun AppTile(app: TvApp, active: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = app.color ?: Raspberry
    val haptics = rememberHaptics()
    Column(
        modifier.graphicsLayer { alpha = if (enabled) 1f else .45f }.clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Ouvrir ${app.name}") { haptics.confirm(); onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(18.dp))
                .background(color.copy(alpha = .16f))
                .border(if (active) 2.dp else 0.dp, if (active) color else Color.Transparent, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            val asset = tileAsset(app.id, app.name)
            when {
                app.icon.isNotBlank() -> SubcomposeAsyncImage(
                    model = authImage(app.icon), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(36.dp),
                    error = { if (asset != null) Image(painterResource(asset), null, Modifier.fillMaxSize()) else LetterBadge(app.name, color, 36.dp) }
                )
                asset != null -> Image(painterResource(asset), null, Modifier.size(34.dp), contentScale = ContentScale.Fit)
                else -> LetterBadge(app.name, color, 36.dp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.name, color = if (active) TextPrimary else TextSecondary, fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GameCard(game: RemoteTile, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val haptics = rememberHaptics()
    Box(
        modifier.aspectRatio(.75f).graphicsLayer { alpha = if (enabled) 1f else .45f }.clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Lancer ${game.name}") { haptics.confirm(); onClick() }
    ) {
        if (game.image.isNotBlank()) SubcomposeAsyncImage(
            model = authImage(game.image), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            error = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.SportsEsports, null, tint = Violet, modifier = Modifier.size(32.dp)) } }
        ) else Icon(Icons.Rounded.SportsEsports, null, tint = Violet, modifier = Modifier.size(32.dp).align(Alignment.Center))
        // Voile sombre sous le titre : lisible sur n'importe quelle jaquette.
        Box(
            Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .85f))))
                .padding(start = 8.dp, end = 8.dp, top = 20.dp, bottom = 8.dp)
        ) {
            Text(game.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp)
        }
    }
}

// Sortie audio

private fun outputIcon(output: TvOutput?): ImageVector = when {
    output == null -> Icons.Rounded.Speaker
    output.kind == "bluetooth" -> Icons.Rounded.Headphones
    output.kind == "hdmi" -> Icons.Rounded.Tv
    output.headset -> Icons.Rounded.HeadsetMic
    else -> Icons.Rounded.Speaker
}

private fun outputKind(output: TvOutput) = when (output.kind) {
    "bluetooth" -> "Bluetooth"
    "hdmi" -> "Téléviseur (HDMI)"
    "usb" -> if (output.headset) "Casque USB" else "USB"
    "internal" -> "Prise jack du Pi"
    else -> "Sortie audio"
}

/** Nom court pour le bouton : « TV », « Jack », nom du casque… */
private fun shortOutputName(output: TvOutput) = when (output.kind) {
    "hdmi" -> "TV"
    "internal" -> "Jack"
    else -> output.name.substringBefore(" Analog").substringBefore(" Wireless").take(14)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioSheet(tv: TvState, enabled: Boolean, onDismiss: () -> Unit, onChoose: (String) -> Unit) {
    var connecting by remember { mutableStateOf<String?>(null) }
    // Ouverte en entier : la liste reste visible jusqu'au dernier casque.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Surface1, contentColor = TextPrimary) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            Text("Sortie audio", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("Le son de la TV passe par l’appareil choisi.", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            tv.outputs.forEach { output ->
                OutputRow(outputIcon(output), output.name, outputKind(output), output.active, enabled) {
                    if (!output.active) onChoose(output.id)
                    onDismiss()
                }
            }
            if (tv.outputs.isEmpty()) Text("Aucune sortie détectée.", color = TextSecondary, fontSize = 13.sp)
            if (tv.bluetooth.isNotEmpty()) {
                SectionLabel("Casques Bluetooth jumelés")
                tv.bluetooth.forEach { headset ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Bluetooth, ActionBlue, false)
                        Spacer(Modifier.width(14.dp))
                        Text(headset.name, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FilledTonalButton(
                            onClick = { connecting = headset.id; onChoose(headset.id) }, enabled = enabled && connecting == null,
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = ActionBlue.copy(alpha = .18f), contentColor = ActionBlue)
                        ) { Text(if (connecting == headset.id) "Connexion…" else "Se connecter", fontWeight = FontWeight.SemiBold) }
                    }
                }
                Text("Allumez le casque avant de le connecter.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp, top = 4.dp))
            }
        }
    }
}

@Composable
private fun OutputRow(icon: ImageVector, name: String, detail: String, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (active) Lagoon.copy(alpha = .12f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, Lagoon, active)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 15.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = TextSecondary, fontSize = 12.sp)
        }
        if (active) Icon(Icons.Rounded.CheckCircle, "Sortie active", tint = Lagoon, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun IconBadge(icon: ImageVector, color: Color, strong: Boolean, size: Dp = 40.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(13.dp)).background(color.copy(alpha = if (strong) .28f else .14f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = color, modifier = Modifier.size(21.dp))
    }
}

// Alimentation

/** Deux temps : on choisit d'abord, puis on confirme. Un toucher égaré n'éteint rien. */
@Composable
private fun PowerDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var choice by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        icon = { Icon(Icons.Rounded.PowerSettingsNew, null, tint = Raspberry) },
        title = { Text("Alimentation", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Que faire du Raspberry Pi ?", color = TextSecondary, fontSize = 14.sp)
                PowerOption("Redémarrer", "La télécommande se reconnecte toute seule", Icons.Rounded.RestartAlt, Amber, choice == "reboot") { choice = "reboot" }
                PowerOption("Éteindre", "Il faudra le rallumer à la main", Icons.Rounded.PowerSettingsNew, Danger, choice == "poweroff") { choice = "poweroff" }
            }
        },
        confirmButton = {
            Button(
                onClick = { choice?.let(onConfirm) }, enabled = choice != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (choice == "poweroff") Danger else Amber, contentColor = Ink,
                    disabledContainerColor = Surface2, disabledContentColor = TextMuted
                )
            ) { Text(when (choice) { "reboot" -> "Redémarrer"; "poweroff" -> "Éteindre"; else -> "Choisir" }, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler", color = TextPrimary) } }
    )
}

@Composable
private fun PowerOption(label: String, detail: String, icon: ImageVector, color: Color, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (selected) color.copy(alpha = .14f) else Surface2)
            .border(1.dp, if (selected) color.copy(alpha = .6f) else Color.Transparent, RoundedCornerShape(16.dp))
            .clickable(role = Role.RadioButton, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, color, selected, 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = TextSecondary, fontSize = 12.sp)
        }
    }
}
