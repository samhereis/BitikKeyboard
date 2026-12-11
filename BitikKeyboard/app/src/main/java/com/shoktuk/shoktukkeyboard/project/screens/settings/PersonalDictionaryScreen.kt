package com.shoktuk.shoktukkeyboard.project.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.project.systems.localization.Loc_Settings
import com.shoktuk.shoktukkeyboard.suggestions.CustomWords

/** The user's own words, which the suggestions always offer first. */
@Composable
fun PersonalDictionaryScreen() {
    val context = LocalContext.current
    var rows by remember { mutableStateOf(CustomWords.all(context)) }
    var input by remember { mutableStateOf("") }
    fun add() {
        if (CustomWords.add(context, input)) { rows = CustomWords.all(context); input = "" }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsCard(Loc_Settings.personalDictionary.localizedTitle(context), Modifier.weight(1f)) {
            Text(Loc_Settings.personalDictionaryNote.localizedTitle(context), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(input, { input = it }, Modifier.weight(1f), singleLine = true, label = { Text(Loc_Settings.addWord.localizedTitle(context)) })
                IconButton(onClick = { add() }, enabled = CustomWords.normalized(input) != null) { Icon(Icons.Default.Add, contentDescription = null) }
            }
            Text(String.format(Loc_Settings.t9WordsCount.localizedTitle(context), rows.size), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(Modifier.fillMaxSize()) {
                items(rows, key = { it }) { word ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(word, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        IconButton(onClick = { CustomWords.remove(context, word); rows = CustomWords.all(context) }) { Icon(Icons.Default.Delete, contentDescription = null) }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
