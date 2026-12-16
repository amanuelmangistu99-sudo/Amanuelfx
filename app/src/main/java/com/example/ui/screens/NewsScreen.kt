package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.NewsCategory
import com.example.data.model.NewsItem
import com.example.data.model.SavedArticle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated

@Composable
fun NewsScreen(
    articles: List<NewsItem>,
    savedArticles: List<SavedArticle>,
    newsMeta: Pair<String, String>,
    newsError: String?,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onToggleSaveArticle: (NewsItem) -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(NewsCategory.ALL) }
    var savedOnly by remember { mutableStateOf(false) }
    var openArticle by remember { mutableStateOf<NewsItem?>(null) }

    val savedKeys = remember(savedArticles) { savedArticles.map { it.articleKey }.toSet() }

    if (openArticle != null) {
        val current = openArticle!!
        BackHandler { openArticle = null }
        val isSaved = savedKeys.contains(sanitizeArticleKey(current.id))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { openArticle = null }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to news")
                }
                IconButton(onClick = { onToggleSaveArticle(current) }) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove bookmark" else "Save article",
                        tint = if (isSaved) GoldAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (!current.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = current.imageUrl,
                    contentDescription = current.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_news_macro_1797451065662),
                    contentDescription = current.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = CyanTelemetry.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = current.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanTelemetry,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (!current.pairTag.isNullOrBlank()) {
                    Surface(color = GoldAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = current.pairTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (!current.marketBias.isNullOrBlank()) {
                    MarketBiasPill(current.marketBias)
                }
            }
            Text(
                text = "${current.sourceName} · ${current.publishedAtText}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(current.title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(current.body.ifBlank { current.summary }, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)

            if (!current.externalUrl.isNullOrBlank()) {
                Button(
                    onClick = { openSafeExternalUrl(context, current.externalUrl) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBull, contentColor = Color(0xFF022C22)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Read Original at ${current.sourceName}")
                }
            }
        }
        return
    }

    val filteredArticles = remember(articles, selectedCategory, savedOnly, savedKeys) {
        articles.filter { item ->
            val catOk = selectedCategory == NewsCategory.ALL || item.category == selectedCategory
            val savedOk = !savedOnly || savedKeys.contains(sanitizeArticleKey(item.id))
            catOk && savedOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Forex News & Research",
                subtitle = "Legitimate institutional feeds & editorial analysis"
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                border = BorderStroke(1.dp, GridOutline),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sources: ${newsMeta.first}", style = MaterialTheme.typography.labelLarge, color = CyanTelemetry)
                            if (newsMeta.second.isNotBlank()) {
                                Text("Updated ${newsMeta.second}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh news", tint = EmeraldBull)
                        }
                    }
                    if (isLoading) {
                        LinearProgressIndicator(color = EmeraldBull, trackColor = TerminalSurfaceElevated, modifier = Modifier.fillMaxWidth())
                    }
                    if (!newsError.isNullOrBlank()) {
                        Text(newsError, style = MaterialTheme.typography.bodySmall, color = GoldAccent)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = savedOnly,
                    onClick = { savedOnly = !savedOnly },
                    label = { Text("Saved (${savedArticles.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldAccent.copy(alpha = 0.2f), selectedLabelColor = GoldAccent)
                )
                NewsCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat && !savedOnly,
                        onClick = { savedOnly = false; selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        if (filteredArticles.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Newspaper,
                    title = "No articles available in this category",
                    message = "Try switching categories, refreshing feeds, or publishing an article in the Admin Dashboard."
                )
            }
        } else {
            items(filteredArticles, key = { it.id }) { item ->
                val isSaved = savedKeys.contains(sanitizeArticleKey(item.id))
                Card(
                    colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                    border = BorderStroke(1.dp, GridOutline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openArticle = item }
                        .testTag("news_card_${sanitizeArticleKey(item.id)}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!item.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(color = CyanTelemetry.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = item.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanTelemetry,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (!item.pairTag.isNullOrBlank()) {
                                    Surface(color = GoldAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = item.pairTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldAccent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (!item.marketBias.isNullOrBlank()) {
                                    MarketBiasPill(item.marketBias)
                                }
                            }
                            IconButton(onClick = { onToggleSaveArticle(item) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove saved article" else "Save article",
                                    tint = if (isSaved) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "${item.sourceName} · ${item.publishedAtText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketBiasPill(bias: String) {
    val color = when (bias.uppercase()) {
        "BULLISH" -> EmeraldBull
        "BEARISH" -> CrimsonBear
        else -> GoldAccent
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = bias.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun sanitizeArticleKey(raw: String): String =
    raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "id" }
