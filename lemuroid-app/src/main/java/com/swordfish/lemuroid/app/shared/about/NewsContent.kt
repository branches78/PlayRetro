package com.swordfish.lemuroid.app.shared.about

import androidx.annotation.ArrayRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.utils.android.settings.LocalSettingsFocusMemory

/** A version of the app and what it brought (res/values/news.xml). */
private class NewsVersion(val name: String, @ArrayRes val itemsId: Int)

// Newest first. Add each new version at the top, with its array in news.xml of every language.
private val NEWS_VERSIONS =
    listOf(
        NewsVersion("1.2.0", R.array.news_1_2_0),
        NewsVersion("1.1.3", R.array.news_1_1_3),
        NewsVersion("1.1.2", R.array.news_1_1_2),
        NewsVersion("1.1.1", R.array.news_1_1_1),
        NewsVersion("1.1.0", R.array.news_1_1_0),
        NewsVersion("1.0.1", R.array.news_1_0_1),
        NewsVersion("1.0.0", R.array.news_1_0_0),
    )

/**
 * "What's new" of the settings, on mobile and on TV: a card for each version with its changes. Only the newest version
 * is expanded at first: tapping the card of a version (OK on TV) expands or collapses it, so the list doesn't take so
 * much space. On TV the long changes are split in several cards: a remote scrolls from card to card, and a card taller
 * than the screen couldn't be read.
 */
@Composable
fun NewsContent(modifier: Modifier = Modifier) {
    val isTV = LocalSettingsFocusMemory.current != null
    var expanded by rememberSaveable { mutableStateOf(listOf(NEWS_VERSIONS.first().name)) }
    InfoCardsColumn(modifier = modifier) {
        NEWS_VERSIONS.forEach { version ->
            val items = stringArrayResource(version.itemsId).toList()
            val title = stringResource(R.string.about_version, version.name)
            val isExpanded = version.name in expanded
            val cards =
                when {
                    !isExpanded -> listOf(emptyList())
                    isTV -> items.chunked(TV_ITEMS_PER_CARD)
                    else -> listOf(items)
                }
            cards.forEachIndexed { index, cardItems ->
                val first = index == 0
                InfoCard(
                    icon = if (first) Icons.Outlined.NewReleases else null,
                    title = if (first) title else null,
                    trailing =
                        if (first) {
                            {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                )
                            }
                        } else {
                            null
                        },
                    onClick =
                        if (first) {
                            { expanded = if (isExpanded) expanded - version.name else expanded + version.name }
                        } else {
                            null
                        },
                    expanded = if (first) isExpanded else null,
                    content = if (cardItems.isEmpty()) null else ({ NewsItems(cardItems) }),
                )
            }
        }
    }
}

@Composable
private fun NewsItems(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(ITEMS_SPACING.dp)) {
        items.forEach { NewsItem(it) }
    }
}

/** A change, with a bullet hanging on the left of its lines. */
@Composable
private fun NewsItem(text: String) {
    Row {
        Text(text = "•", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

private const val TV_ITEMS_PER_CARD = 6
private const val ITEMS_SPACING = 4
