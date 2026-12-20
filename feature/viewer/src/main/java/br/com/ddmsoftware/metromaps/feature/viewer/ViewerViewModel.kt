package br.com.ddmsoftware.metromaps.feature.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.ddmsoftware.metromaps.domain.model.CityMap
import br.com.ddmsoftware.metromaps.domain.model.StationSummary
import br.com.ddmsoftware.metromaps.domain.repository.CatalogRepository
import br.com.ddmsoftware.metromaps.domain.usecase.SearchText
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ViewerUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val cityName: String = "",
    val map: CityMap? = null,
    val selectedLineId: String? = null,
    val selectedStation: StationSummary? = null,
    /** Bumped each time the map should animate to [selectedStation]. */
    val focusRequest: Int = 0,
    val query: String = "",
    val matches: List<StationSummary> = emptyList(),
    val fullscreen: Boolean = false,
)

@HiltViewModel
class ViewerViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    saved: SavedStateHandle,
) : ViewModel() {
    private val cityId: String = checkNotNull(saved["cityId"])
    private val _state = MutableStateFlow(ViewerUiState(selectedLineId = saved["lineId"]))
    val state: StateFlow<ViewerUiState> = _state.asStateFlow()

    init {
        val initialStation: String? = saved["stationId"]
        viewModelScope.launch {
            catalog.ensureLoaded()
            val name = catalog.city(cityId).first()?.summary?.name.orEmpty()
            val map = catalog.cityMap(cityId)
            val station = map?.stations?.firstOrNull { it.id == initialStation }
            _state.update {
                it.copy(
                    loading = false, error = map == null, cityName = name, map = map,
                    selectedStation = station, focusRequest = if (station != null) 1 else 0,
                )
            }
        }
    }

    fun selectLine(lineId: String?) = _state.update { it.copy(selectedLineId = lineId) }

    fun selectStation(station: StationSummary?, focus: Boolean = false) = _state.update {
        it.copy(
            selectedStation = station,
            focusRequest = if (focus && station != null) it.focusRequest + 1 else it.focusRequest,
            query = if (focus) "" else it.query,
            matches = if (focus) emptyList() else it.matches,
        )
    }

    fun onQuery(query: String) = _state.update { s ->
        val needle = SearchText.normalize(query)
        val matches = if (needle.isBlank()) {
            emptyList()
        } else {
            s.map?.stations.orEmpty()
                .filter { SearchText.normalize(it.name).contains(needle) }
                .sortedBy { if (SearchText.normalize(it.name).startsWith(needle)) 0 else 1 }
                .take(8)
        }
        s.copy(query = query, matches = matches)
    }

    fun toggleFullscreen() = _state.update { it.copy(fullscreen = !it.fullscreen) }
}
