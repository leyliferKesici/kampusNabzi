package bilecik.kampusnabzi.ui.feature.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.campus.CampusPlaces
import bilecik.kampusnabzi.data.model.CampusPlace
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

@Composable
fun CampusMapScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    CampusMapContent(
        places = CampusPlaces.all,
        onOpenCampus = { openInMaps(context, CampusPlaces.CAMPUS_QUERY) },
        onPlaceClick = { place -> openInMaps(context, place.mapQuery) },
        modifier = modifier,
    )
}

@Composable
fun CampusMapContent(
    places: List<CampusPlace>,
    onOpenCampus: () -> Unit,
    onPlaceClick: (CampusPlace) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") { MapHeader(onOpenCampus) }
        item(key = "places-title") {
            Text(
                text = stringResource(R.string.map_places),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        items(places, key = { it.id }) { place ->
            PlaceItem(place = place, onClick = { onPlaceClick(place) })
        }
    }
}

@Composable
private fun MapHeader(onOpenCampus: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("🗺️", style = MaterialTheme.typography.headlineMedium)
                Column {
                    Text(stringResource(R.string.map_title), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.university_name), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(stringResource(R.string.map_hint), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onOpenCampus, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.map_open_campus))
            }
        }
    }
}

@Composable
private fun PlaceItem(
    place: CampusPlace,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        ListItem(
            leadingContent = { Text(place.type.emoji, style = MaterialTheme.typography.titleLarge) },
            headlineContent = { Text(place.name, style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text(place.description) },
            trailingContent = {
                Text(
                    text = stringResource(R.string.map_open_place),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        )
    }
}

/**
 * Yeri telefondaki harita uygulamasında arar. Harita uygulaması yoksa tarayıcıda
 * Google Haritalar'ı açar. Uygulamaya harita kütüphanesi eklemeye gerek kalmaz.
 */
private fun openInMaps(context: Context, query: String) {
    val encoded = Uri.encode(query)
    val candidates = listOf(
        "geo:0,0?q=$encoded",
        "https://www.google.com/maps/search/?api=1&query=$encoded",
    )
    for (uri in candidates) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()))
            return
        } catch (e: ActivityNotFoundException) {
            // Sıradaki seçeneği dene.
        }
    }
    Toast.makeText(context, R.string.map_no_app, Toast.LENGTH_SHORT).show()
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun CampusMapContentPreview() {
    KampusNabziTheme {
        CampusMapContent(places = CampusPlaces.all, onOpenCampus = {}, onPlaceClick = {})
    }
}
