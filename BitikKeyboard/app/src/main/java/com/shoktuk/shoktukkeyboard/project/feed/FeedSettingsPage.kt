package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Feed settings: how a Bitik word is read when tapped, and (in a Kyrgyz app) which script the Feed's own texts use. */
@Composable
fun FeedSettingsPage() {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (FeedSettings.isKyrgyzApp) {
            Text(ft("kyrgyzScript"), style = feedStyle(MaterialTheme.typography.titleSmall))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(FeedSettings.kyrgyzScript == FeedSettings.SCRIPT_LATIN, { FeedSettings.chooseKyrgyzScript(FeedSettings.SCRIPT_LATIN) }, { Text("Latin", style = feedStyle()) })
                FilterChip(FeedSettings.kyrgyzScript == FeedSettings.SCRIPT_BITIK, { FeedSettings.chooseKyrgyzScript(FeedSettings.SCRIPT_BITIK) }, { Text("𐰌𐰄𐱅𐰚", fontFamily = FeedFont.zamanchak) })
            }
            HorizontalDivider()
        }
        Text(ft("readingStyle"), style = feedStyle(MaterialTheme.typography.titleSmall))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(FeedSettings.readingStyle == FeedSettings.TWO_FLOORS, { FeedSettings.chooseReadingStyle(FeedSettings.TWO_FLOORS) }, { Text(ft("styleTwoFloors"), style = feedStyle()) })
            FilterChip(FeedSettings.readingStyle == FeedSettings.BRACKETS, { FeedSettings.chooseReadingStyle(FeedSettings.BRACKETS) }, { Text(ft("styleBrackets"), style = feedStyle()) })
        }
        Row {
            FeedReadingView(FeedReading("jaz", "yaz"), androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp), MaterialTheme.colorScheme.primary)
        }
        Text(ft("readingStyleHint"), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
