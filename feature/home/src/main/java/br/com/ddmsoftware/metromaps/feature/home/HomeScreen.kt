package br.com.ddmsoftware.metromaps.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.outlined.Subway
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.component.CityCard
import br.com.ddmsoftware.metromaps.core.ui.component.CityListItem
import br.com.ddmsoftware.metromaps.core.ui.component.EmptyState
import br.com.ddmsoftware.metromaps.core.ui.component.LineListItem
import br.com.ddmsoftware.metromaps.core.ui.component.SectionHeader
import br.com.ddmsoftware.metromaps.domain.model.CatalogStatus
import br.com.ddmsoftware.metromaps.domain.model.SearchResult

/** Navigation actions shared by the screens that list catalog content. */
data class CatalogActions(
    val openCity: (String) -> Unit,
    val openLine: (String) -> Unit,
    val openStation: (cityId: String, stationId: String) -> Unit,
)

@Composable
fun HomeScreen(actions: CatalogActions, modifier: Modifier = Modifier, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier = modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.home_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.search_clear))
                        }
                    }
                },
                singleLine = true,
            )
            IconButton(onClick = viewModel::toggleView) {
                Icon(
                    if (state.cardView) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                    contentDescription = stringResource(if (state.cardView) R.string.home_view_list else R.string.home_view_cards),
                )
            }
        }
        when (val status = state.status) {
            CatalogStatus.Loading -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.catalog_loading), Modifier.padding(16.dp))
            }
            is CatalogStatus.Failed -> EmptyState(
                icon = Icons.Outlined.ErrorOutline,
                title = stringResource(R.string.catalog_empty_title),
                message = stringResource(R.string.catalog_failed),
            )
            is CatalogStatus.Ready -> if (state.query.isNotBlank()) {
                SearchResults(state.query, state.results, actions)
            } else if (state.cities.isEmpty()) {
                EmptyState(Icons.Outlined.Subway, stringResource(R.string.catalog_empty_title), stringResource(R.string.catalog_empty_message))
            } else {
                CityCatalog(state, status, actions, viewModel)
            }
        }
    }
}

@Composable
private fun CityCatalog(state: HomeUiState, status: CatalogStatus.Ready, actions: CatalogActions, viewModel: HomeViewModel) {
    val full = { span: Int -> GridItemSpan(span) }
    LazyVerticalGrid(
        columns = if (state.cardView) GridCells.Adaptive(170.dp) else GridCells.Adaptive(360.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(if (state.cardView) 12.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(if (state.cardView) 12.dp else 0.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = if (state.cardView) 12.dp else 0.dp),
    ) {
        if (status.rejectedCities.isNotEmpty()) {
            item(span = { full(maxLineSpan) }) {
                Text(
                    pluralStringResource(R.plurals.catalog_rejected, status.rejectedCities.size, status.rejectedCities.size),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        if (state.recents.isNotEmpty()) {
            item(span = { full(maxLineSpan) }) { SectionHeader(stringResource(R.string.home_recent_title)) }
            item(span = { full(maxLineSpan) }) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.recents, key = { it.id }) { city ->
                        AssistChip(onClick = { actions.openCity(city.id) }, label = { Text("${city.country.flag} ${city.name}") })
                    }
                }
            }
        }
        item(span = { full(maxLineSpan) }) { SectionHeader(stringResource(R.string.home_cities_title)) }
        items(state.cities, key = { it.id }) { city ->
            if (state.cardView) {
                CityCard(city, onClick = { actions.openCity(city.id) }, onToggleFavorite = { viewModel.toggleFavorite(city) })
            } else {
                CityListItem(city, onClick = { actions.openCity(city.id) }, onToggleFavorite = { viewModel.toggleFavorite(city) })
            }
        }
    }
}

@Composable
private fun SearchResults(query: String, results: List<SearchResult>, actions: CatalogActions) {
    if (results.isEmpty()) {
        EmptyState(Icons.Filled.Search, stringResource(R.string.search_no_results, query), "")
        return
    }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
        val cities = results.filterIsInstance<SearchResult.City>()
        val lines = results.filterIsInstance<SearchResult.Line>()
        val stations = results.filterIsInstance<SearchResult.Station>()
        if (cities.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.search_results_cities)) }
            items(cities, key = { "c" + it.city.id }) { r ->
                ListItem(
                    modifier = Modifier.clickable { actions.openCity(r.city.id) },
                    leadingContent = { Text(r.city.country.flag, style = MaterialTheme.typography.headlineSmall) },
                    supportingContent = { Text(r.city.country.name) },
                ) { Text(r.city.name) }
            }
        }
        if (lines.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.search_results_lines)) }
            items(lines, key = { "l" + it.line.id }) { r ->
                LineListItem(r.line, onClick = { actions.openLine(r.line.id) }, supporting = r.cityName)
            }
        }
        if (stations.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.search_results_stations)) }
            items(stations, key = { "s" + it.station.id }) { r ->
                ListItem(
                    modifier = Modifier.clickable { actions.openStation(r.station.cityId, r.station.id) },
                    leadingContent = { Icon(Icons.Outlined.Subway, contentDescription = null, modifier = Modifier.width(28.dp)) },
                    supportingContent = { Text(r.cityName) },
                ) { Text(r.station.name) }
            }
        }
    }
}

