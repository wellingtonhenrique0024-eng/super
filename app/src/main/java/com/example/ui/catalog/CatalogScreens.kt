package com.example.ui.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FavoriteEntity
import com.example.data.local.MediaItemEntity
import com.example.data.local.SavedSessionEntity
import com.example.ui.components.EmptyCatalogPrompt
import com.example.ui.components.FocusableMediaCard
import com.example.ui.components.SuperPlaySearchBar
import com.example.ui.theme.SuperGreen
import com.example.ui.theme.SuperObsidian
import com.example.ui.theme.SuperOutline
import com.example.ui.theme.SuperSurface
import com.example.ui.theme.SuperSurfaceElevated
import com.example.ui.theme.SuperTextPrimary
import com.example.ui.theme.SuperTextSecondary
import com.example.ui.theme.SuperYellow
import com.example.ui.theme.SuperYellowContainer

@Composable
fun HomeScreen(
    session: SavedSessionEntity,
    allMedia: List<MediaItemEntity>,
    favorites: List<FavoriteEntity>,
    onPlayMedia: (MediaItemEntity) -> Unit,
    onOpenSeries: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity, Boolean) -> Unit,
    onNavigateToLive: () -> Unit,
    onNavigateToMovies: () -> Unit,
    onNavigateToSeries: () -> Unit,
    onNavigateToAccount: () -> Unit,
    onRefreshCatalog: () -> Unit
) {
    val favIds = remember(favorites) { favorites.map { it.streamId }.toSet() }
    val liveItems = remember(allMedia) { allMedia.filter { it.mediaType == "live" } }
    val movieItems = remember(allMedia) { allMedia.filter { it.mediaType == "movie" } }
    val seriesItems = remember(allMedia) { allMedia.filter { it.mediaType == "series" } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SuperObsidian)
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_cinema_1796952679132),
                    contentDescription = "SuperPlay Cinema",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    SuperObsidian.copy(alpha = 0.25f),
                                    SuperObsidian.copy(alpha = 0.88f),
                                    SuperObsidian
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Surface(
                        color = SuperYellowContainer,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SuperYellow.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Conectado: ${session.profileName} • ${session.accountStatus}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SuperYellow,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "SUPERPLAY",
                        style = MaterialTheme.typography.displaySmall,
                        color = SuperTextPrimary
                    )
                    Text(
                        text = "TV ao vivo, filmes e séries na melhor qualidade.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SuperTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRefreshCatalog,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SuperYellow,
                                contentColor = Color(0xFF171300)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Atualizar Lista")
                        }
                        OutlinedButton(
                            onClick = onNavigateToAccount,
                            border = BorderStroke(1.dp, SuperYellow),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = SuperYellow, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Minha Conta", color = SuperYellow)
                        }
                    }
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.padding(horizontal = 16.dp)) {
                val isWide = maxWidth >= 600.dp
                if (isWide) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HomeKpiCard(Icons.Rounded.LiveTv, "TV ao Vivo", liveItems.size.toString(), SuperYellow, onNavigateToLive, Modifier.weight(1f))
                        HomeKpiCard(Icons.Rounded.Movie, "Filmes", movieItems.size.toString(), SuperYellow, onNavigateToMovies, Modifier.weight(1f))
                        HomeKpiCard(Icons.Rounded.Tv, "Séries", seriesItems.size.toString(), SuperYellow, onNavigateToSeries, Modifier.weight(1f))
                        HomeKpiCard(Icons.Rounded.Star, "Favoritos", favorites.size.toString(), SuperGreen, onNavigateToAccount, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            HomeKpiCard(Icons.Rounded.LiveTv, "TV ao Vivo", liveItems.size.toString(), SuperYellow, onNavigateToLive, Modifier.weight(1f))
                            HomeKpiCard(Icons.Rounded.Movie, "Filmes", movieItems.size.toString(), SuperYellow, onNavigateToMovies, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            HomeKpiCard(Icons.Rounded.Tv, "Séries", seriesItems.size.toString(), SuperYellow, onNavigateToSeries, Modifier.weight(1f))
                            HomeKpiCard(Icons.Rounded.Star, "Favoritos", favorites.size.toString(), SuperGreen, onNavigateToAccount, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (favorites.isNotEmpty()) {
            item {
                SectionTitle("Meus Favoritos", Icons.Rounded.Star)
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favorites, key = { it.streamId }) { fav ->
                        val item = MediaItemEntity(
                            id = fav.streamId,
                            sourceId = session.id,
                            streamId = fav.streamId,
                            title = fav.title,
                            mediaType = fav.mediaType,
                            category = fav.category,
                            streamUrl = fav.streamUrl,
                            posterUrl = fav.posterUrl
                        )
                        FocusableMediaCard(
                            item = item,
                            isFavorite = true,
                            onClick = {
                                if (item.mediaType == "series") onOpenSeries(item) else onPlayMedia(item)
                            },
                            onToggleFavorite = { onToggleFavorite(item, true) },
                            modifier = Modifier.width(175.dp)
                        )
                    }
                }
            }
        }

        if (allMedia.isEmpty()) {
            item {
                EmptyCatalogPrompt(
                    title = "Catálogo vazio neste acesso",
                    subtitle = "Toque em Atualizar ou acesse Minha Conta para trocar de login/lista.",
                    onRefresh = onRefreshCatalog,
                    onSwitchAccount = onNavigateToAccount
                )
            }
        } else {
            if (liveItems.isNotEmpty()) {
                item {
                    SectionTitle("Canais ao Vivo", Icons.Rounded.LiveTv)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(liveItems.take(15), key = { it.id }) { item ->
                            FocusableMediaCard(
                                item = item,
                                isFavorite = item.streamId in favIds,
                                onClick = { onPlayMedia(item) },
                                onToggleFavorite = { onToggleFavorite(item, item.streamId in favIds) },
                                modifier = Modifier.width(185.dp)
                            )
                        }
                    }
                }
            }

            if (movieItems.isNotEmpty()) {
                item {
                    SectionTitle("Filmes", Icons.Rounded.Movie)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(movieItems.take(15), key = { it.id }) { item ->
                            FocusableMediaCard(
                                item = item,
                                isFavorite = item.streamId in favIds,
                                onClick = { onPlayMedia(item) },
                                onToggleFavorite = { onToggleFavorite(item, item.streamId in favIds) },
                                modifier = Modifier.width(160.dp)
                            )
                        }
                    }
                }
            }

            if (seriesItems.isNotEmpty()) {
                item {
                    SectionTitle("Séries", Icons.Rounded.Tv)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(seriesItems.take(15), key = { it.id }) { item ->
                            FocusableMediaCard(
                                item = item,
                                isFavorite = item.streamId in favIds,
                                onClick = { onOpenSeries(item) },
                                onToggleFavorite = { onToggleFavorite(item, item.streamId in favIds) },
                                modifier = Modifier.width(160.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = SuperYellow, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = SuperTextPrimary
        )
    }
}

@Composable
private fun HomeKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SuperSurface),
        border = BorderStroke(1.dp, SuperOutline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = SuperTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = SuperTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MediaCatalogScreen(
    mediaType: String,
    title: String,
    allFilteredItems: List<MediaItemEntity>,
    favorites: List<FavoriteEntity>,
    searchQuery: String,
    selectedCategory: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onItemClick: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity, Boolean) -> Unit,
    onRefresh: () -> Unit,
    onSwitchAccount: () -> Unit
) {
    val typeItems = remember(allFilteredItems, mediaType) {
        allFilteredItems.filter { it.mediaType == mediaType }
    }
    val categories = remember(allFilteredItems, mediaType) {
        val unique = allFilteredItems
            .filter { it.mediaType == mediaType }
            .map { it.category.ifBlank { "Geral" } }
            .distinct()
            .sorted()
        listOf("Todas") + unique
    }
    val favIds = remember(favorites) { favorites.map { it.streamId }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SuperObsidian)
            .padding(horizontal = 16.dp)
            .testTag("catalog_screen_$mediaType")
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = SuperTextPrimary
            )
            Surface(
                color = SuperYellowContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "${typeItems.size} itens",
                    style = MaterialTheme.typography.labelMedium,
                    color = SuperYellow,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        SuperPlaySearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Buscar em $title..."
        )

        if (categories.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it }) { cat ->
                    val selected = cat == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SuperYellow,
                            selectedLabelColor = Color(0xFF171300),
                            containerColor = SuperSurfaceElevated,
                            labelColor = SuperTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = SuperOutline,
                            selectedBorderColor = SuperYellow
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (typeItems.isEmpty()) {
            EmptyCatalogPrompt(
                title = "Nenhum conteúdo em $title",
                subtitle = "Atualize sua lista ou troque o acesso na aba Minha Conta.",
                onRefresh = onRefresh,
                onSwitchAccount = onSwitchAccount
            )
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val minCellWidth = if (mediaType == "live") 165.dp else 145.dp
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = minCellWidth),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(typeItems, key = { it.id }) { item ->
                        FocusableMediaCard(
                            item = item,
                            isFavorite = item.streamId in favIds,
                            onClick = { onItemClick(item) },
                            onToggleFavorite = { onToggleFavorite(item, item.streamId in favIds) }
                        )
                    }
                }
            }
        }
    }
}
