package br.com.ddmsoftware.metromaps.feature.favorites

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.component.CityListItem
import br.com.ddmsoftware.metromaps.core.ui.component.EmptyState
import br.com.ddmsoftware.metromaps.domain.model.CitySummary
import br.com.ddmsoftware.metromaps.domain.repository.CatalogRepository
import br.com.ddmsoftware.metromaps.domain.repository.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    catalog: CatalogRepository,
    private val favorites: FavoritesRepository,
) : ViewModel() {
    val cities: StateFlow<List<CitySummary>> = catalog.cities()
        .map { list -> list.filter { it.isFavorite } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun remove(city: CitySummary) {
        viewModelScope.launch { favorites.setFavorite(city.id, false) }
    }
}

@Composable
fun FavoritesScreen(onCityClick: (String) -> Unit, modifier: Modifier = Modifier, viewModel: FavoritesViewModel = hiltViewModel()) {
    val cities by viewModel.cities.collectAsStateWithLifecycle()
    if (cities.isEmpty()) {
        EmptyState(
            icon = Icons.Outlined.StarOutline,
            title = stringResource(R.string.favorites_empty_title),
            message = stringResource(R.string.favorites_empty_message),
            modifier = modifier,
        )
    } else {
        LazyColumn(modifier) {
            items(cities, key = { it.id }) { city ->
                CityListItem(city, onClick = { onCityClick(city.id) }, onToggleFavorite = { viewModel.remove(city) })
            }
        }
    }
}
