package org.redeck

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import java.io.File

internal val ShelfTheme.accent get() =
    if (this == ShelfTheme.Retro) RetroBlue else Color(0xFF79F1CB)
internal val ShelfTheme.foreground get() = if (this == ShelfTheme.Retro) RetroNavy else Color.White
internal val ShelfTheme.secondary get() =
    if (this == ShelfTheme.Retro) Color(0xFF52596C) else Color(0xFFD7DBDD)

@Composable
internal fun Label(game: Game?, modifier: Modifier, theme: ShelfTheme, previewCover: ByteArray? = null,
                  draftCrop: CoverCrop? = null, tint: Color? = null) {
    val tile = game?.info?.tile
    val crop = draftCrop ?: CoverCrop.read(game?.info?.crop)
    Box(modifier.clipToBounds().background((tint ?: theme.foreground).copy(.22f)), Alignment.Center) {
        if (tile != null || previewCover != null) {
            AsyncImage(previewCover ?: tile?.let(::File), null,
                Modifier.matchParentSize().graphicsLayer { scaleX = crop.zoom; scaleY = crop.zoom },
                contentScale = if (crop == CoverCrop.Fit) ContentScale.Fit else ContentScale.Crop,
                error = painterResource(R.drawable.ic_deck))
        } else if (game == null) Icon(Icons.Default.Add, null, Modifier.fillMaxSize(.23f), tint = theme.foreground)
        else TileIcon(game.app, Modifier.fillMaxSize(.62f).clearAndSetSemantics {})
    }
}

// The shell artwork uses a 240 x 280 face with a transparent margin for the shadow.
// Size the print and focus outline relative to the face so they scale as a unit.
@Composable
internal fun Cartridge(game: Game?, theme: ShelfTheme, width: Dp, focused: Boolean = false, draft: WorkshopLook? = null) {
    val unit = width / 240
    val shell = when (theme) {
        ShelfTheme.Graphite -> R.drawable.cartridge_graphite
        ShelfTheme.Retro -> null
        ShelfTheme.Solo, ShelfTheme.Prism, ShelfTheme.Relay -> R.drawable.cartridge_solo
    }
    val custom = (draft?.shell ?: ShellColor.read(game?.info?.shell)).argb?.let { Color(it) }
    Box(Modifier.size(width, unit * 280), contentAlignment = Alignment.Center) {
        if (shell == null || custom != null) RetroShell(focused, custom)
        else Image(painterResource(shell), null, Modifier.requiredSize(unit * 288, unit * 330),
            contentScale = ContentScale.FillBounds)
        Label(game, Modifier.offset(y = unit * 5).size(unit * 212).clip(RoundedCornerShape(unit * 5)), theme, draft?.cover, draft?.crop, custom)
        if (focused && shell != null) Canvas(Modifier.matchParentSize()) {
            val gap = 4.dp.toPx()
            val right = size.width + gap
            val bottom = size.height + gap
            val cut = size.width * .14f
            val radius = 8.dp.toPx()
            drawPath(Path().apply {
                moveTo(radius, -gap)
                lineTo(right - cut, -gap)
                lineTo(right, cut - gap)
                lineTo(right, bottom - radius)
                quadraticTo(right, bottom, right - radius, bottom)
                lineTo(radius, bottom)
                quadraticTo(-gap, bottom, -gap, bottom - radius)
                lineTo(-gap, radius)
                quadraticTo(-gap, -gap, radius, -gap)
                close()
            }, theme.accent, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun ShelfRow(games: List<Game>, index: Int, theme: ShelfTheme, animate: Boolean,
                      select: (Int) -> Unit, manage: () -> Unit) {
    val solo = theme == ShelfTheme.Solo
    val light = theme == ShelfTheme.Retro
    val margin = if (solo) 6.dp else 33.dp
    val height = when (theme) {
        ShelfTheme.Graphite -> 164.dp
        ShelfTheme.Retro -> 204.dp
        ShelfTheme.Solo, ShelfTheme.Prism, ShelfTheme.Relay -> 78.dp
    }
    val scroll = rememberLazyListState()
    LaunchedEffect(index, games.size, theme, animate) {
        val anchor = (index - 1).coerceAtLeast(0)
        if (animate) scroll.animateScrollToItem(anchor) else scroll.scrollToItem(anchor)
    }
    Box(Modifier.fillMaxWidth().height(height)) {
        if (light) RetroShelf(Modifier.matchParentSize())
        if (games.isEmpty()) {
            Box(Modifier.padding(start = margin, top = 11.dp).clickable(onClick = manage)) {
                Cartridge(null, theme, 138.dp, focused = true)
            }
            Box(Modifier.align(Alignment.BottomStart).offset(margin, (-11).dp)
                .size(138.dp, 4.dp).background(theme.accent, RoundedCornerShape(2.dp)))
            return@Box
        }
        LazyRow(state = scroll, contentPadding = PaddingValues(horizontal = margin),
            horizontalArrangement = Arrangement.spacedBy(if (solo) 13.dp else if (light) 25.dp else 19.dp),
            verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(games, key = { _, game -> game.id }) { i, game ->
                val focused = i == index
                val lift by animateFloatAsState(if (focused) 1f else 0f,
                    tween(if (animate) 100 else 0), label = "Lift")
                val item = Modifier.fillParentMaxHeight().semantics {
                    selected = focused
                    contentDescription = game.title
                }.clickable { select(i) }
                if (solo) {
                    Box(item.width(54.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.offset { IntOffset(0, (-6.dp * lift).roundToPx()) }) {
                            val thumb = Modifier.size(54.dp).clip(RoundedCornerShape(4.dp))
                            Label(game, thumb, theme, tint = ShellColor.read(game.info.shell).argb?.let { Color(it) })
                            if (focused) Box(Modifier.align(Alignment.Center).requiredSize(64.dp)
                                .border(2.dp, theme.accent, RoundedCornerShape(8.dp)))
                        }
                    }
                } else {
                    val width = if (light) 131.dp + 7.dp * lift else 98.dp + 17.dp * lift
                    Box(item.width(width), Alignment.TopCenter) {
                        val top = if (light) 39.dp else 38.dp
                        Box(Modifier.offset { IntOffset(0, (top - 28.dp * lift).roundToPx()) }) {
                            Cartridge(game, theme, width, focused)
                        }
                        if (focused && light) Box(Modifier.align(Alignment.BottomCenter).offset(y = (-11).dp)
                            .fillMaxWidth().height(4.dp).background(theme.accent, RoundedCornerShape(2.dp)))
                    }
                }
            }
            item {
                Box(Modifier.size(if (solo) 54.dp else 90.dp).clip(RoundedCornerShape(8.dp))
                    .background(theme.foreground.copy(.08f)).clickable(onClick = manage), Alignment.Center) {
                    Icon(Icons.Default.Add, "Manage library", tint = theme.secondary, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}
