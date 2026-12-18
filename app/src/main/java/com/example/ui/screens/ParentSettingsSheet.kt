package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KidProfile
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.FrostBorder
import com.example.ui.theme.FrostTextSecondary
import com.example.ui.theme.HearthGold
import com.example.ui.theme.PolarCardElevated
import com.example.ui.theme.PolarDeepBlue
import com.example.ui.theme.SantaCrimson
import com.example.ui.theme.SnowWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentSettingsSheet(
    currentProfile: KidProfile,
    onDismiss: () -> Unit,
    onSave: (KidProfile) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var kidName by remember(currentProfile) { mutableStateOf(currentProfile.kidName) }
    var kidAge by remember(currentProfile) { mutableStateOf(currentProfile.kidAge) }
    var goodDeedNote by remember(currentProfile) { mutableStateOf(currentProfile.goodDeedNote) }
    var wishHint by remember(currentProfile) { mutableStateOf(currentProfile.wishHint) }
    var showSubtitles by remember(currentProfile) { mutableStateOf(currentProfile.showSubtitles) }
    var autoListen by remember(currentProfile) { mutableStateOf(currentProfile.autoListenAfterSanta) }
    var preferAiVoice by remember(currentProfile) { mutableStateOf(currentProfile.preferAiVoice) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PolarDeepBlue,
        contentColor = SnowWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.parent_sheet_title),
                fontFamily = BengaliFontFamily,
                style = MaterialTheme.typography.titleLarge,
                color = HearthGold
            )
            Text(
                text = stringResource(R.string.parent_sheet_subtitle),
                fontFamily = BengaliFontFamily,
                style = MaterialTheme.typography.bodyMedium,
                color = FrostTextSecondary
            )

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HearthGold,
                unfocusedBorderColor = FrostBorder,
                focusedTextColor = SnowWhite,
                unfocusedTextColor = SnowWhite,
                focusedContainerColor = PolarCardElevated.copy(alpha = 0.45f),
                unfocusedContainerColor = PolarCardElevated.copy(alpha = 0.25f),
                focusedLabelColor = HearthGold,
                unfocusedLabelColor = FrostTextSecondary
            )

            OutlinedTextField(
                value = kidName,
                onValueChange = { kidName = it },
                label = { Text("ছেলের নাম (যেমন: আয়ান / রায়ান)", fontFamily = BengaliFontFamily) },
                leadingIcon = { Icon(Icons.Rounded.ChildCare, contentDescription = null, tint = HearthGold) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kid_name_input")
            )

            OutlinedTextField(
                value = kidAge,
                onValueChange = { if (it.length <= 2) kidAge = it.filter(Char::isDigit) },
                label = { Text("বয়স (Age, যেমন: 6)", fontFamily = BengaliFontFamily) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kid_age_input")
            )

            OutlinedTextField(
                value = goodDeedNote,
                onValueChange = { goodDeedNote = it },
                label = { Text("ভালো কাজ (যেমন: প্রতিদিন হোমওয়ার্ক করেছে)", fontFamily = BengaliFontFamily) },
                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HearthGold) },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kid_good_deed_input")
            )

            OutlinedTextField(
                value = wishHint,
                onValueChange = { wishHint = it },
                label = { Text("পছন্দের গিফট হিন্ট (যেমন: লাল সাইকেল)", fontFamily = BengaliFontFamily) },
                leadingIcon = { Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = HearthGold) },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kid_wish_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "বাংলা সাবটাইটেল দেখাও",
                        fontFamily = BengaliFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = SnowWhite
                    )
                    Text(
                        text = "Show Santa's spoken Bengali text on screen",
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostTextSecondary
                    )
                }
                Switch(
                    checked = showSubtitles,
                    onCheckedChange = { showSubtitles = it }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "অটো-লিসেনিং মোড",
                        fontFamily = BengaliFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = SnowWhite
                    )
                    Text(
                        text = "Automatically open mic after Santa finishes talking",
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostTextSecondary
                    )
                }
                Switch(
                    checked = autoListen,
                    onCheckedChange = { autoListen = it }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "AI স্যান্টা ভয়েস (Expressive Voice)",
                        fontFamily = BengaliFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = SnowWhite
                    )
                    Text(
                        text = "Warm natural Bengali voice with automatic device TTS fallback",
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostTextSecondary
                    )
                }
                Switch(
                    checked = preferAiVoice,
                    onCheckedChange = { preferAiVoice = it }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel", color = FrostTextSecondary)
                }
                Button(
                    onClick = {
                        onSave(
                            currentProfile.copy(
                                kidName = kidName,
                                kidAge = kidAge,
                                goodDeedNote = goodDeedNote,
                                wishHint = wishHint,
                                showSubtitles = showSubtitles,
                                autoListenAfterSanta = autoListen,
                                preferAiVoice = preferAiVoice
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SantaCrimson,
                        contentColor = SnowWhite
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("save_parent_profile_button")
                ) {
                    Text("সেভ করো • Save", fontFamily = BengaliFontFamily)
                }
            }
        }
    }
}
