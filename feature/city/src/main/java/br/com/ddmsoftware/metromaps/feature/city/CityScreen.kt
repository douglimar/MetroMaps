package br.com.ddmsoftware.metromaps.feature.city

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.component.EmptyState
import br.com.ddmsoftware.metromaps.core.ui.component.FavoriteButton
import br.com.ddmsoftware.metromaps.core.ui.component.LineListItem
import br.com.ddmsoftware.metromaps.core.ui.component.SectionHeader
import br.com.ddmsoftware.metromaps.domain.model.CityDetails

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityScreen(
    onBack: () -> Unit,
    onOpenMap: (String) -> Unit,
    onOpenLine: (String) -> Unit,
    viewModel: CityViewModel = hiltViewModel(),
) {
    val state by viewModel.city.collectAsStateWithLifecycle()
    val details = (state as? Loadable.Loaded)?.value
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.share_chooser)
    val shareText = details?.let {
        stringResource(
            R.string.share_text,
            it.summary.name, it.summary.country.name, it.summary.systems.joinToString(", "),
            it.summary.lineCount, it.summary.stationCount,
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(details?.summary?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (details != null) {
                        FavoriteButton(details.summary.isFavorite, viewModel::toggleFavorite)
                        IconButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                            context.startActivity(Intent.createChooser(send, shareTitle))
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.city_share))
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
                is Loadable.Loaded -> CityContent(s.value, onOpenMap, onOpenLine)
            }
        }
    }
}

@Composable
private fun CityContent(city: CityDetails, onOpenMap: (String) -> Unit, onOpenLine: (String) -> Unit) {
    val s = city.summary
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.country.flag, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(8.dp))
                    Text(s.country.name, style = MaterialTheme.typography.titleMedium)
                }
                if (s.systems.isNotEmpty()) {
                    Text(
                        "${stringResource(R.string.city_systems)}: ${s.systems.joinToString(", ")}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (city.operators.isNotEmpty()) {
                    Text(
                        "${stringResource(R.string.city_operators)}: ${city.operators.joinToString(", ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    listOf(
                        pluralStringResource(R.plurals.city_line_count, s.lineCount, s.lineCount),
                        pluralStringResource(R.plurals.city_station_count, s.stationCount, s.stationCount),
                        pluralStringResource(R.plurals.city_interchange_count, city.interchangeCount, city.interchangeCount),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { onOpenMap(s.id) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Icon(Icons.Filled.Map, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.city_view_map))
                }
            }
        }
        item { SectionHeader(stringResource(R.string.city_lines_title)) }
        items(city.lines, key = { it.id }) { line -> LineListItem(line, onClick = { onOpenLine(line.id) }) }
        item { SectionHeader(stringResource(R.string.city_sources)) }
        items(city.sources) { src ->
            OutlinedCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(src.attribution, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.city_license, src.licenseName), style = MaterialTheme.typography.bodyMedium)
                    Text(src.licenseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(src.attributionUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.city_data_version, city.dataVersion), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
