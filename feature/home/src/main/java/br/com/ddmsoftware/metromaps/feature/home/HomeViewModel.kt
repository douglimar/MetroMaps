package br.com.ddmsoftware.metromaps.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.ddmsoftware.metromaps.domain.model.CatalogStatus
import br.com.ddmsoftware.metromaps.domain.model.CitySummary
import br.com.ddmsoftware.metromaps.domain.model.SearchResult
import br.com.ddmsoftware.metromaps.domain.repository.CatalogRepository
import br.com.ddmsoftware.metromaps.domain.repository.FavoritesRepository
import br.com.ddmsoftware.metromaps.domain.repository.RecentsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val status: CatalogStatus = CatalogStatus.Loading,
    val query: String = "",
    val results: List<SearchResult> = emptyList(),
    val cities: List<CitySummary> = emptyList(),
    val recents: List<CitySummary> = emptyList(),
    val cardView: Boolean = false,
)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val favorites: FavoritesRepository,
    recents: RecentsRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val query = savedState.getStateFlow(KEY_QUERY, "")
    private val cardView = savedState.getStateFlow(KEY_CARDS, false)

    private val results = query.debounce(120).mapLatest { q -> if (q.isBlank()) emptyList() else catalog.search(q) }

    val state: StateFlow<HomeUiState> = combine(
        catalog.status,
        combine(query, results) { q, r -> q to r },
        catalog.cities(),
        recents.recentCities(8),
        cardView,
    ) { status, (q, r), cities, recent, cards ->
        HomeUiState(status, q, if (q.isBlank()) emptyList() else r, cities, recent, cards)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch { catalog.ensureLoaded() }
    }

    fun onQueryChange(value: String) {
        savedState[KEY_QUERY] = value
    }

    fun toggleView() {
        savedState[KEY_CARDS] = !cardView.value
    }

    fun toggleFavorite(city: CitySummary) {
        viewModelScope.launch { favorites.setFavorite(city.id, !city.isFavorite) }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_CARDS = "cards"
    }
}
