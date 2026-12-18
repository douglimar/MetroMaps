package br.com.ddmsoftware.metromaps.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Subway
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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

/**
 * Home screen. Delivery E1 ships the layout only: the city catalog arrives with the
 * licensed data in a later delivery, so the list shows its empty state.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text(stringResource(R.string.home_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
        )
        EmptyState(
            icon = Icons.Outlined.Subway,
            title = stringResource(R.string.catalog_empty_title),
            message = stringResource(R.string.catalog_empty_message),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    WorldMetroMapsTheme { HomeScreen() }
}
