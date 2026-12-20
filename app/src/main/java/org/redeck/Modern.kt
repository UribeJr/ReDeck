package org.redeck

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal const val RELAY_LAUNCH_MS = 160L
private val Ice = Color(0xFF7EBCD8)
private val RelayLight = Color(0xFFEDF48C)
private val lightCache = android.util.LruCache<String, Color>(32)

// A small sampled decode, never read the full-resolution source into the backdrop.
private fun coverLight(path: String): Color? {
    lightCache.get(path)?.let { return it }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, options)
    val largest = maxOf(options.outWidth, options.outHeight)
    if (largest !in 1..16384) return null
    options.inSampleSize = 1
    while (largest / options.inSampleSize > 45) options.inSampleSize *= 2
    options.inJustDecodeBounds = false
    val bitmap = BitmapFactory.decodeFile(path, options) ?: return null
    try {
        data class HueBin(var weight: Float = 0f, var x: Float = 0f, var saturation: Float = 0f)
        val bins = Array(12) { HueBin() }
        val hsv = FloatArray(3)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        for (pixel in pixels) {
            if (android.graphics.Color.alpha(pixel) < 180) continue
            android.graphics.Color.colorToHSV(pixel, hsv)
            if (hsv[1] < .22f || hsv[2] < .19f) continue
            val weight = hsv[1] * hsv[1] * hsv[2]
            val bin = bins[(hsv[0] / 30f).toInt().coerceIn(0, 11)]
            bin.weight += weight
            bin.x += hsv[0] * weight
            bin.saturation += hsv[1] * weight
        }
        val best = bins.maxBy { it.weight }
        if (best.weight <= 0f) return null
        return Color.hsv(best.x / best.weight, (best.saturation / best.weight).coerceIn(.52f, .78f), .86f)
            .also { lightCache.put(path, it) }
    } finally { bitmap.recycle() }
}

@Composable
internal fun PrismBackdrop(game: Game?, animate: Boolean) {
    val path = game?.info?.tile
    var sampled by remember { mutableStateOf(Ice) }
    LaunchedEffect(path) {
        sampled = if (path == null) Ice else withContext(Dispatchers.IO) { coverLight(path) ?: Ice }
    }
    val glow by animateColorAsState(sampled, tween(if (animate) 230 else 0), label = "Artwork light")
    Canvas(Modifier.fillMaxSize().background(Color(0xFF10141E))) {
        val center = Offset(size.width * .73f, size.height * .49f)
        drawRect(Brush.radialGradient(
            listOf(glow.copy(alpha = .48f), glow.copy(alpha = .17f), Color.Transparent),
            center = center, radius = size.width * .58f))
        for (radius in listOf(.27f, .36f)) {
            drawCircle(Color.White.copy(alpha = .085f), size.height * radius, center,
                style = Stroke(1.dp.toPx()))
        }
    }
}

@Composable
private fun ModernCase(game: Game, theme: ShelfTheme, width: Dp, physical: Boolean = false) {
    val tint = ShellColor.read(game.info.shell).argb?.let { Color(it) }
    val shape = RoundedCornerShape(9.dp)
    Column(Modifier.width(width).clip(shape)
        .background(tint ?: if (physical) Color(0xFF292A30) else Color.White.copy(alpha = .11f))
        .border(1.dp, Color.White.copy(alpha = .26f), shape)
        .padding(if (physical) 9.dp else 5.dp)) {
        Label(game, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(5.dp)), theme, tint = tint)
        if (physical) Text("REDECK  /  GAME CASE", color = Color.White, fontSize = 8.sp,
            fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
internal fun ModernShelf(games: List<Game>, index: Int, theme: ShelfTheme, animate: Boolean, loading: Boolean,
                         select: (Int) -> Unit, modifier: Modifier = Modifier, heading: @Composable () -> Unit) {
    val relay = theme == ShelfTheme.Relay
    val game = games.getOrNull(index)
    val insert by animateFloatAsState(if (loading) 1f else 0f, tween(if (animate) 145 else 0), label = "Dock insertion")
    val light = if (relay) RelayLight else Ice
    val near = if (game == null) IntRange.EMPTY else (maxOf(0, index - 3)..minOf(games.lastIndex, index + 3))
    Row(modifier.fillMaxWidth().padding(horizontal = 36.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(if (relay) (if (loading) "RELAY   /   LAUNCHING" else "RELAY   /   READY TO PLAY") else "PRISM   /   NOW SELECTED",
                fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 1.1.sp, color = light)
            Spacer(Modifier.height(10.dp))
            heading()
            if (game != null) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    near.forEach { cursor ->
                        val entry = games[cursor]
                        val active = cursor == index
                        val shape = RoundedCornerShape(4.dp)
                        Box(Modifier.size(35.dp).semantics {
                            contentDescription = entry.title
                            selected = active
                        }.clip(shape).clickable { select(cursor) }
                            .border(if (active) 2.dp else 1.dp, if (active) light else Color.White.copy(alpha = .18f), shape)
                            .padding(3.dp)) {
                            Label(entry, Modifier.fillMaxSize().clip(RoundedCornerShape(2.dp)), theme)
                        }
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(String.format(java.util.Locale.ROOT, "%02d / %02d", index + 1, games.size),
                    color = Color(0xFFE0E0E8), fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }
        }
        if (game != null) Box(Modifier.width(292.dp).fillMaxHeight(), Alignment.Center) {
            if (relay) {
                val dockShape = RoundedCornerShape(9.dp)
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 13.dp).width(224.dp).height(27.dp)
                    .clip(dockShape).background(Brush.verticalGradient(listOf(Color(0xFF4B4D54), Color(0xFF1E2028))))
                    .border(1.dp, Color(0xFF6A6C78), dockShape), Alignment.Center) {
                    Box(Modifier.width(186.dp).height((3 + insert * 5).dp)
                        .background(RelayLight.copy(alpha = .5f + insert * .5f), RoundedCornerShape(4.dp)))
                }
            }
            Box(Modifier.offset { IntOffset(0, if (relay) (-16 + insert * 37).dp.roundToPx() else 0) }
                .rotate(if (relay) -6f * (1 - insert) else 0f)) {
                ModernCase(game, theme, if (relay) 173.dp else 201.dp, relay)
            }
        }
    }
}

@Composable
internal fun PulseStage(games: List<Game>, selected: Int, animate: Boolean, wake: () -> Unit) {
    val center = selected.coerceIn(0, games.lastIndex.coerceAtLeast(0))
    var position by remember(games, center) { mutableIntStateOf(center) }
    LaunchedEffect(games, animate) {
        if (animate && games.size > 1) while (true) {
            delay(6_500)
            position = (position + 1) % games.size
        }
    }
    val hero = games.getOrNull(position) ?: return
    Box(Modifier.fillMaxSize().background(Color(0xFF130F25)).clickable(onClickLabel = "Wake ReDeck", onClick = wake)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.radialGradient(listOf(Color(0xFF49376A), Color.Transparent),
                Offset(size.width * .57f, size.height * .45f), size.width * .64f))
            drawOval(Color(0xFF9B83DC).copy(alpha = .28f), topLeft = Offset(size.width * .10f, size.height * .22f),
                size = androidx.compose.ui.geometry.Size(size.width * .8f, size.height * .47f), style = Stroke(1.dp.toPx()))
        }
        Text("REDECK  /  PULSE", color = Color(0xFFEBE1FA), fontFamily = FontFamily.Monospace,
            fontSize = 12.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.TopStart).padding(24.dp))
        Column(Modifier.align(Alignment.Center).padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val stageCard: @Composable (Int) -> Unit = { current ->
                val currentGame = games.getOrNull(current) ?: hero
                val prev = games[(current - 1).mod(games.size)]
                val next = games[(current + 1).mod(games.size)]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.height(205.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        if (games.size > 2) Box(Modifier.rotate(-10f).offset(y = 8.dp)) {
                            ModernCase(prev, ShelfTheme.Prism, 112.dp)
                        }
                        ModernCase(currentGame, ShelfTheme.Prism, 170.dp)
                        if (games.size > 1) Box(Modifier.rotate(10f).offset(y = 8.dp)) {
                            ModernCase(next, ShelfTheme.Prism, 112.dp)
                        }
                    }
                    Text(currentGame.title, fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 520.dp))
                }
            }
            if (animate) AnimatedContent(targetState = position, label = "Pulse stage", transitionSpec = {
                (fadeIn(tween(420)) + slideInHorizontally(tween(420)) { it / 16 }) togetherWith
                    (fadeOut(tween(340)) + slideOutHorizontally(tween(340)) { -it / 16 })
            }) { stageCard(it) } else stageCard(position)
            Spacer(Modifier.height(9.dp))
            Text("PRESS ANY BUTTON TO WAKE", fontSize = 12.sp, color = Color(0xFFEBE1FA),
                fontFamily = FontFamily.Monospace, letterSpacing = 1.4.sp)
        }
    }
}
