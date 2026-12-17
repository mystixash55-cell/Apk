package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.BuiltInCinemaCatalog
import com.example.data.model.CatalogRow
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaItem
import com.example.data.model.UserProfile
import com.example.data.model.WatchProgress
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.DirectStreamUrlDialog
import com.example.ui.components.HeroMediaBanner
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.ProfileAvatarChip
import com.example.ui.viewmodel.UiState

@Composable
fun HomeScreen(
    activeProfile: UserProfile?,
    libraryState: UiState<List<LibraryEntry>>,
    progressState: UiState<List<WatchProgress>>,
    addonCatalogRows: List<CatalogRow>,
    onMediaClick: (MediaItem) -> Unit,
    onPlayFeatured: (MediaItem) -> Unit,
    onToggleLibrary: (MediaItem) -> Unit,
    onResumeProgress: (WatchProgress) -> Unit,
    onRemoveProgress: (String) -> Unit,
    onPlayDirectUrl: (String, String) -> Unit,
    onOpenProfiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kidsOnly = activeProfile?.kidsMode == true
    val builtInRows = remember(kidsOnly) { BuiltInCinemaCatalog.buildRows(kidsOnly) }
    val heroItem = remember(kidsOnly) {
        if (kidsOnly) BuiltInCinemaCatalog.allItems.first { it.kidsFriendly }
        else BuiltInCinemaCatalog.allItems.first()
    }
    val libraryIds = (libraryState as? UiState.Success)?.data?.map { it.mediaId }?.toSet().orEmpty()
    val continueList = (progressState as? UiState.Success)?.data
        ?.filter { !it.completed }
        .orEmpty()

    var showDirectUrlDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(key = "hero") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    HeroMediaBanner(
                        item = heroItem,
                        inLibrary = libraryIds.contains(heroItem.id),
                        onPlayClick = { onPlayFeatured(heroItem) },
                        onToggleLibrary = { onToggleLibrary(heroItem) },
                        onDetailsClick = { onMediaClick(heroItem) }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NARH",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { showDirectUrlDialog = true },
                                modifier = Modifier.testTag("home_direct_stream_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = "Play direct stream URL"
                                )
                            }
                            ProfileAvatarChip(
                                profile = activeProfile,
                                onClick = onOpenProfiles
                            )
                        }
                    }
                }
            }

            if (continueList.isNotEmpty()) {
                item(key = "continue_watching") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = "Continue Watching",
                            subtitle = "Synced across your devices"
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(continueList, key = { it.id }) { progress ->
                                ContinueWatchingCard(
                                    progress = progress,
                                    onResumeClick = { onResumeProgress(progress) },
                                    onRemoveClick = { onRemoveProgress(progress.id) }
                                )
                            }
                        }
                    }
                }
            }

            items(builtInRows + addonCatalogRows, key = { it.id }) { row ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = row.title, subtitle = row.subtitle)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(row.items, key = { it.id }) { item ->
                            MediaPosterCard(
                                item = item,
                                onClick = { onMediaClick(item) }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showDirectUrlDialog) {
        DirectStreamUrlDialog(
            onDismiss = { showDirectUrlDialog = false },
            onPlayUrl = { title, url ->
                showDirectUrlDialog = false
                onPlayDirectUrl(title, url)
            }
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
