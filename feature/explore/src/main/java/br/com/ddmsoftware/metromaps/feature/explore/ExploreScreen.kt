package br.com.ddmsoftware.metromaps.feature.explore

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.component.EmptyState
import br.com.ddmsoftware.metromaps.core.ui.theme.WorldMetroMapsTheme

/** Continent filter shown in Explore. [ALL] means no filter. */
enum class ContinentFilter(@StringRes val label: Int) {
    ALL(R.string.explore_filter_all),
    AFRICA(R.string.continent_africa),
    ASIA(R.string.continent_asia),
    EUROPE(R.string.continent_europe),
    NORTH_AMERICA(R.string.continent_north_america),
    SOUTH_AMERICA(R.string.continent_south_america),
    OCEANIA(R.string.continent_oceania),
}

@Composable
fun ExploreScreen(modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableStateOf(ContinentFilter.ALL) }
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ContinentFilter.entries.forEach { filter ->
                FilterChip(
                    selected = filter == selected,
                    onClick = { selected = filter },
                    label = { Text(stringResource(filter.label)) },
                )
            }
        }
        EmptyState(
            icon = Icons.Outlined.Public,
            title = stringResource(R.string.catalog_empty_title),
            message = stringResource(R.string.catalog_empty_message),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ExploreScreenPreview() {
    WorldMetroMapsTheme { ExploreScreen() }
}
