package org.redeck

import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File
import java.util.Date

@Composable
private fun TopBar(theme: ShelfTheme, view: Shelf, switch: (Shelf) -> Unit) {
    val retro = theme == ShelfTheme.Retro
    Box(Modifier.fillMaxWidth().height(65.dp).padding(horizontal = 34.dp)) {
        if (retro) HorizontalDivider(Modifier.align(Alignment.BottomCenter), color = RetroNavy)
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(24.dp)) {
                val w = size.width
                val h = size.height
                fun layer(offset: Float, color: Color) {
                    drawPath(Path().apply {
                        moveTo(0f, h * (.28f + offset))
                        lineTo(.5f*w, h * (.02f + offset))
                        lineTo(w, h * (.28f + offset))
                        lineTo(.5f*w, h * (.54f + offset))
                        close()
                    }, color)
                }
                val gap = if (retro) RetroCream else Ink
                layer(.43f, if (retro) RetroGold else theme.accent)
                layer(.36f, gap)
                layer(.215f, if (retro) RetroOrange else theme.accent)
                layer(.145f, gap)
                layer(0f, theme.accent)
            }
            Spacer(Modifier.width(8.dp))
            Text("ReDeck", fontSize = 20.sp, letterSpacing = (-.8).sp, fontWeight = FontWeight.ExtraBold)
        }
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Shoulder(theme.secondary, "L1") { switch(Shelf.entries[(view.ordinal + 2) % 3]) }
            Shelf.entries.forEach { tab ->
                val current = view == tab
                Box(Modifier.height(39.dp).clip(RoundedCornerShape(6.dp)).clickable { switch(tab) }
                    .padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text(tab.title, fontSize = 14.sp, color = if (!current) theme.secondary else if (retro) RetroBlue else theme.foreground,
                        fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal)
                    if (current) Box(Modifier.align(Alignment.BottomCenter).width(if (retro) 50.dp else 22.dp).height(if (retro) 3.dp else 2.dp)
                        .background(theme.accent, CircleShape))
                }
            }
            Shoulder(theme.secondary, "R1") { switch(Shelf.entries[(view.ordinal + 1) % 3]) }
        }
        Status(theme.foreground, Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun Status(color: Color, modifier: Modifier) {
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
        Text(status.first, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        if (status.second in 0..100) {
            Spacer(Modifier.width(11.dp))
            Canvas(Modifier.size(21.dp, 11.dp).semantics { contentDescription = "${status.second}% battery" }) {
                val h = size.height
                val w = size.width * .9f
                val pad = h * .21f
                drawRoundRect(color, size = Size(w, h), cornerRadius = CornerRadius(pad),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(h * .1f))
                drawRect(color, Offset(w + h * .13f, h * .3f), Size(h * .12f, h * .4f))
                drawRect(if (status.second < 15) Color.Red else color, Offset(pad, pad),
                    Size((w - 2 * pad) * status.second / 100, h - 2 * pad))
            }
        }
    }
}

@Composable
private fun Shoulder(secondary: Color, label: String, click: () -> Unit) {
    Box(Modifier.clickable(onClick = click).padding(5.dp)
        .border(1.dp, secondary.copy(.72f), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 1.dp)) {
        Text(label, color = secondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Home(games: List<Game>, view: Shelf, index: Int, theme: ShelfTheme, animate: Boolean, confirm: String,
         select: (Int) -> Unit, switch: (Shelf) -> Unit, primary: () -> Unit,
         favorite: () -> Unit, options: () -> Unit, menu: () -> Unit, manage: () -> Unit,
         relayLoading: Boolean = false) {
    val game = games.getOrNull(index)
    val graphite = theme == ShelfTheme.Graphite
    when (theme) {
        ShelfTheme.Graphite -> Backdrop(game, animate)
        ShelfTheme.Retro -> Box(Modifier.fillMaxSize().background(RetroCream))
        ShelfTheme.Solo -> SoloBackdrop(game)
        ShelfTheme.Prism -> PrismBackdrop(game, animate)
        ShelfTheme.Relay -> Box(Modifier.fillMaxSize().background(Color(0xFF131419)))
    }
    ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal, color = theme.foreground)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
            TopBar(theme, view, switch)
            val count = (index + 1).toString().padStart(2, '0') + "  /  " + games.size.toString().padStart(2, '0')
            val shelf: @Composable () -> Unit = {
                ShelfRow(games, index, theme, animate, select, if (game == null) primary else manage)
            }
            when (theme) {
                ShelfTheme.Graphite -> {
                    Box(Modifier.weight(1f).padding(start = 33.dp).width(378.dp), Alignment.CenterStart) {
                        Heading(game, view, theme)
                    }
                    if (game != null) shelf()
                }
                ShelfTheme.Retro -> {
                    shelf()
                    Row(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 33.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Heading(game, view, theme) }
                        Column(horizontalAlignment = Alignment.End) {
                            RetroStripes()
                            if (game != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(count, color = RetroBlue, fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                ShelfTheme.Prism, ShelfTheme.Relay -> {
                    ModernShelf(games, index, theme, animate, relayLoading, select,
                        Modifier.weight(1f)) { Heading(game, view, theme, showPlatform = false) }
                }
                ShelfTheme.Solo -> {
                    Row(Modifier.fillMaxWidth().weight(1f).padding(start = 49.dp, end = 27.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(if (game == null) Modifier.clickable(onClick = primary) else Modifier) {
                            Cartridge(game, theme, 234.dp)
                        }
                        Spacer(Modifier.width(52.dp))
                        Column(Modifier.weight(1f)) {
                            Box(Modifier.padding(horizontal = 6.dp)) { Heading(game, view, theme) }
                            if (game != null) {
                                Box(Modifier.align(Alignment.End).padding(top = 18.dp, end = 6.dp)) {
                                    Count(count, theme)
                                }
                                shelf()
                            }
                        }
                    }
                }
            }
            if (theme == ShelfTheme.Solo) HorizontalDivider(Modifier.padding(horizontal = 33.dp),
                color = theme.foreground.copy(.15f))
            Row(Modifier.fillMaxWidth().height(61.dp)
                .background(if (theme == ShelfTheme.Retro) RetroNavy else Color.Transparent)
                .padding(horizontal = 33.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(23.dp)) {
                if (game != null && graphite) {
                    Count(count, theme)
                    Spacer(Modifier.weight(1f))
                }
                val action = when {
                    game != null -> "Play"
                    view == Shelf.All -> "Manage library"
                    else -> "All games"
                }
                Hint(confirm, action, theme, true, primary)
                if (!graphite || game == null) Spacer(Modifier.weight(1f))
                if (game != null) {
                    Hint("X", if (game.info.favorite) "Unfavorite" else "Favorite", theme, action = favorite)
                    Hint("Y", "Options", theme, action = options)
                }
                Hint("≡", "Menu", theme, action = menu)
            }
        }
    }
}

@Composable
private fun Count(count: String, theme: ShelfTheme) {
    Text(count, color = theme.secondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
}

@Composable
private fun Heading(game: Game?, view: Shelf, theme: ShelfTheme, showPlatform: Boolean = true) {
    val light = theme == ShelfTheme.Retro
    val weight = when (theme) {
        ShelfTheme.Graphite -> FontWeight.Medium
        ShelfTheme.Retro -> FontWeight.Black
        ShelfTheme.Solo -> FontWeight.Normal
        ShelfTheme.Prism, ShelfTheme.Relay -> FontWeight.ExtraBold
    }
    Column {
        if (game == null) {
            Text(when (view) {
                Shelf.All -> if (theme == ShelfTheme.Graphite) "Your games.\nOne deck." else "Your first game"
                Shelf.Favorites -> "No favorites yet"
                Shelf.Recent -> "No recent games"
            }, fontWeight = weight, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-1.4).sp)
            Spacer(Modifier.height(9.dp))
            Text(when (view) {
                Shelf.All -> "Choose installed games to fill your shelf."
                Shelf.Favorites -> "Press X on a game to keep it here."
                Shelf.Recent -> "Games you launch from ReDeck will appear here."
            }, fontSize = 15.sp, color = theme.secondary)
            return@Column
        }
        val tag = if (light) theme.secondary else theme.accent
        if (showPlatform) Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ANDROID", color = tag, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 1.7.sp)
            if (game.info.favorite) {
                Spacer(Modifier.width(9.dp))
                Icon(Icons.Default.Favorite, "Favorite game", tint = if (light) RetroOrange else tag, modifier = Modifier.size(13.dp))
            }
        }
        Spacer(Modifier.height(5.dp))
        if (game.info.logo != null) {
            AsyncImage(File(game.info.logo), game.title, Modifier.width(300.dp).height(68.dp),
                alignment = Alignment.CenterStart, contentScale = ContentScale.Fit)
        } else {
            val size = when {
                game.title.length < 16 -> if (light) 42 else 46
                game.title.length < 32 -> 32
                else -> 25
            }
            Text(game.title, fontSize = size.sp, lineHeight = (size + 3).sp, fontWeight = weight,
                fontFamily = if (theme == ShelfTheme.Solo) Manrope else FontFamily.SansSerif,
                letterSpacing = if (theme == ShelfTheme.Solo) (-.012).em else (-.028).em, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun Hint(button: String, label: String, theme: ShelfTheme = ShelfTheme.Graphite,
         highlighted: Boolean = false, action: () -> Unit) {
    val retro = theme == ShelfTheme.Retro
    val key = if (retro) RetroNavy else Ink
    val fill = if (!highlighted) Color.White else if (retro) RetroGold else theme.accent
    Row(Modifier.height(42.dp).clickable(onClick = action), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(19.dp).background(fill, CircleShape),
            Alignment.Center) {
            if (button == "≡") Icon(Icons.Default.Menu, null, tint = key, modifier = Modifier.size(13.dp))
            else Text(button, fontWeight = FontWeight.Bold, color = key, fontSize = 11.sp)
        }
        Spacer(Modifier.width(7.dp))
        Text(label, color = Color.White, fontSize = if (highlighted) 15.sp else 13.sp,
            fontWeight = if (retro) FontWeight.Bold else FontWeight.Normal)
    }
}
