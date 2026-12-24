package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.SectionTitle
import com.likhon.totomusic.ui.components.SongList

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: TotoViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit = {}
) {
    val songs by viewModel.songs.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val trimmed = query.trim()
    val results = remember(songs, trimmed, filter) {
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            songs.filter { song ->
                when (filter) {
                    "Songs" -> song.title.contains(trimmed, ignoreCase = true)
                    "Albums" -> song.album.contains(trimmed, ignoreCase = true)
                    "Artists" -> song.artist.contains(trimmed, ignoreCase = true)
                    else -> song.title.contains(trimmed, ignoreCase = true) ||
                        song.artist.contains(trimmed, ignoreCase = true) ||
                        song.album.contains(trimmed, ignoreCase = true) ||
                        song.folderName.contains(trimmed, ignoreCase = true)
                }
            }.sortedWith(
                compareByDescending<com.likhon.totomusic.data.Song> {
                    it.title.startsWith(trimmed, ignoreCase = true)
                }.thenBy { it.title.lowercase() }
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr("Search songs, artists, albums")) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { viewModel.addRecentSearch(trimmed) }
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .padding(end = 12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Songs", "Albums", "Artists").forEach { name ->
                FilterChip(
                    selected = filter == name,
                    onClick = { filter = name },
                    label = { Text(name) }
                )
            }
        }

        when {
            trimmed.isEmpty() -> {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    if (settings.recentSearches.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionTitle(
                                title = tr("Recent searches"),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearRecentSearches() }) {
                                Text(tr("Clear"))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            settings.recentSearches.forEach { recent ->
                                AssistChip(
                                    onClick = { query = recent },
                                    label = { Text(recent) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.History,
                                            contentDescription = null
                                        )
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                    Text(
                        text = tr("Search your whole library — titles, artists, albums and folders."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            results.isEmpty() -> {
                EmptyState(
                    icon = Icons.Filled.SearchOff,
                    title = tr("Nothing found"),
                    subtitle = "No songs match \"$trimmed\"."
                )
            }

            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${results.size} results",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { viewModel.addRecentSearch(trimmed) }) {
                        Text(tr("Save search"))
                    }
                }
                // One-tap artist pages for artists in these results.
                val resultArtists = remember(results) {
                    results.map { it.artist }.filter { it.isNotBlank() }
                        .distinct().take(8)
                }
                if (resultArtists.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        resultArtists.forEach { artist ->
                            AssistChip(
                                onClick = { onOpenArtist(artist) },
                                label = { Text(artist, maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Person, contentDescription = null)
                                }
                            )
                        }
                    }
                }
                SongList(songs = results, viewModel = viewModel, radioQueue = true)
            }
        }
    }
}
