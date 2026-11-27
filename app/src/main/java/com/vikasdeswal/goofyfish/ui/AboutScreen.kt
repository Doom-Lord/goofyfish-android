package com.vikasdeswal.goofyfish.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vikasdeswal.goofyfish.BuildConfig
import com.vikasdeswal.goofyfish.GameRepository

private const val SITE_URL = "https://goofyfish.com"
private const val REPO_URL = "https://github.com/nilbuild/goofyfish"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val repo = GameRepository.get(LocalContext.current)
    val linkStyle = TextLinkStyles(SpanStyle(color = Color(0xFFB45309), textDecoration = TextDecoration.Underline))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = { TextButton(onClick = onBack) { Text("← Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GoofyYellow),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AssetImage(load = { repo.logo() }, modifier = Modifier.size(96.dp).clip(CircleShape))
            Spacer(Modifier.height(12.dp))
            Text("GoofyFish", style = MaterialTheme.typography.headlineSmall)
            Text(
                "App version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))

            Text(
                buildAnnotatedString {
                    append("Games by Kamran Ahmed · ")
                    withLink(LinkAnnotation.Url(SITE_URL, linkStyle)) { append("goofyfish.com") }
                    append(" · MIT License")
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    append("Source: ")
                    withLink(LinkAnnotation.Url(REPO_URL, linkStyle)) { append("github.com/nilbuild/goofyfish") }
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            repo.upstream?.let { up ->
                Spacer(Modifier.height(4.dp))
                Text(
                    buildAnnotatedString {
                        append("Games from upstream commit ")
                        withLink(LinkAnnotation.Url("$REPO_URL/commit/${up.commit}", linkStyle)) { append(up.commit.take(7)) }
                        append(" (${up.date.take(10)})")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                "Packaged as an offline Android app. Not affiliated with the author.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(24.dp))
            Text(
                // The file is hard-wrapped at 80 columns; rejoin each paragraph so it wraps to the screen.
                repo.licenseText.trim().split(Regex("\n\\s*\n")).joinToString("\n\n") { it.replace(Regex("\\s*\n\\s*"), " ") },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(14.dp),
            )
        }
    }
}
