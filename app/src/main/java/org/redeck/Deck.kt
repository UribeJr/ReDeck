package org.redeck

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

private enum class Page(val title: String) {
    Home(""), Menu("Settings"), Audio("Audio"), Library("Manage library"), Options("Game options"),
    ArtMenu("Artwork"), Rename("Rename game"), About("About ReDeck")
}
private class Choice(val title: String, val value: String = "", val app: Installed? = null, val action: () -> Unit)
private fun <T> List<T>.cycle(value: T, delta: Int = 1) = get((indexOf(value) + delta).mod(size))
private val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-.'!".map { it.toString() }
private val commands = listOf("Space", "Delete", "Clear", "Case", "Save")

@Composable
fun Deck(
    library: Library, controls: Controls, play: (String) -> Unit,
    edit: (String, (Customization) -> Customization) -> Unit,
    configure: ((Settings) -> Settings) -> Unit, artwork: (String, Art, Boolean) -> Unit, exit: () -> Unit,
    sound: (Cue) -> Unit = {}, hasMusic: Boolean = false
) {
    val settings = library.settings
    var view by rememberSaveable { mutableStateOf(settings.initial) }
    var selected by rememberSaveable { mutableStateOf(settings.last) }
    var position by rememberSaveable { mutableIntStateOf(0) }
    // A shoulder button and confirm may arrive before the next rendered frame.
    val games by remember(library.apps, settings.order) {
        derivedStateOf { library.apps.shelf(view, settings.order) }
    }
    fun currentIndex() = games.indexOfFirst { it.id == selected }.takeIf { it >= 0 }
        ?: position.coerceAtMost(games.lastIndex)
    val index = currentIndex()
    fun currentGame() = games.getOrNull(currentIndex())
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var cursor by rememberSaveable { mutableIntStateOf(0) }
    var target by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf("") }
    var upper by rememberSaveable { mutableStateOf(true) }
    val confirm = if (settings.swap) "B" else "A"
    val cancel = if (settings.swap) "A" else "B"

    val audio by rememberUpdatedState(settings.audio)
    fun cue(effect: Cue) {
        if (audio.effects) sound(effect)
    }
    fun open(next: Page, row: Int = 0) { cursor = row; page = next }
    fun enter(next: Page) {
        cue(Cue.Confirm)
        open(next)
    }
    fun back() {
        cue(Cue.Back)
        when (page) {
            Page.Home -> if (view != Shelf.All) view = Shelf.All else exit()
            Page.About -> open(Page.Menu, 7)
            Page.Audio -> open(Page.Menu, 6)
            Page.Library -> open(Page.Home)
            Page.ArtMenu -> open(Page.Options, 1)
            Page.Rename -> open(Page.Options)
            else -> open(Page.Home)
        }
    }
    BackHandler { back() }

    fun select(i: Int) {
        if (i in games.indices) {
            if (i != currentIndex()) cue(Cue.Move)
            position = i
            selected = games[i].id
        }
    }
    LaunchedEffect(view, games) { select(currentIndex()) }
    fun switch(next: Shelf) {
        if (view != next) {
            cue(Cue.Snap)
            position = 0
            view = next
        }
    }
    fun primary() {
        val game = currentGame()
        when {
            game != null -> { cue(Cue.Launch); play(game.id) }
            view == Shelf.All -> enter(Page.Library)
            else -> switch(Shelf.All)
        }
    }
    fun favorite() {
        currentGame()?.let {
            cue(if (it.info.favorite) Cue.Back else Cue.Favorite)
            edit(it.id) { old -> old.copy(favorite = !old.favorite) }
        }
    }
    fun options() { currentGame()?.let { target = it.id; enter(Page.Options) } }

    val item = library.apps.find { it.id == target }
    LaunchedEffect(item, page) {
        if (item == null && page in listOf(Page.Rename, Page.ArtMenu, Page.Options)) open(Page.Home)
    }
    val renderedPage = page
    val rows = buildList {
        when (page) {
            Page.Menu -> {
                add(Choice("Manage library", "${library.apps.count { it.visible }} games") { open(Page.Library) })
                add(Choice("Theme", settings.theme.name) {
                    configure { it.copy(theme = ShelfTheme.entries.cycle(it.theme)) }
                })
                add(Choice("Default view", settings.initial.title) {
                    configure { it.copy(initial = Shelf.entries.cycle(it.initial)) }
                })
                add(Choice("Sort games", settings.order.title) {
                    configure { it.copy(order = Order.entries.cycle(it.order)) }
                })
                add(Choice("Confirm button", confirm) { configure { it.copy(swap = !it.swap) } })
                add(Choice("Animations", if (settings.animate) "On" else "Off") {
                    configure { it.copy(animate = !it.animate) }
                })
                add(Choice("Audio") { open(Page.Audio) })
                add(Choice("About ReDeck") { open(Page.About) })
            }
            Page.Audio -> {
                fun update(change: (AudioSettings) -> AudioSettings) {
                    configure { it.copy(audio = change(it.audio)) }
                }
                add(Choice("UI sounds", if (audio.effects) "On" else "Off") {
                    update { it.copy(effects = !it.effects) }
                })
                add(Choice("UI volume", audio.effectsVolume.name) {
                    update { it.copy(effectsVolume = Volume.entries.cycle(it.effectsVolume)) }
                })
                if (hasMusic) {
                    add(Choice("Background music", if (audio.music) "On" else "Off") {
                        update { it.copy(music = !it.music) }
                    })
                    add(Choice("Music volume", audio.musicVolume.name) {
                        update { it.copy(musicVolume = Volume.entries.cycle(it.musicVolume)) }
                    })
                }
            }
            Page.Library -> library.apps.forEach { entry ->
                add(Choice(entry.app.label, if (entry.visible) "Added" else "+ Add", entry.app) {
                    edit(entry.id) { it.copy(included = !(it.included ?: entry.app.game)) }
                })
            }
            Page.Options -> if (item != null) {
                add(Choice("Rename game") { draft = item.title; upper = true; open(Page.Rename) })
                add(Choice("Artwork") { open(Page.ArtMenu) })
                if (item.info.name != null) add(Choice("Restore original name") {
                    edit(item.id) { it.copy(name = null) }
                })
                add(Choice("Hide from library") {
                    edit(item.id) { it.copy(included = false) }
                    open(Page.Home)
                })
            }
            Page.ArtMenu -> if (item != null) Art.entries.forEach { type ->
                val hasArt = item.info.art(type) != null
                add(Choice(type.label, if (hasArt) "Replace" else "Import") { artwork(item.id, type, false) })
                if (hasArt) add(Choice("Remove ${type.label.lowercase()}") { artwork(item.id, type, true) })
            }
            Page.About -> add(Choice("Back to settings") { back() })
            else -> Unit
        }
    }
    val currentRows by rememberUpdatedState(rows)
    fun activate(row: Int) {
        val choice = currentRows.getOrNull(row) ?: return
        cursor = row
        // Back supplies its own cue. Muting effects should be silent immediately.
        if (page != Page.About && !(page == Page.Audio && row == 0)) cue(Cue.Confirm)
        choice.action()
    }
    fun type(i: Int) {
        if (i != 44) cue(if (i == 41 || i == 42) Cue.Back else Cue.Move)
        cursor = i
        when (i) {
            40 -> if (draft.length < 80) draft += " "
            41 -> if (draft.isNotEmpty()) draft = draft.substring(0, draft.offsetByCodePoints(draft.length, -1))
            42 -> draft = ""
            43 -> upper = !upper
            44 -> {
                val name = draft.trim().takeIf { it.isNotEmpty() && it != item?.app?.label }
                edit(target) { it.copy(name = name) }
                cue(Cue.Confirm)
                open(Page.Options)
            }
            else -> if (draft.length < 80) draft += if (upper) letters[i] else letters[i].lowercase()
        }
    }
    val active = cursor.coerceAtMost(rows.lastIndex)
    fun handle(raw: Press) {
        val key = when (raw) {
            Press.A -> if (settings.swap) Press.Back else Press.Enter
            Press.B -> if (settings.swap) Press.Enter else Press.Back
            else -> raw
        }
        if (key == Press.Back) return back()
        val before = cursor
        if (page == Page.Rename) {
            when (key) {
                Press.Left -> cursor = (cursor - 1).coerceAtLeast(0)
                Press.Right -> cursor = (cursor + 1).coerceAtMost(44)
                Press.Up -> cursor = if (cursor >= 40) 30 + (cursor - 40) * 2 else (cursor - 10).coerceAtLeast(0)
                Press.Down -> cursor = when (cursor) {
                    in 0..29 -> cursor + 10
                    in 30..39 -> 40 + (cursor - 30) / 2
                    else -> cursor
                }
                Press.X -> { val prev = cursor; type(41); cursor = prev }
                Press.Enter -> type(cursor)
                Press.Start -> type(44)
                else -> Unit
            }
        } else if (page != Page.Home) {
            if (page != renderedPage) return
            // Read live state for a D-pad move and confirm within the same frame.
            val row = cursor.coerceAtMost(rows.lastIndex)
            when (key) {
                Press.Up, Press.Previous -> cursor = (row - if (key == Press.Up) 1 else 6).coerceAtLeast(0)
                Press.Down, Press.Next -> cursor = (row + if (key == Press.Down) 1 else 6).coerceIn(0, rows.lastIndex.coerceAtLeast(0))
                Press.Enter -> activate(row)
                Press.Start -> { cue(Cue.Back); open(Page.Home) }
                else -> Unit
            }
        } else when (key) {
            Press.Left -> select(currentIndex() - 1)
            Press.Right -> select(currentIndex() + 1)
            Press.Previous -> switch(Shelf.entries.cycle(view, -1))
            Press.Next -> switch(Shelf.entries.cycle(view))
            Press.Enter -> primary()
            Press.X -> favorite()
            Press.Y -> options()
            Press.Start -> enter(Page.Menu)
            else -> Unit
        }
        if (page == renderedPage && cursor != before &&
            (key.direction || key == Press.Previous || key == Press.Next)) cue(Cue.Move)
    }
    SideEffect { controls.handle = ::handle }
    DisposableEffect(controls) { onDispose { controls.handle = {} } }

    BoxWithConstraints(Modifier.fillMaxSize().background(Ink)) {
        val density = minOf(constraints.maxHeight / 432f, constraints.maxWidth / 768f)
        CompositionLocalProvider(LocalDensity provides Density(density)) {
            ProvideTextStyle(androidx.compose.ui.text.TextStyle(fontFamily = Manrope,
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)) {
                Home(games, view, index, settings.theme, settings.animate, confirm, ::select, ::switch, ::primary,
                    ::favorite, ::options, { enter(Page.Menu) }, { enter(Page.Library) })
                if (page != Page.Home) {
                    val subtitle = when (page) {
                        Page.Library -> if (rows.isEmpty()) "No launchable apps found." else "Select installed apps to add or hide."
                        Page.Options, Page.ArtMenu -> item?.title
                        Page.Audio -> if (hasMusic) "Lofi Relaxing  •  VelarioMusic" else "No music bundled in this build."
                        Page.About -> "Your games. One deck.\n\nVersion 0.2.1  •  Free and open source\nAll library data stays on this device."
                        else -> null
                    }
                    Panel(page, subtitle, rows, active, confirm, cancel, ::back, ::activate) {
                        Keyboard(draft, upper, cursor, ::type)
                    }
                }
            }
        }
    }
}

@Composable
private fun Panel(page: Page, subtitle: String?, rows: List<Choice>, active: Int, confirm: String,
                  cancel: String, back: () -> Unit, activate: (Int) -> Unit, keyboard: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.56f)).clickable(onClick = back))
    Column(Modifier.fillMaxHeight().width(if (page == Page.Rename) 500.dp else 365.dp)
        .background(Ink).padding(23.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(page.title, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Hint(cancel, "Back", action = back)
        }
        if (subtitle != null) Text(subtitle, color = Pale, fontSize = 13.sp,
            modifier = Modifier.padding(top = 7.dp), maxLines = 5, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(16.dp))
        if (page == Page.Rename) keyboard()
        else key(page) {
            val scroll = rememberLazyListState()
            LaunchedEffect(active) {
                if (active >= 0 && scroll.layoutInfo.visibleItemsInfo.none {
                    it.index == active && it.offset >= 0 && it.offset + it.size <= scroll.layoutInfo.viewportEndOffset
                }) scroll.scrollToItem((active - 2).coerceAtLeast(0))
            }
            LazyColumn(Modifier.weight(1f), state = scroll, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                itemsIndexed(rows) { i, choice ->
                    val focused = i == active
                    Row(Modifier.fillMaxWidth().height(43.dp).clip(RoundedCornerShape(9.dp))
                        .background(if (focused) Mint else SurfaceColor)
                        .clickable { activate(i) }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        choice.app?.let { TileIcon(it, Modifier.size(29.dp)); Spacer(Modifier.width(10.dp)) }
                        Text(choice.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (focused) Ink else Color.White)
                        Text(choice.value, color = if (focused) Ink else Pale, fontSize = 12.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (active >= 0) Hint(confirm, "Select") { activate(active) }
                if (page == Page.Library) Text("L1 / R1   Page", color = Pale, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    }
}

@Composable
private fun Keyboard(draft: String, upper: Boolean, cursor: Int, type: (Int) -> Unit) {
    Text(draft.takeLast(36) + "▏", maxLines = 1, color = Mint, fontSize = 19.sp)
    Spacer(Modifier.height(12.dp))
    repeat(5) { r ->
        Row {
            repeat(if (r == 4) 5 else 10) { c ->
                val i = r * 10 + c
                val label = commands.getOrNull(i - 40) ?: if (upper) letters[i] else letters[i].lowercase()
                Box(Modifier.weight(1f).height(48.dp).padding(2.dp).clip(RoundedCornerShape(7.dp))
                    .background(if (i == cursor) Mint else SurfaceColor).clickable { type(i) }, Alignment.Center) {
                    Text(label, color = if (i == cursor) Ink else Color.White)
                }
            }
        }
    }
    Text("X   Delete      Start   Save", color = Pale, fontSize = 12.sp, modifier = Modifier.padding(top = 9.dp))
}
