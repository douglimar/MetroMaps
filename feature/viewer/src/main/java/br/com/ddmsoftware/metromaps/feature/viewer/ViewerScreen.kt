package br.com.ddmsoftware.metromaps.feature.viewer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.component.EmptyState
import br.com.ddmsoftware.metromaps.core.ui.component.LineBadge
import br.com.ddmsoftware.metromaps.core.ui.component.LineDots
import br.com.ddmsoftware.metromaps.maps.GeographicMap
import br.com.ddmsoftware.metromaps.maps.rememberGeoMapState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(onBack: () -> Unit, onOpenLine: (String) -> Unit, viewModel: ViewerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val mapState = rememberGeoMapState()
    val map = state.map

    FullscreenEffect(state.fullscreen)
    BackHandler(enabled = state.fullscreen) { viewModel.toggleFullscreen() }
    LaunchedEffect(state.focusRequest, map) {
        val station = state.selectedStation
        if (state.focusRequest > 0 && map != null && station != null) mapState.focusOnStation(map, station)
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        if (!state.fullscreen) {
            TopAppBar(
                title = { Text(state.cityName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = mapState::reset) {
                        Icon(Icons.Filled.ZoomOutMap, contentDescription = stringResource(R.string.viewer_fit))
                    }
                    IconButton(onClick = viewModel::toggleFullscreen) {
                        Icon(Icons.Filled.Fullscreen, contentDescription = stringResource(R.string.viewer_fullscreen))
                    }
                },
            )
            if (map != null) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQuery,
                    placeholder = { Text(stringResource(R.string.viewer_search_station)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_clear))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.selectedLineId == null,
                        onClick = { viewModel.selectLine(null) },
                        label = { Text(stringResource(R.string.viewer_all_lines)) },
                    )
                    map.lines.forEach { line ->
                        FilterChip(
                            selected = state.selectedLineId == line.id,
                            onClick = { viewModel.selectLine(if (state.selectedLineId == line.id) null else line.id) },
                            leadingIcon = { LineBadge(line.ref, line.colour) },
                            label = { Text(line.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error || map == null -> EmptyState(Icons.Outlined.ErrorOutline, state.cityName, stringResource(R.string.viewer_error))
                else -> {
                    GeographicMap(
                        map = map,
                        contentDescription = stringResource(R.string.viewer_map_description, state.cityName),
                        state = mapState,
                        selectedLineId = state.selectedLineId,
                        highlightedStationId = state.selectedStation?.id,
                        onStationClick = { viewModel.selectStation(it) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        stringResource(R.string.viewer_attribution),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    if (state.fullscreen) {
                        SmallFloatingActionButton(
                            onClick = viewModel::toggleFullscreen,
                            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                        ) { Icon(Icons.Filled.FullscreenExit, contentDescription = stringResource(R.string.viewer_exit_fullscreen)) }
                    }
                    if (state.matches.isNotEmpty()) {
                        Surface(tonalElevation = 3.dp, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Column {
                                state.matches.forEach { st ->
                                    ListItem(
                                        modifier = Modifier.clickable { viewModel.selectStation(st, focus = true) },
                                        trailingContent = { LineDots(st.lineIds.mapNotNull { id -> map.lines.firstOrNull { it.id == id }?.colour }) },
                                    ) { Text(st.name) }
                                }
                            }
                        }
                    }
                    state.selectedStation?.let { st ->
                        ElevatedCard(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp)) {
                            Row(Modifier.padding(start = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(st.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { viewModel.selectStation(null) }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.back))
                                }
                            }
                            if (st.isInterchange) {
                                Text(
                                    stringResource(R.string.line_interchange),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            val transfers = st.transferIds.mapNotNull { id -> map.stations.firstOrNull { it.id == id } }
                            if (transfers.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.viewer_transfers, transfers.joinToString { it.name }),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clickable { viewModel.selectStation(transfers.first(), focus = true) },
                                )
                            }
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()).padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                st.lineIds.mapNotNull { id -> map.lines.firstOrNull { it.id == id } }.forEach { line ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onOpenLine(line.id) },
                                        leadingIcon = { LineBadge(line.ref, line.colour) },
                                        label = { Text(line.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Hides the system bars while the map is in full screen. */
@Composable
private fun FullscreenEffect(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (enabled) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
