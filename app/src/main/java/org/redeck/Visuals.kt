package org.redeck

import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.*
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

val Ink = Color(0xFF0B0D10)
val Mint = Color(0xFF68F5C0)
val Pale = Color(0xFFC1CBD2)
val SurfaceColor = Color(0xFF20262C)

@OptIn(ExperimentalTextApi::class)
val Manrope = FontFamily(*listOf(400, 500, 600, 700, 800).map {
    Font(R.font.manrope, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
}.toTypedArray())

private data class IconData(val bitmap: ImageBitmap, val tint: Color)
private val cache = LruCache<Installed, IconData>(48)

@Composable
private fun icon(app: Installed): IconData? {
    val pm = LocalContext.current.packageManager
    var data by remember(app) { mutableStateOf(cache[app]) }
    LaunchedEffect(app) {
        if (data == null) data = withContext(Dispatchers.IO) {
            try {
                val image = pm.getApplicationIcon(app.id).toBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888)
                val hsv = FloatArray(3)
                var best = 0f
                var tint = Mint
                for (x in 8..184 step 12) for (y in 8..184 step 12) {
                    val pixel = image.getPixel(x, y)
                    if (android.graphics.Color.alpha(pixel) < 160) continue
                    android.graphics.Color.colorToHSV(pixel, hsv)
                    val weight = hsv[1] * hsv[2]
                    if (weight > best) {
                        best = weight
                        tint = Color.hsv(hsv[0], .65f, .92f)
                    }
                }
                IconData(image.asImageBitmap(), tint).also { cache.put(app, it) }
            } catch (_: android.content.pm.PackageManager.NameNotFoundException) { null }
        }
    }
    return data
}

@Composable
fun TileIcon(app: Installed, modifier: Modifier) {
    val image = icon(app)
    if (image != null) Image(image.bitmap, app.label, modifier)
    else Image(painterResource(R.drawable.ic_deck), app.label, modifier)
}

@Composable
fun Backdrop(game: Game?, animate: Boolean) {
    val background = game?.info?.background
    val tint = if (game != null && background == null) icon(game.app)?.tint else null
    val fill = Modifier.fillMaxSize()
    Image(painterResource(R.drawable.valley), null, fill, contentScale = ContentScale.Crop)
    Crossfade(background to tint, fill, tween(if (animate) 300 else 0), label = "Background") { (art, color) ->
        if (art != null) {
            AsyncImage(File(art), null, fill, contentScale = ContentScale.Crop)
        } else if (color != null) {
            Image(painterResource(R.drawable.valley), null, fill, contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(color, BlendMode.Modulate))
            Box(fill.background(color.copy(.14f)))
        }
    }
    Box(fill.background(Brush.horizontalGradient(
        0f to Ink.copy(.92f), .33f to Ink.copy(.72f), .72f to Color.Transparent)))
    Box(fill.background(Brush.verticalGradient(
        0f to Ink.copy(.88f), .22f to Color.Transparent, .49f to Color.Transparent,
        .85f to Ink.copy(.9f), 1f to Ink)))
}

@Composable
fun SoloBackdrop(game: Game?) {
    val tint = game?.let { icon(it.app)?.tint } ?: Color(0xFF63BACB)
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.radialGradient(listOf(lerp(Ink, tint, .24f), Ink),
            center = androidx.compose.ui.geometry.Offset(size.width * .2f, size.height * .44f),
            radius = size.height * .92f))
    }
}
