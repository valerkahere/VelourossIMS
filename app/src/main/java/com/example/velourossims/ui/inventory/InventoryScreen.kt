package com.example.velourossims.ui.inventory

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.velourossims.R
import com.example.velourossims.data.photos.loadInventoryPhoto
import com.example.velourossims.ui.components.rememberSavedPhoto
import com.example.velourossims.ui.theme.BrandTagline
import com.example.velourossims.ui.theme.PhotoPlaceholderBackground

private val ScreenMargin = 18.dp
private val GridSpacing = 12.dp

@Composable
internal fun InventoryScreen(
    pieces: List<InventoryPiece>,
    sort: InventorySort,
    onSortChange: (InventorySort) -> Unit,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    snackbar: SnackbarHostState,
    onMaterials: (() -> Unit)? = null,
    loadPhoto: suspend (String) -> Bitmap? = ::loadInventoryPhoto,
    bottomBar: @Composable () -> Unit = {},
) {
    val colours = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colours.background,
        contentColor = colours.onBackground,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = bottomBar,
    ) { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets)) {
            val landscape = maxWidth > maxHeight
            val shortLandscape = landscape && maxHeight < 380.dp
            val columns = when {
                landscape && maxWidth >= 600.dp -> 4
                landscape && maxWidth >= 460.dp -> 3
                else -> 2
            }
            Column(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("inventory-grid"),
                    contentPadding = PaddingValues(
                        start = ScreenMargin,
                        end = ScreenMargin,
                        top = when {
                            shortLandscape -> 4.dp
                            landscape -> 10.dp
                            else -> ScreenMargin
                        },
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (shortLandscape) 6.dp else GridSpacing),
                    horizontalArrangement = Arrangement.spacedBy(GridSpacing),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        InventoryHeader(sort, onSortChange, onMaterials, landscape, shortLandscape)
                    }
                    if (pieces.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(R.string.inventory_empty),
                                modifier = Modifier.fillMaxWidth()
                                    .padding(top = if (landscape) 36.dp else 84.dp),
                                color = colours.onSurfaceVariant,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    items(pieces, key = { it.id }) { piece ->
                        InventoryCard(piece, landscape, shortLandscape, loadPhoto, onClick = { onOpen(piece.id) })
                    }
                }
                Button(
                    onClick = onAdd,
                    modifier = Modifier.align(Alignment.End)
                        .padding(horizontal = ScreenMargin, vertical = if (shortLandscape) 4.dp else 10.dp)
                        .then(if (landscape) Modifier else Modifier.fillMaxWidth())
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.inventory_add),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryHeader(
    sort: InventorySort,
    onSortChange: (InventorySort) -> Unit,
    onMaterials: (() -> Unit)?,
    landscape: Boolean,
    shortLandscape: Boolean,
) {
    val typography = MaterialTheme.typography
    val brandColour = MaterialTheme.colorScheme.tertiary
    val brandAlignment = if (landscape) Alignment.Start else Alignment.CenterHorizontally
    val headerSpacing = when {
        shortLandscape -> 0.dp
        landscape -> 6.dp
        else -> 8.dp
    }
    Column(verticalArrangement = Arrangement.spacedBy(headerSpacing)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = brandAlignment) {
            val wordmarkStyle = if (landscape) typography.headlineSmall else typography.displayLarge
            Text(
                text = stringResource(R.string.inventory_wordmark),
                color = brandColour,
                style = wordmarkStyle,
                textAlign = if (landscape) TextAlign.Start else TextAlign.Center,
            )
            if (!landscape) {
                Text(
                    text = stringResource(R.string.inventory_tagline),
                    style = BrandTagline,
                    color = brandColour,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GridSpacing),
        ) {
            Text(
                text = stringResource(R.string.inventory_title),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = typography.headlineSmall,
            )
            if (onMaterials != null) {
                FilledTonalButton(onClick = onMaterials) {
                    Text(stringResource(R.string.inventory_materials))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (landscape) {
                Arrangement.spacedBy(14.dp)
            } else {
                Arrangement.SpaceBetween
            },
        ) {
            SortMenu(sort, onSortChange, showIndicator = !landscape)
            Text(
                text = stringResource(sort.label),
                modifier = Modifier.testTag("inventory-selected-sort"),
                style = typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SortMenu(sort: InventorySort, onSortChange: (InventorySort) -> Unit, showIndicator: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilledTonalButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.inventory_sort))
            if (showIndicator) {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                    contentDescription = null,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            InventorySort.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(option.label),
                            fontWeight = if (option == sort) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        onSortChange(option)
                        expanded = false
                    },
                    modifier = Modifier.semantics { selected = option == sort },
                )
            }
        }
    }
}

@Composable
private fun InventoryCard(
    piece: InventoryPiece,
    landscape: Boolean,
    shortLandscape: Boolean,
    loadPhoto: suspend (String) -> Bitmap?,
    onClick: () -> Unit,
) {
    val colours = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (landscape) 14.dp else 16.dp)
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("inventory-card-${piece.id}"),
        shape = shape,
        border = BorderStroke(1.dp, colours.outlineVariant),
        colors = CardDefaults.outlinedCardColors(
            containerColor = colours.surfaceContainer,
            contentColor = colours.onSurface,
        ),
    ) {
        val mediaSize = when {
            shortLandscape -> Modifier.height(82.dp)
            landscape -> Modifier.height(100.dp)
            else -> Modifier.aspectRatio(173f / 144f)
        }
        Box(
            modifier = Modifier.fillMaxWidth().then(mediaSize)
                .then(if (landscape) Modifier.clip(shape) else Modifier)
                .testTag("inventory-photo-${piece.id}"),
            contentAlignment = Alignment.Center,
        ) {
            val savedPhoto = rememberSavedPhoto(piece.photoPath, loadPhoto)
            if (savedPhoto != null) {
                Image(
                    savedPhoto,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else if (piece.photo != null) {
                Image(
                    painterResource(piece.photo),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    Modifier.fillMaxSize().background(PhotoPlaceholderBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(R.drawable.photo_placeholder),
                        contentDescription = stringResource(R.string.inventory_no_photo),
                        modifier = Modifier.width(if (landscape) 54.dp else 58.dp),
                    )
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().heightIn(min = if (landscape) 47.dp else 67.dp)
                .padding(horizontal = 10.dp, vertical = if (landscape) 4.dp else 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(piece.name, style = MaterialTheme.typography.titleSmall)
            if (piece.materials.isNotEmpty()) {
                Text(
                    text = piece.materials.joinToString(", "),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = colours.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.inventory_stock, piece.stock),
                style = MaterialTheme.typography.bodySmall,
                color = colours.onSurfaceVariant,
            )
        }
    }
}
