package org.redeck

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class Page(val title: String) {
    Home(""), Menu("Settings"), Appearance("Appearance"), Themes("Choose a theme"),
    ControlsMenu("Controls"), Audio("Audio"), Library("Manage library"), Options("Game options"),
    ArtMenu("Artwork"), Workshop("Cartridge Workshop"), PortCard("Port Card"), Rename("Rename game"), About("About ReDeck")
}
private enum class PortField(val label: String, val limit: Int) { Link("Project link", 512), Notes("My notes", 500) }
private class Choice(
    val title: String, val value: String = "", val app: Installed? = null,
    val description: String? = null, val opensPage: Boolean = false, val action: () -> Unit
)
private val settingsSections = listOf(Page.Library, Page.Appearance, Page.ControlsMenu, Page.Audio, Page.About)
private val themeDescriptions = mapOf(
    "Graphite" to "Raised cartridges and your custom backgrounds",
    "Retro" to "A cream shelf with blue and orange accents",
    "Solo" to "One large cover with a thumbnail strip",
    "Prism" to "Ambient light takes its color from the cover",
    "Relay" to "The cartridge clicks into place when you play"
)
private fun <T> List<T>.cycle(value: T, delta: Int = 1) = get((indexOf(value) + delta).mod(size))
private val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-.'!".map { it.toString() }
private val commands = listOf("Space", "Delete", "Clear", "Case", "Save")

@Composable
fun Deck(
    library: Library, controls: Controls, play: (String) -> Unit,
    edit: (String, (Customization) -> Customization) -> Unit,
    configure: ((Settings) -> Settings) -> Unit, artwork: (String, Art, Boolean) -> Unit, exit: () -> Unit,
    sound: (Cue) -> Unit = {}, hasMusic: Boolean = false,
    saveLook: (String, WorkshopLook) -> Unit = { _, _ -> },
    externalDisplay: Boolean = false, activeWindow: Boolean = true, pulseIdleMillis: Long = 45_000L
) {
    val settings = library.settings
    val animate = settings.animate && android.animation.ValueAnimator.areAnimatorsEnabled()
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
    var pulse by remember { mutableStateOf(false) }
    var autoPulse by remember { mutableStateOf(false) }
    var activityTick by remember { mutableIntStateOf(0) }
    var relayTarget by remember { mutableStateOf<String?>(null) }
    val latestGames by rememberUpdatedState(games)
    val latestPlay by rememberUpdatedState(play)
    val latestActive by rememberUpdatedState(activeWindow)
    val pulseEligible = settings.pulseOnDisplay && externalDisplay && activeWindow
    LaunchedEffect(pulseEligible, page, games.isEmpty(), activityTick, pulse, relayTarget) {
        if (pulseEligible && page == Page.Home && games.isNotEmpty() && !pulse && relayTarget == null) {
            delay(pulseIdleMillis)
            autoPulse = true
            pulse = true
        }
    }
    LaunchedEffect(activeWindow, pulseEligible, games.isEmpty()) {
        if (!activeWindow || games.isEmpty() || (autoPulse && !pulseEligible)) {
            pulse = false
            autoPulse = false
        }
        if (!activeWindow) relayTarget = null
    }
    LaunchedEffect(relayTarget, activeWindow, settings.theme, animate) {
        val id = relayTarget ?: return@LaunchedEffect
        if (!activeWindow || settings.theme != ShelfTheme.Relay) { relayTarget = null; return@LaunchedEffect }
        if (animate) delay(RELAY_LAUNCH_MS)
        if (relayTarget == id) {
            relayTarget = null
            if (latestActive && latestGames.any { it.id == id }) latestPlay(id)
        }
    }
    fun noteActivity() { activityTick++ }
    fun wakePulse() { pulse = false; autoPulse = false; noteActivity() }
    fun enterPulse() {
        // Manual preview is available even without an external display.
        if (games.isEmpty()) return
        page = Page.Home
        autoPulse = false
        pulse = true
    }
    var cursor by rememberSaveable { mutableIntStateOf(0) }
    var libraryFromSettings by rememberSaveable { mutableStateOf(false) }
    var target by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf("") }
    var upper by rememberSaveable { mutableStateOf(true) }
    var portField by rememberSaveable { mutableStateOf<PortField?>(null) }
    var portDraft by rememberSaveable { mutableStateOf("") }
    var linkFailed by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    var look by remember { mutableStateOf<WorkshopLook?>(null) }
    var workshopNotice by remember { mutableStateOf("") }
    var pendingExport by remember { mutableStateOf<ByteArray?>(null) }
    var workshopBusy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && page == Page.Workshop && look != null) {
            workshopBusy = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        requireNotNull(context.contentResolver.openInputStream(uri)).use {
                            LookFile.validateCover(LookFile.readBytes(it, LookFile.maxCover))
                        }
                    }
                    if (page == Page.Workshop) {
                        look = look?.copy(cover = bytes)
                        workshopNotice = "Cover preview. Save look to apply."
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { workshopNotice = "Choose a PNG, JPEG, or WebP cover up to 6 MB." }
                finally { workshopBusy = false }
            }
        }
    }
    val lookPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && page == Page.Workshop && look != null) {
            workshopBusy = true
            scope.launch {
                try {
                    val imported = withContext(Dispatchers.IO) {
                        requireNotNull(context.contentResolver.openInputStream(uri)).use(LookFile::decode)
                    }
                    if (page == Page.Workshop) {
                        look = imported
                        workshopNotice = "Imported preview. Save look to apply to this game."
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { workshopNotice = "Couldn’t read that ReDeck look. Nothing changed." }
                finally { workshopBusy = false }
            }
        }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val bytes = pendingExport
        pendingExport = null
        if (uri != null && bytes != null) {
            workshopBusy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                    }
                    workshopNotice = "Look exported."
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { workshopNotice = "Couldn’t write that look file." }
                finally { workshopBusy = false }
            }
        }
    }
    fun chooseDocument(launch: () -> Unit) {
        if (workshopBusy) return
        try { launch() } catch (_: android.content.ActivityNotFoundException) {
            pendingExport = null
            workshopNotice = "No file picker is available."
        }
    }
    fun exportLook(game: Game, current: WorkshopLook) {
        if (workshopBusy) return
        workshopBusy = true
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    val localCover = current.cover ?: game.info.tile?.let { path ->
                        File(path).inputStream().use { LookFile.readBytes(it, LookFile.maxCover) }
                    }
                    LookFile.encode(current.copy(cover = localCover))
                }
                if (page == Page.Workshop) {
                    workshopBusy = false
                    pendingExport = bytes
                    chooseDocument { exportPicker.launch("cartridge.redeck-look.json") }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { workshopNotice = "Use a PNG, JPEG, or WebP cover up to 6 MB before exporting." }
            finally { workshopBusy = false }
        }
    }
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
    fun enterLibrary() {
        libraryFromSettings = false
        enter(Page.Library)
    }
    fun back() {
        cue(Cue.Back)
        when (page) {
            Page.Home -> if (view != Shelf.All) view = Shelf.All else exit()
            Page.Appearance, Page.ControlsMenu, Page.Audio, Page.About ->
                open(Page.Menu, settingsSections.indexOf(page))
            Page.Themes -> open(Page.Appearance)
            Page.Library -> if (libraryFromSettings) open(Page.Menu) else open(Page.Home)
            Page.ArtMenu -> open(Page.Options, 1)
            Page.PortCard -> open(Page.Options, 2)
            Page.Workshop -> if (!workshopBusy) { look = null; open(Page.Options, 3) }
            Page.Rename -> open(Page.Options)
            else -> open(Page.Home)
        }
    }
    BackHandler {
        when {
            pulse -> wakePulse()
            relayTarget != null -> relayTarget = null
            else -> back()
        }
    }

    fun select(i: Int) {
        if (relayTarget != null || pulse) return
        noteActivity()
        if (i in games.indices) {
            if (i != currentIndex()) cue(Cue.Move)
            position = i
            selected = games[i].id
        }
    }
    LaunchedEffect(view, games) { select(currentIndex()) }
    fun switch(next: Shelf) {
        if (relayTarget != null || pulse) return
        noteActivity()
        if (view != next) {
            cue(Cue.Snap)
            position = 0
            view = next
        }
    }
    fun primary() {
        if (!activeWindow || relayTarget != null || pulse) return
        noteActivity()
        val game = currentGame()
        when {
            game != null -> {
                cue(Cue.Launch)
                if (settings.theme == ShelfTheme.Relay && animate) relayTarget = game.id else play(game.id)
            }
            view == Shelf.All -> enterLibrary()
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
        if (item == null && page in listOf(Page.Rename, Page.ArtMenu, Page.Options, Page.PortCard, Page.Workshop)) {
            portField = null
            linkFailed = false
            open(Page.Home)
        }
    }
    val reference = item?.let { portReference(it.id) }
    val projectLink = item?.info?.projectUrl?.let(::safeProjectLink) ?: reference?.url
    LaunchedEffect(page, look) { if (page == Page.Workshop && look == null) open(Page.Options, 3) }
    val renderedPage = page
    val rows = buildList {
        when (page) {
            Page.Menu -> {
                add(Choice(Page.Library.title, "${library.apps.count { it.visible }} games",
                    description = "Add or hide installed apps", opensPage = true) {
                    libraryFromSettings = true
                    open(Page.Library)
                })
                add(Choice(Page.Appearance.title, settings.theme.name,
                    description = "Themes, motion and Pulse", opensPage = true) { open(Page.Appearance) })
                add(Choice(Page.ControlsMenu.title, description = "Buttons, startup shelf and sorting",
                    opensPage = true) { open(Page.ControlsMenu) })
                add(Choice(Page.Audio.title, description = "Menu sounds and background music",
                    opensPage = true) { open(Page.Audio) })
                add(Choice(Page.About.title, description = "Version and local data",
                    opensPage = true) { open(Page.About) })
            }
            Page.Appearance -> {
                add(Choice("Theme", settings.theme.name, opensPage = true) {
                    open(Page.Themes, settings.theme.ordinal)
                })
                add(Choice("Animations", if (settings.animate) "On" else "Off") {
                    configure { it.copy(animate = !it.animate) }
                })
                add(Choice("Pulse on external display", if (settings.pulseOnDisplay) "On" else "Off") {
                    configure { it.copy(pulseOnDisplay = !it.pulseOnDisplay) }
                })
                add(Choice("Preview Pulse", opensPage = games.isNotEmpty(),
                    description = if (games.isEmpty()) "Open a shelf with games to preview" else null) {
                    enterPulse()
                })
            }
            Page.Themes -> ShelfTheme.entries.forEach { theme ->
                add(Choice(theme.name, if (settings.theme == theme) "In use" else "",
                    description = themeDescriptions[theme.name]) {
                    configure { it.copy(theme = theme) }
                    open(Page.Appearance)
                })
            }
            Page.ControlsMenu -> {
                add(Choice("Confirm button", confirm) { configure { it.copy(swap = !it.swap) } })
                add(Choice("Default view", settings.initial.title) {
                    configure { it.copy(initial = Shelf.entries.cycle(it.initial)) }
                })
                add(Choice("Sort games", settings.order.title) {
                    configure { it.copy(order = Order.entries.cycle(it.order)) }
                })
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
                add(Choice("Port Card") { linkFailed = false; open(Page.PortCard) })
                add(Choice("Cartridge Workshop") {
                    look = WorkshopLook(ShellColor.read(item.info.shell), CoverCrop.read(item.info.crop))
                    workshopNotice = ""
                    open(Page.Workshop)
                })
                if (item.info.name != null) add(Choice("Restore original name") {
                    edit(item.id) { it.copy(name = null) }
                })
                add(Choice("Hide from library") {
                    edit(item.id) { it.copy(included = false) }
                    open(Page.Home)
                })
            }
            Page.Workshop -> if (item != null) {
                look?.let { current ->
                    add(Choice("Shell color", current.shell.label) {
                        if (!workshopBusy) look = look?.let { it.copy(shell = ShellColor.entries.cycle(it.shell)) }
                    })
                    add(Choice("Cover crop", current.crop.label) {
                        if (!workshopBusy) look = look?.let { it.copy(crop = CoverCrop.entries.cycle(it.crop)) }
                    })
                    add(Choice("Choose cover") { chooseDocument { coverPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp")) } })
                    add(Choice("Import look") { chooseDocument { lookPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) } })
                    add(Choice("Export look") { exportLook(item, current) })
                    add(Choice("Save look") {
                        if (!workshopBusy) {
                            saveLook(item.id, current)
                            look = null
                            open(Page.Options, 3)
                        }
                    })
                }
            }
            Page.PortCard -> if (item != null) {
                projectLink?.let { url ->
                    add(Choice(if (item.info.projectUrl == null) "Open release notes" else "Open project link") {
                        linkFailed = runCatching { uriHandler.openUri(url) }.isFailure
                    })
                }
                add(Choice(if (item.info.projectUrl == null) "Add project link" else "Edit project link") {
                    portDraft = item.info.projectUrl.orEmpty()
                    portField = PortField.Link
                })
                add(Choice(if (item.info.portNotes.isNullOrBlank()) "Add my notes" else "Edit my notes") {
                    portDraft = item.info.portNotes.orEmpty()
                    portField = PortField.Notes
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
    val details = if (page == Page.PortCard && item != null) buildList {
        add("ON THIS DEVICE" to item.app.buildLabel())
        if (reference != null) add("PROJECT REFERENCE · " + reference.checked to
            (reference.release + "\n" + reference.note))
        item.info.projectUrl?.let { add("PROJECT LINK" to it) }
        item.info.portNotes?.let { add("MY NOTES · ON THIS DEVICE" to it) }
        if (linkFailed) add("LINK COULDN’T OPEN" to "No browser was available for this link.")
    } else emptyList()
    val lastRow = rows.size + details.size - 1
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
    val active = cursor.coerceAtMost(lastRow)
    fun handle(raw: Press) {
        noteActivity()
        if (pulse) { wakePulse(); return }
        if (portField != null) return
        val key = when (raw) {
            Press.A -> if (settings.swap) Press.Back else Press.Enter
            Press.B -> if (settings.swap) Press.Enter else Press.Back
            else -> raw
        }
        if (relayTarget != null) {
            if (key == Press.Back) relayTarget = null
            return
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
            val row = cursor.coerceAtMost(lastRow)
            when (key) {
                Press.Up, Press.Previous -> cursor = (row - if (key == Press.Up) 1 else 6).coerceAtLeast(0)
                Press.Down, Press.Next -> cursor = (row + if (key == Press.Down) 1 else 6).coerceIn(0, lastRow.coerceAtLeast(0))
                Press.Enter -> activate(row)
                Press.Start -> { if (page == Page.Workshop) back() else { cue(Cue.Back); open(Page.Home) } }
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
                Home(games, view, index, settings.theme, animate, confirm, ::select, ::switch, ::primary,
                    ::favorite, ::options, { enter(Page.Menu) }, ::enterLibrary, relayTarget != null)
                if (relayTarget != null) Box(Modifier.fillMaxSize().clickable { relayTarget = null })
                if (pulse) PulseStage(games, index, animate, ::wakePulse)
                if (page != Page.Home) {
                    val subtitle = when (page) {
                        Page.Library -> if (rows.isEmpty()) "No launchable apps found." else "Select installed apps to add or hide."
                        Page.Menu -> "Choose what you want to change."
                        Page.Appearance -> "Make ReDeck look and move the way you like."
                        Page.Themes -> "Same games and cover art in every theme."
                        Page.ControlsMenu -> "Change how the shelf starts and how you move through it."
                        Page.Options, Page.ArtMenu, Page.PortCard -> item?.title
                        Page.Audio -> if (hasMusic) "Lofi Relaxing  •  VelarioMusic" else "No music bundled in this build."
                        Page.About -> "Your games. One deck.\n\nVersion 0.4.0  •  Free and open source\nAll library data stays on this device."
                        else -> null
                    }
                    Panel(page, subtitle, rows, active, confirm, cancel, ::back, ::activate,
                        details = details) {
                        Keyboard(draft, upper, cursor, ::type)
                    }
                    if (page == Page.Workshop && item != null) {
                        look?.let { current ->
                            Column(Modifier.align(Alignment.CenterEnd).width(295.dp).padding(20.dp)
                                .clip(RoundedCornerShape(16.dp)).background(Ink).padding(15.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("CARTRIDGE PREVIEW", color = Mint, fontSize = 11.sp, letterSpacing = 1.sp)
                                Spacer(Modifier.height(10.dp))
                                Cartridge(item, settings.theme, 154.dp, focused = true, draft = current)
                                Spacer(Modifier.height(10.dp))
                                Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 17.sp)
                                Text(if (workshopBusy) "Working…" else workshopNotice.ifBlank {
                                    "Save to apply. Exports include the cover, not games, saves, or notes."
                                }, color = Pale, fontSize = 12.sp, modifier = Modifier.padding(top = 7.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    portField?.let { field ->
        val invalid = field == PortField.Link && portDraft.isNotBlank() && safeProjectLink(portDraft) == null
        AlertDialog(
            onDismissRequest = { portField = null },
            title = { Text(field.label) },
            text = { OutlinedTextField(portDraft, { if (it.length <= field.limit) portDraft = it },
                singleLine = field == PortField.Link, maxLines = if (field == PortField.Link) 1 else 5,
                label = { Text(if (field == PortField.Link) "HTTPS URL" else "Private device notes") },
                isError = invalid,
                supportingText = if (invalid) { { Text("Enter an HTTPS link without credentials.") } } else null,
                modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(enabled = !invalid, onClick = {
                item?.let { game ->
                    val value = portDraft.trim()
                    edit(game.id) { old -> if (field == PortField.Link) old.copy(projectUrl = safeProjectLink(value))
                        else old.copy(portNotes = value.ifBlank { null }) }
                }
                portField = null
                linkFailed = false
            }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { portField = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Panel(page: Page, subtitle: String?, rows: List<Choice>, active: Int, confirm: String,
                  cancel: String, back: () -> Unit, activate: (Int) -> Unit,
                  details: List<Pair<String, String>>, keyboard: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.56f)).clickable(onClick = back))
    val inSettings = page == Page.Menu || page == Page.Themes || page in settingsSections
    val width = when {
        page == Page.Rename || page == Page.PortCard -> 500.dp
        inSettings -> 398.dp
        else -> 365.dp
    }
    Column(Modifier.fillMaxHeight().width(width).background(Ink).padding(23.dp)) {
        val breadcrumb = when (page) {
            Page.Themes -> "SETTINGS / APPEARANCE"
            Page.Appearance, Page.ControlsMenu, Page.Audio, Page.About -> "SETTINGS"
            else -> null
        }
        if (breadcrumb != null) Text(breadcrumb, color = Mint, fontSize = 10.sp, letterSpacing = 1.2.sp)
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
            // Keep action focus independent of the informational blocks.
            LaunchedEffect(active) {
                if (active >= 0 && scroll.layoutInfo.visibleItemsInfo.none {
                    it.index == active && it.offset >= 0 && it.offset + it.size <= scroll.layoutInfo.viewportEndOffset
                }) scroll.scrollToItem(if (page == Page.PortCard) active else (active - 2).coerceAtLeast(0))
            }
            LazyColumn(Modifier.weight(1f), state = scroll, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                itemsIndexed(rows) { i, choice ->
                    val focused = i == active
                    val foreground = if (focused) Ink else Color.White
                    val secondary = if (focused) Ink.copy(alpha = .8f) else Pale
                    Row(Modifier.fillMaxWidth().height(if (choice.description == null) 43.dp else 44.dp)
                        .clip(RoundedCornerShape(9.dp)).background(if (focused) Mint else SurfaceColor)
                        .clickable { activate(i) }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        choice.app?.let { TileIcon(it, Modifier.size(29.dp)); Spacer(Modifier.width(10.dp)) }
                        Column(Modifier.weight(1f)) {
                            Text(choice.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = foreground)
                            choice.description?.let {
                                Text(it, color = secondary, fontSize = 11.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (choice.value.isNotEmpty()) Text(choice.value, color = secondary, fontSize = 12.sp,
                            modifier = Modifier.padding(start = 8.dp))
                        if (choice.opensPage) Text("›", color = foreground, fontSize = 18.sp,
                            modifier = Modifier.padding(start = 8.dp))
                    }
                }
                itemsIndexed(details) { i, (label, value) ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                        .background(if (active == rows.size + i) SurfaceColor else Ink)
                        .padding(horizontal = 12.dp, vertical = 5.dp)) {
                        Text(label, color = Mint, fontSize = 11.sp, letterSpacing = 1.sp)
                        Text(value, color = Color.White, lineHeight = 19.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (active in rows.indices) Hint(confirm, "Select") { activate(active) }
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
