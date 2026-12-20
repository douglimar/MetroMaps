package br.com.ddmsoftware.metromaps.feature.city

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.ddmsoftware.metromaps.domain.model.CityDetails
import br.com.ddmsoftware.metromaps.domain.model.LineDetails
import br.com.ddmsoftware.metromaps.domain.repository.CatalogRepository
import br.com.ddmsoftware.metromaps.domain.repository.FavoritesRepository
import br.com.ddmsoftware.metromaps.domain.repository.RecentsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data object NotFound : Loadable<Nothing>
    data class Loaded<T>(val value: T) : Loadable<T>
}

@HiltViewModel
class CityViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val favorites: FavoritesRepository,
    recents: RecentsRepository,
    saved: SavedStateHandle,
) : ViewModel() {
    val cityId: String = checkNotNull(saved["cityId"])

    val city: StateFlow<Loadable<CityDetails>> = catalog.city(cityId)
        .map { if (it == null) Loadable.NotFound else Loadable.Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)

    init {
        viewModelScope.launch {
            catalog.ensureLoaded()
            recents.markViewed(cityId)
        }
    }

    fun toggleFavorite() {
        val current = (city.value as? Loadable.Loaded)?.value?.summary ?: return
        viewModelScope.launch { favorites.setFavorite(current.id, !current.isFavorite) }
    }
}

@HiltViewModel
class LineViewModel @Inject constructor(
    catalog: CatalogRepository,
    saved: SavedStateHandle,
) : ViewModel() {
    private val lineId: String = checkNotNull(saved["lineId"])
    private val _line = MutableStateFlow<Loadable<LineDetails>>(Loadable.Loading)
    val line: StateFlow<Loadable<LineDetails>> = _line.asStateFlow()

    init {
        viewModelScope.launch {
            catalog.ensureLoaded()
            _line.value = catalog.line(lineId)?.let { Loadable.Loaded(it) } ?: Loadable.NotFound
        }
    }
}
