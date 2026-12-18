package br.com.ddmsoftware.metromaps.feature.favorites

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.core.ui.component.EmptyState
import br.com.ddmsoftware.metromaps.core.ui.theme.WorldMetroMapsTheme

@Composable
fun FavoritesScreen(modifier: Modifier = Modifier) {
    EmptyState(
        icon = Icons.Outlined.StarOutline,
        title = stringResource(R.string.favorites_empty_title),
        message = stringResource(R.string.favorites_empty_message),
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun FavoritesScreenPreview() {
    WorldMetroMapsTheme { FavoritesScreen() }
}
