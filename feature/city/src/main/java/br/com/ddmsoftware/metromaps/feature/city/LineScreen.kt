package br.com.ddmsoftware.metromaps.feature.city

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.component.EmptyState
import br.com.ddmsoftware.metromaps.core.ui.component.LineBadge
import br.com.ddmsoftware.metromaps.core.ui.component.SectionHeader
import br.com.ddmsoftware.metromaps.domain.model.StationSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LineScreen(
    onBack: () -> Unit,
    onOpenOnMap: (cityId: String, lineId: String?, stationId: String?) -> Unit,
    viewModel: LineViewModel = hiltViewModel(),
) {
    val state by viewModel.line.collectAsStateWithLifecycle()
    val line = (state as? Loadable.Loaded)?.value
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(line?.summary?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (line != null) {
                        IconButton(onClick = { onOpenOnMap(line.summary.cityId, line.summary.id, null) }) {
                            Icon(Icons.Filled.Map, contentDescription = stringResource(R.string.line_show_on_map))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                Loadable.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                Loadable.NotFound -> EmptyState(Icons.Outlined.ErrorOutline, stringResource(R.string.city_not_found), "")
                is Loadable.Loaded -> {
                    val d = s.value
                    val open = { st: StationSummary -> onOpenOnMap(d.summary.cityId, d.summary.id, st.id) }
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        item {
                            ListItem(
                                leadingContent = { LineBadge(d.summary.ref, d.summary.colour) },
                                supportingContent = { Text(listOfNotNull(d.network, d.operator).distinct().joinToString(" · ")) },
                            ) { Text(d.summary.name, style = MaterialTheme.typography.titleMedium) }
                        }
                        item { SectionHeader(stringResource(R.string.line_stations_title)) }
                        itemsIndexed(d.stations, key = { i, st -> "m$i${st.id}" }) { _, st -> StationRow(st, open) }
                        d.branches.forEachIndexed { b, branch ->
                            item { SectionHeader(stringResource(R.string.line_branch, b + 1)) }
                            itemsIndexed(branch, key = { i, st -> "b$b-$i${st.id}" }) { _, st -> StationRow(st, open) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StationRow(station: StationSummary, onClick: (StationSummary) -> Unit) {
    ListItem(
        modifier = Modifier.clickable { onClick(station) },
        supportingContent = if (station.isInterchange) {
            { Text(stringResource(R.string.line_interchange), color = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
    ) { Text(station.name) }
}
