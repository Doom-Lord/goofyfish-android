package com.vikasdeswal.goofyfish.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vikasdeswal.goofyfish.Game
import com.vikasdeswal.goofyfish.GameRepository
import com.vikasdeswal.goofyfish.LauncherPrefs
import java.time.LocalDate
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Upstream thumbnails are 640x575. */
private const val THUMB_ASPECT = 640f / 575f

/** Games whose upstream `addedAt` is at most this many days ago get a "New" badge. */
private const val NEW_DAYS = 14L

private fun isNew(game: Game, today: LocalDate): Boolean =
    runCatching { !LocalDate.parse(game.addedAt).isBefore(today.minusDays(NEW_DAYS)) }.getOrDefault(false)

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun LauncherScreen(onPlay: (Game) -> Unit, onAbout: () -> Unit) {
    val context = LocalContext.current
    val repo = GameRepository.get(context)
    val games = remember { repo.games }
    val prefs = remember { LauncherPrefs(context) }
    val today = remember { LocalDate.now() }
    var lastPlayed by remember { mutableStateOf(prefs.lastPlayed) }
    // Reopen where the grid was left, even after the app was closed (rememberLazyGridState alone only survives rotation).
    val gridState = rememberLazyGridState(prefs.scrollIndex, prefs.scrollOffset)
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .debounce(300)
            .collect { (index, offset) -> prefs.saveScroll(index, offset) }
    }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssetImage(load = { repo.logo() }, modifier = Modifier.size(32.dp).clip(CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Text("GoofyFish", style = MaterialTheme.typography.headlineSmall)
                    }
                },
                actions = { TextButton(onClick = onAbout) { Text("About") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GoofyYellow,
                    scrolledContainerColor = GoofyYellow,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(games, key = { it.slug }) { game ->
                GameCard(
                    game,
                    repo,
                    isNew = isNew(game, today),
                    isLastPlayed = game.slug == lastPlayed,
                    onClick = {
                        lastPlayed = game.slug
                        onPlay(game)
                    },
                )
            }
        }
    }
}

@Composable
private fun GameCard(game: Game, repo: GameRepository, isNew: Boolean, isLastPlayed: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")

    Card(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().scale(scale),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 3.dp),
        border = if (isLastPlayed) BorderStroke(2.5.dp, GoofyYellowDeep) else null,
    ) {
        Box {
            AssetImage(
                load = { repo.thumbnail(game.slug) },
                modifier = Modifier.fillMaxWidth().aspectRatio(THUMB_ASPECT).background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isNew) Badge("New", GoofyYellowDeep, Color.White)
                if (isLastPlayed) Badge("▶ Last played", Color.White, Ink)
            }
        }
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)) {
            Text(
                game.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                game.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Pill(controlLabel(game.controls), GoofyYellow)
                needsLabel(game.needs)?.let { Pill(it, MaterialTheme.colorScheme.surfaceVariant) }
                // Mirror's camera mode downloads its pose model on first use (then it's cached); touch mode is offline.
                if (game.needs == "webcam" || game.needs == "camera") Pill("🌐 Online once", MaterialTheme.colorScheme.surfaceVariant)
            }
        }
    }
}

@Composable
private fun Badge(text: String, background: Color, content: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(background).padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = Ink)
    }
}

/** Decodes an asset image off the main thread; shows nothing until it's ready. */
@Composable
fun AssetImage(load: () -> ImageBitmap?, modifier: Modifier = Modifier) {
    val image by produceState<ImageBitmap?>(null) { value = withContext(Dispatchers.IO) { load() } }
    Box(modifier) {
        image?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

private fun controlLabel(controls: String): String = when (controls) {
    "tap" -> "👆 Tap"
    "hold" -> "✊ Hold"
    "swipe" -> "👉 Swipe"
    "aim" -> "🎯 Aim"
    "steer" -> "🕹️ Steer"
    "draw" -> "✏️ Draw"
    "arrows" -> "⬅️➡️ Arrows"
    "type" -> "⌨️ Type"
    "body" -> "🕺 Body"
    else -> controls.replaceFirstChar { it.uppercase() }
}

private fun needsLabel(needs: String?): String? = when (needs) {
    null -> null
        "webcam", "camera" -> "📷 Camera"
    // Type Fight works with the on-screen keyboard (res/raw/typing_keyboard.js), so no hardware-keyboard warning.
    "keyboard" -> null
    else -> needs.replaceFirstChar { it.uppercase() }
}
