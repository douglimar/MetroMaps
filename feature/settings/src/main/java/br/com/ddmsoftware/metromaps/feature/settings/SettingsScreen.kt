package br.com.ddmsoftware.metromaps.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import br.com.ddmsoftware.metromaps.core.ui.R

/**
 * Settings. The language choice uses the per-app language API, which stores the choice
 * itself and applies it on every launch, offline.
 *
 * @param onPrivacyOptions opens the ad consent form. Null where the law requires no such
 *   option, which hides the entry.
 */
@Composable
fun SettingsScreen(
    versionName: String,
    modifier: Modifier = Modifier,
    onPrivacyOptions: (() -> Unit)? = null,
) {
    var current by remember {
        mutableStateOf(AppLanguage.fromTag(AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore(',')))
    }
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
            )
        }
        items(AppLanguage.entries) { language ->
            val selected = language == current
            ListItem(
                trailingContent = { RadioButton(selected = selected, onClick = null) },
                modifier = Modifier.selectable(
                    selected = selected,
                    role = Role.RadioButton,
                    onClick = {
                        current = language
                        AppCompatDelegate.setApplicationLocales(
                            if (language == AppLanguage.SYSTEM) {
                                LocaleListCompat.getEmptyLocaleList()
                            } else {
                                LocaleListCompat.forLanguageTags(language.tag)
                            },
                        )
                    },
                ),
            ) {
                Text(language.nativeName ?: stringResource(R.string.settings_language_system))
            }
        }
        item { HorizontalDivider() }
        item {
            ListItem(
                leadingContent = { Icon(Icons.Outlined.CloudOff, contentDescription = null) },
            ) {
                Text(stringResource(R.string.settings_offline_note))
            }
        }
        item {
            val uriHandler = LocalUriHandler.current
            ListItem(
                // Opens the OSM copyright page in the browser only when the user taps it.
                modifier = Modifier.clickable { uriHandler.openUri("https://www.openstreetmap.org/copyright") },
                leadingContent = { Icon(Icons.Outlined.Copyright, contentDescription = null) },
                supportingContent = { Text(stringResource(R.string.settings_osm_attribution)) },
            ) {
                Text(stringResource(R.string.settings_data_sources))
            }
        }
        if (onPrivacyOptions != null) {
            item {
                ListItem(
                    modifier = Modifier.clickable(onClick = onPrivacyOptions),
                    leadingContent = { Icon(Icons.Outlined.PrivacyTip, contentDescription = null) },
                    supportingContent = { Text(stringResource(R.string.settings_privacy_options_summary)) },
                ) {
                    Text(stringResource(R.string.settings_privacy_options))
                }
            }
        }
        item {
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                supportingContent = { Text(stringResource(R.string.settings_version, versionName)) },
            ) {
                Text(stringResource(R.string.settings_about))
            }
        }
    }
}
