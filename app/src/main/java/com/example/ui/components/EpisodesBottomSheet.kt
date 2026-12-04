package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CourseItem
import com.example.data.CourseProgressMode
import com.example.data.EpisodeItem
import com.example.ui.screens.luxuryFieldColors
import com.example.ui.theme.LocalOujPalette
import com.example.util.PersianUtils

/**
 * Bespoke ModalBottomSheet for Course Episodes featuring:
 * - Progress Mode Switch (Hours vs. Completed Episodes) syncing live with the parent Course card
 * - Bulk Episode Generator (Count + Prefix e.g. "قسمت" or "درس")
 * - Interactive Checklist with editable titles, checkboxes, and delete actions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodesModalBottomSheet(
    course: CourseItem,
    onDismiss: () -> Unit,
    onToggleProgressMode: () -> Unit,
    onBulkGenerate: (countInput: String, prefixInput: String) -> Unit,
    onToggleEpisode: (episodeId: String) -> Unit,
    onRenameEpisode: (episodeId: String, newTitle: String) -> Unit,
    onDeleteEpisode: (episodeId: String) -> Unit
) {
    val palette = LocalOujPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var countText by remember { mutableStateOf("۱۰") }
    var prefixText by remember { mutableStateOf("قسمت") }
    var editingEpisode by remember { mutableStateOf<EpisodeItem?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sheet Title & Live Completion Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سرفصل‌های ${course.title}",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.goldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${PersianUtils.formatPersianInt(course.completedEpisodesCount)} از ${PersianUtils.formatPersianInt(course.totalEpisodesCount)} قسمت تکمیل شده",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                }

                // Live Progress Basis Switch Pill
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleProgressMode)
                        .testTag("sheet_progress_mode_toggle"),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.goldSubtleBg,
                    border = BorderStroke(1.dp, palette.goldBorder)
                ) {
                    Text(
                        text = "مبنا: ${course.progressMode.persianLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { course.progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = palette.goldAccent,
                trackColor = palette.elevatedSurface,
                strokeCap = StrokeCap.Round
            )

            // Bulk Episode Generator Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.elevatedSurface,
                border = BorderStroke(1.dp, palette.goldBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ساخت دسته‌ای سرفصل‌ها",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.goldAccent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = countText,
                            onValueChange = { countText = it },
                            label = { Text("تعداد") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = luxuryFieldColors(),
                            modifier = Modifier
                                .weight(0.75f)
                                .testTag("bulk_episode_count_input")
                        )
                        OutlinedTextField(
                            value = prefixText,
                            onValueChange = { prefixText = it },
                            label = { Text("پیشوند (قسمت/درس)") },
                            singleLine = true,
                            colors = luxuryFieldColors(),
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("bulk_episode_prefix_input")
                        )
                    }
                    Button(
                        onClick = { onBulkGenerate(countText, prefixText) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.goldAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("bulk_generate_episodes_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircle,
                            contentDescription = "تولید دسته‌ای",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("افزودن دسته‌ای سرفصل‌ها", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            HorizontalDivider(color = palette.dividerHairline)

            // Interactive Episodes Checklist
            if (course.episodes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "هنوز سرفصلی ثبت نشده است؛ از بخش بالا به صورت دسته‌ای بسازید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(course.episodes, key = { _, ep -> ep.id }) { idx, episode ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleEpisode(episode.id) }
                                .testTag("episode_item_${idx + 1}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (episode.isCompleted) palette.goldSubtleBg else palette.elevatedSurface,
                            border = BorderStroke(
                                1.dp,
                                if (episode.isCompleted) palette.goldAccent else palette.goldBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleEpisode(episode.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (episode.isCompleted) palette.goldAccent else palette.cardSurface)
                                            .border(
                                                1.5.dp,
                                                if (episode.isCompleted) palette.goldAccent else palette.goldBorder,
                                                RoundedCornerShape(7.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (episode.isCompleted) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "تکمیل قسمت",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = episode.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (episode.isCompleted) palette.goldSoft else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (episode.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                IconButton(
                                    onClick = { editingEpisode = episode },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "ویرایش سرفصل",
                                        tint = palette.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteEpisode(episode.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "حذف سرفصل",
                                        tint = palette.crimson.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingEpisode?.let { ep ->
        var titleInput by remember(ep.id) { mutableStateOf(ep.title) }
        AlertDialog(
            onDismissRequest = { editingEpisode = null },
            containerColor = palette.cardSurface,
            title = {
                Text("ویرایش عنوان سرفصل", color = palette.goldAccent)
            },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("عنوان قسمت") },
                    singleLine = true,
                    colors = luxuryFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = { editingEpisode = null }) {
                    Text("انصراف", color = palette.mutedText)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameEpisode(ep.id, titleInput)
                        editingEpisode = null
                    }
                ) {
                    Text("ذخیره", color = palette.goldAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
