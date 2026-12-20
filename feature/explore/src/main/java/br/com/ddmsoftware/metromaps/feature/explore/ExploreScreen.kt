package br.com.ddmsoftware.metromaps.feature.explore

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.component.CityListItem
import br.com.ddmsoftware.metromaps.core.ui.component.EmptyState
import br.com.ddmsoftware.metromaps.core.ui.component.SectionHeader
import br.com.ddmsoftware.metromaps.domain.model.CitySummary
import br.com.ddmsoftware.metromaps.domain.model.Continent
import br.com.ddmsoftware.metromaps.domain.model.Country
import br.com.ddmsoftware.metromaps.domain.repository.CatalogRepository
import br.com.ddmsoftware.metromaps.domain.repository.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Continent filter shown in Explore. [ALL] means no filter. */
enum class ContinentFilter(@StringRes val label: Int, val continent: Continent?) {
    ALL(R.string.explore_filter_all, null),
    AFRICA(R.string.continent_africa, Continent.AFRICA),
    ASIA(R.string.continent_asia, Continent.ASIA),
    EUROPE(R.string.continent_europe, Continent.EUROPE),
    NORTH_AMERICA(R.string.continent_north_america, Continent.NORTH_AMERICA),
    SOUTH_AMERICA(R.string.continent_south_america, Continent.SOUTH_AMERICA),
    OCEANIA(R.string.continent_oceania, Continent.OCEANIA),
}

data class ExploreUiState(
    val continent: ContinentFilter = ContinentFilter.ALL,
    val countries: List<Country> = emptyList(),
    val country: String? = null,
    /** Cities grouped by country, in country order. */
    val groups: List<Pair<Country, List<CitySummary>>> = emptyList(),
    val availableContinents: Set<Continent> = emptySet(),
)

@HiltViewModel
class ExploreViewModel @Inject constructor(
    catalog: CatalogRepository,
    private val favorites: FavoritesRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val continent = saved.getStateFlow(KEY_CONTINENT, ContinentFilter.ALL)
    private val country = saved.getStateFlow<String?>(KEY_COUNTRY, null)

    val state: StateFlow<ExploreUiState> = combine(catalog.cities(), catalog.countries(), continent, country) { cities, countries, cont, code ->
        val inContinent = countries.filter { cont.continent == null || it.continent == cont.continent }
        val withCities = inContinent.filter { c -> cities.any { it.country.code == c.code } }
        val selected = code?.takeIf { s -> withCities.any { it.code == s } }
        val groups = withCities.filter { selected == null || it.code == selected }
            .map { c -> c to cities.filter { it.country.code == c.code } }
        ExploreUiState(cont, withCities, selected, groups, countries.map { it.continent }.toSet())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExploreUiState())

    fun selectContinent(filter: ContinentFilter) {
        saved[KEY_CONTINENT] = filter
        saved[KEY_COUNTRY] = null
    }

    fun selectCountry(code: String?) {
        saved[KEY_COUNTRY] = code
    }

    fun toggleFavorite(city: CitySummary) {
        viewModelScope.launch { favorites.setFavorite(city.id, !city.isFavorite) }
    }

    private companion object {
        const val KEY_CONTINENT = "continent"
        const val KEY_COUNTRY = "country"
    }
}

@Composable
fun ExploreScreen(onCityClick: (String) -> Unit, modifier: Modifier = Modifier, viewModel: ExploreViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ContinentFilter.entries
                .filter { it.continent == null || it.continent in state.availableContinents }
                .forEach { filter ->
                    FilterChip(
                        selected = filter == state.continent,
                        onClick = { viewModel.selectContinent(filter) },
                        label = { Text(stringResource(filter.label)) },
                    )
                }
        }
        if (state.countries.size > 1) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.countries.forEach { c ->
                    FilterChip(
                        selected = state.country == c.code,
                        onClick = { viewModel.selectCountry(if (state.country == c.code) null else c.code) },
                        label = { Text("${c.flag} ${c.name}") },
                    )
                }
            }
        }
        if (state.groups.isEmpty()) {
            EmptyState(Icons.Outlined.Public, stringResource(R.string.catalog_empty_title), stringResource(R.string.catalog_empty_message))
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                state.groups.forEach { (country, cities) ->
                    item(key = "h" + country.code) { SectionHeader("${country.flag} ${country.name}") }
                    items(cities, key = { it.id }) { city ->
                        CityListItem(city, onClick = { onCityClick(city.id) }, onToggleFavorite = { viewModel.toggleFavorite(city) })
                    }
                }
            }
        }
    }
}
