package com.vikasdeswal.goofyfish

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Placeholder launcher (Phase 1/2). Replaced by the real game grid in Phase 3.
 *
 * A `slug` string extra is forwarded to [GameActivity] (which is not exported), so adb can open a game:
 * `adb shell am start -n com.vikasdeswal.goofyfish/.MainActivity --es slug chopping`.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) forwardSlug(intent)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Scaffold { padding -> Placeholder(Modifier.padding(padding)) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        forwardSlug(intent)
    }

    private fun forwardSlug(intent: Intent) {
        val slug = intent.getStringExtra(GameActivity.EXTRA_SLUG) ?: return
        intent.removeExtra(GameActivity.EXTRA_SLUG)
        openGame(this, slug)
    }
}

private fun openGame(context: android.content.Context, slug: String) {
    context.startActivity(Intent(context, GameActivity::class.java).putExtra(GameActivity.EXTRA_SLUG, slug))
}

@Composable
private fun Placeholder(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val count = remember { runCatching { Games.load(context).size }.getOrElse { -1 } }
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (count >= 0) "GoofyFish: $count games bundled" else "GoofyFish: games.json missing",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = { openGame(context, "chopping") }) { Text("Play Timber") }
    }
}
