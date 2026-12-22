package com.example.vkcourse.applist.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.example.vkcourse.applist.R

@Composable
internal fun ScreenshotThumbnails(
    screenshotUrls: List<String>,
    onScreenshotClick: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.padding(bottom = 24.dp).testTag("screenshot_gallery"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.app_screenshots),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(screenshotUrls) { index, url ->
                var failed by remember(url) { mutableStateOf(false) }
                val label = stringResource(R.string.screenshot_number, index + 1)

                Box(
                    modifier = Modifier
                        .size(width = 132.dp, height = 100.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(
                            onClickLabel = label,
                            role = Role.Button,
                            onClick = { onScreenshotClick(index) },
                        )
                        .testTag("screenshot_thumbnail_$index"),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = url,
                        contentDescription = label,
                        onError = { failed = true },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (failed) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ScreenshotViewer(
    screenshotUrl: String,
    selectedIndex: Int,
    screenshotCount: Int,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF11151C))
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("screenshot_viewer"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.screenshot_counter, selectedIndex + 1, screenshotCount),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.testTag("screenshot_counter"),
                )
                TextButton(
                    onClick = onClose,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.testTag("screenshot_close"),
                ) {
                    Text(stringResource(R.string.screenshot_close))
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = screenshotUrl,
                    contentDescription = stringResource(R.string.screenshot_number, selectedIndex + 1),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    },
                    success = { SubcomposeAsyncImageContent(Modifier.testTag("screenshot_image_loaded")) },
                    error = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.screenshot_load_error),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("screenshot_error")
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                    },
                )
            }
            val navigationColors = ButtonDefaults.buttonColors(
                disabledContainerColor = Color.White.copy(alpha = 0.12f),
                disabledContentColor = Color.White.copy(alpha = 0.55f),
            )
            Row(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { onSelect(selectedIndex - 1) },
                    enabled = selectedIndex > 0,
                    colors = navigationColors,
                    modifier = Modifier.weight(1f).testTag("screenshot_previous"),
                ) {
                    Text(stringResource(R.string.screenshot_previous), textAlign = TextAlign.Center)
                }
                Button(
                    onClick = { onSelect(selectedIndex + 1) },
                    enabled = selectedIndex < screenshotCount - 1,
                    colors = navigationColors,
                    modifier = Modifier.weight(1f).testTag("screenshot_next"),
                ) {
                    Text(stringResource(R.string.screenshot_next), textAlign = TextAlign.Center)
                }
            }
        }
    }
}
