package org.redeck

import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File
import java.util.Date

@Composable
fun Home(games: List<Game>, view: Shelf, index: Int, animate: Boolean, confirm: String,
         select: (Int) -> Unit, switch: (Shelf) -> Unit, primary: () -> Unit,
         favorite: () -> Unit, options: () -> Unit, menu: () -> Unit, manage: () -> Unit) {
    val game = games.getOrNull(index)
    Backdrop(game, animate)
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
        TopBar(view, switch)
        Column(Modifier.weight(1f).padding(horizontal = 36.dp).width(405.dp),
            verticalArrangement = Arrangement.Center) {
            if (game == null) Welcome(view, primary)
            else Hero(game, primary)
        }
        if (game != null) ShelfRow(games, index, animate, select, manage)
        Row(Modifier.fillMaxWidth().height(55.dp).padding(horizontal = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(19.dp)) {
            if (game != null) {
                Text("${index + 1}  /  ${games.size}", color = Pale, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            if (game != null) {
                Hint(confirm, "Play", primary)
                Hint("X", if (game.info.favorite) "Unfavorite" else "Favorite", favorite)
                Hint("Y", "Options", options)
            } else Hint(confirm, "Select", primary)
            Hint("≡", "Menu", menu)
        }
    }
}

@Composable
private fun TopBar(view: Shelf, switch: (Shelf) -> Unit) {
    Box(Modifier.fillMaxWidth().height(65.dp).padding(horizontal = 34.dp)) {
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(24.dp)) {
                val w = size.width
                val h = size.height
                fun layer(offset: Float, solid: Boolean) {
                    drawPath(Path().apply {
                        moveTo(0f, h * (.28f + offset))
                        lineTo(.5f*w, h * (.02f + offset))
                        lineTo(w, h * (.28f + offset))
                        lineTo(.5f*w, h * (.54f + offset))
                        close()
                    }, if (solid) Mint else Ink)
                }
                layer(.43f, true)
                layer(.36f, false)
                layer(.215f, true)
                layer(.145f, false)
                layer(0f, true)
            }
            Spacer(Modifier.width(8.dp))
            Text("ReDeck", fontSize = 20.sp, letterSpacing = (-.8).sp, fontWeight = FontWeight.ExtraBold)
        }
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Shoulder("L1") { switch(Shelf.entries[(view.ordinal + 2) % 3]) }
            Shelf.entries.forEach { tab ->
                val current = view == tab
                Box(Modifier.height(39.dp).clip(RoundedCornerShape(6.dp)).clickable { switch(tab) }
                    .padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text(tab.title, fontSize = 13.sp, color = if (current) Color.White else Pale,
                        fontWeight = if (current) FontWeight.ExtraBold else FontWeight.Medium)
                    if (current) Box(Modifier.align(Alignment.BottomCenter).width(22.dp).height(2.dp)
                        .background(Mint, CircleShape))
                }
            }
            Shoulder("R1") { switch(Shelf.entries[(view.ordinal + 1) % 3]) }
        }
        Status(Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun Status(modifier: Modifier) {
    val context = LocalContext.current
    val status by produceState("" to -1) {
        val battery = context.getSystemService(BatteryManager::class.java)
        while (true) {
            value = DateFormat.getTimeFormat(context).format(Date()) to
                (battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1)
            delay(15000)
        }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(status.first, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        if (status.second in 0..100) {
            Spacer(Modifier.width(11.dp))
            Canvas(Modifier.size(21.dp, 11.dp).semantics { contentDescription = "${status.second}% battery" }) {
                val h = size.height
                val w = size.width * .9f
                val pad = h * .21f
                drawRoundRect(Color.White, size = Size(w, h), cornerRadius = CornerRadius(pad),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(h * .1f))
                drawRect(Color.White, Offset(w + h * .13f, h * .3f), Size(h * .12f, h * .4f))
                drawRect(if (status.second < 15) Color.Red else Color.White, Offset(pad, pad),
                    Size((w - 2 * pad) * status.second / 100, h - 2 * pad))
            }
        }
    }
}

@Composable
private fun Shoulder(label: String, click: () -> Unit) {
    Box(Modifier.clickable(onClick = click).padding(5.dp)
        .border(1.dp, Pale.copy(.72f), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 1.dp)) {
        Text(label, color = Pale, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Welcome(view: Shelf, primary: () -> Unit) {
    val all = view == Shelf.All
    Text(when (view) {
        Shelf.All -> "Your games.\nOne deck."
        Shelf.Favorites -> "No favorites yet"
        Shelf.Recent -> "No recent games"
    }, fontWeight = FontWeight.ExtraBold, fontSize = if (all) 47.sp else 36.sp,
        lineHeight = 50.sp, letterSpacing = (-1.8).sp)
    Spacer(Modifier.height(14.dp))
    Text(when (view) {
        Shelf.All -> "Choose installed games and ports for your library."
        Shelf.Favorites -> "Press X on a game to keep it here."
        Shelf.Recent -> "Games you launch from ReDeck will appear here."
    }, fontSize = 14.sp, color = Pale)
    Spacer(Modifier.height(24.dp))
    Action(if (all) "Manage library" else "All games", primary)
}

@Composable
private fun Hero(game: Game, primary: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("ANDROID", color = Mint, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 2.sp)
        if (game.info.favorite) {
            Spacer(Modifier.width(9.dp))
            Icon(Icons.Default.Favorite, "Favorite game", tint = Mint, modifier = Modifier.size(13.dp))
        }
    }
    Spacer(Modifier.height(6.dp))
    if (game.info.logo != null) {
        AsyncImage(File(game.info.logo), game.title, Modifier.width(300.dp).height(82.dp),
            alignment = Alignment.CenterStart, contentScale = ContentScale.Fit)
    } else {
        val size = when {
            game.title.length < 16 -> 43
            game.title.length < 32 -> 35
            else -> 27
        }
        Text(game.title, fontSize = size.sp, lineHeight = (size + 4).sp, fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    Spacer(Modifier.height(18.dp))
    Action("Play", primary)
}

@Composable
private fun Action(title: String, primary: () -> Unit) {
    Row(Modifier.height(40.dp).clip(CircleShape).background(Mint).clickable(onClick = primary)
        .padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (title == "Manage library") Icons.Default.Add else Icons.Default.PlayArrow,
            null, tint = Ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(title, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

@Composable
fun Hint(button: String, label: String, action: () -> Unit) {
    Row(Modifier.height(38.dp).clickable(onClick = action), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(19.dp).background(Color.White.copy(.93f), CircleShape), Alignment.Center) {
            if (button == "≡") Icon(Icons.Default.Menu, null, tint = Ink, modifier = Modifier.size(13.dp))
            else Text(button, fontWeight = FontWeight.ExtraBold, color = Ink, fontSize = 11.sp)
        }
        Spacer(Modifier.width(7.dp))
        Text(label, fontSize = 12.sp, color = Color.White)
    }
}

@Composable
private fun ShelfRow(games: List<Game>, index: Int, animate: Boolean, select: (Int) -> Unit, manage: () -> Unit) {
    val scroll = rememberLazyListState()
    LaunchedEffect(index, games.size) {
        val anchor = (index - 1).coerceAtLeast(0)
        if (animate) scroll.animateScrollToItem(anchor) else scroll.scrollToItem(anchor)
    }
    LazyRow(state = scroll, contentPadding = PaddingValues(horizontal = 30.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        itemsIndexed(games, key = { _, game -> game.id }) { i, game ->
            val focused = i == index
            val scale by animateFloatAsState(if (focused) 1.05f else .94f, tween(if (animate) 150 else 0), label = "Tile")
            Box(Modifier.size(94.dp).scale(scale).clip(RoundedCornerShape(15.dp))
                .semantics { selected = focused; contentDescription = game.title }
                .clickable { select(i) }
                .then(if (focused) Modifier.border(2.dp, Mint, RoundedCornerShape(15.dp)) else Modifier)
                .padding(5.dp).clip(RoundedCornerShape(11.dp)).background(SurfaceColor)) {
                if (game.info.tile == null) TileIcon(game.app, Modifier.fillMaxSize())
                else AsyncImage(File(game.info.tile), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                if (!focused) Box(Modifier.fillMaxSize().background(Ink.copy(.2f)))
            }
        }
        item {
            Box(Modifier.padding(5.dp).size(78.dp).clip(RoundedCornerShape(11.dp))
                .background(Color.White.copy(.08f)).clickable(onClick = manage), Alignment.Center) {
                Icon(Icons.Default.Add, "Manage library", tint = Pale, modifier = Modifier.size(28.dp))
            }
        }
    }
}
