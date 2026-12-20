package br.com.ddmsoftware.metromaps.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.ddmsoftware.metromaps.core.ui.R
import br.com.ddmsoftware.metromaps.domain.model.CitySummary
import br.com.ddmsoftware.metromaps.domain.model.LineSummary

/** "12 lines · 180 stations" with proper plurals. */
@Composable
fun cityCounts(city: CitySummary): String =
    pluralStringResource(R.plurals.city_line_count, city.lineCount, city.lineCount) + " · " +
        pluralStringResource(R.plurals.city_station_count, city.stationCount, city.stationCount)

@Composable
fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
            contentDescription = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
            tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun CityListItem(
    city: CitySummary,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        leadingContent = { Text(city.country.flag, style = MaterialTheme.typography.headlineSmall) },
        supportingContent = {
            Text("${city.country.name} · ${cityCounts(city)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = { FavoriteButton(city.isFavorite, onToggleFavorite) },
    ) {
        Text(city.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CityCard(
    city: CitySummary,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(onClick = onClick, modifier = modifier) {
        Column(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(city.country.flag, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.weight(1f))
                FavoriteButton(city.isFavorite, onToggleFavorite)
            }
            Text(
                city.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 16.dp),
            )
            Text(city.country.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(cityCounts(city), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Coloured badge with the line reference, readable on any line colour. */
@Composable
fun LineBadge(ref: String, colour: Long, modifier: Modifier = Modifier) {
    val bg = Color(colour.toInt())
    val fg = if (bg.luminance() > 0.5f) Color.Black else Color.White
    Box(
        modifier = modifier
            .widthIn(min = 28.dp)
            .height(28.dp)
            .background(bg, if (ref.length <= 2) CircleShape else RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = ref.ifBlank { "•" }.take(6),
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun LineListItem(line: LineSummary, onClick: () -> Unit, modifier: Modifier = Modifier, supporting: String? = null) {
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        leadingContent = { LineBadge(line.ref, line.colour) },
        supportingContent = {
            Text(supporting ?: pluralStringResource(R.plurals.city_station_count, line.stationCount, line.stationCount))
        },
    ) {
        Text(line.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Small row of colour dots for the lines serving a station. */
@Composable
fun LineDots(colours: List<Long>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        colours.take(8).forEach {
            Box(Modifier.size(10.dp).background(Color(it.toInt()), CircleShape))
        }
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

