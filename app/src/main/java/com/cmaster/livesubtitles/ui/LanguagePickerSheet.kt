package com.cmaster.livesubtitles.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.data.OcrScript
import com.cmaster.livesubtitles.data.SubtitleEntry
import com.cmaster.livesubtitles.ui.theme.CmasterColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScriptPickerSheet(
    selected: OcrScript,
    onSelect: (OcrScript) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CmasterColors.SurfaceSheet
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "OCR Subtitle Script",
                color = CmasterColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "All 5 scripts are bundled offline — zero download needed.",
                color = CmasterColors.TextSecondary,
                fontSize = 13.sp
            )
            OcrScript.entries.forEach { script ->
                val active = script == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) Color(0xFF192E5E) else CmasterColors.SurfaceCardAlt)
                        .border(1.dp, if (active) CmasterColors.GlowBright else CmasterColors.BorderSubtle, RoundedCornerShape(14.dp))
                        .clickable {
                            onSelect(script)
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(script.flag, fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = script.label,
                        color = CmasterColors.TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetLanguageSheet(
    selectedCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) Languages.ALL
        else Languages.ALL.filter {
            it.englishName.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CmasterColors.SurfaceSheet
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.84f).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Offline Target Languages",
                color = CmasterColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "57 languages · 100% on-device via ML Kit",
                color = CmasterColors.TextSecondary,
                fontSize = 12.5.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search language…", color = CmasterColors.TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CmasterColors.TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CmasterColors.SurfaceCard,
                    unfocusedContainerColor = CmasterColors.SurfaceCard,
                    focusedBorderColor = CmasterColors.GlowBright,
                    unfocusedBorderColor = CmasterColors.BorderSubtle,
                    focusedTextColor = CmasterColors.TextPrimary,
                    unfocusedTextColor = CmasterColors.TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.code }) { item ->
                    val active = item.code == selectedCode
                    Box(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) CmasterColors.Amber else Color(0xFF0D1326))
                            .border(1.dp, if (active) Color.Transparent else CmasterColors.BorderSubtle, RoundedCornerShape(10.dp))
                            .clickable {
                                onSelect(item.code)
                                onDismiss()
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.nativeName,
                            color = if (active) Color(0xFF0B0F1A) else CmasterColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TranscriptHistoryDialog(
    entries: List<SubtitleEntry>,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CmasterColors.SurfaceSheet,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("OCR History", color = CmasterColors.TextPrimary, fontWeight = FontWeight.Bold)
                TextButton(onClick = onClear) {
                    Text("Clear", color = CmasterColors.DangerRed, fontSize = 13.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                entries.forEach { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CmasterColors.SurfaceCardAlt)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${timeFmt.format(Date(entry.timestampMs))} · ${entry.latencyMs}ms",
                            color = CmasterColors.TextMuted,
                            fontSize = 10.5.sp
                        )
                        Text(entry.originalText, color = Color.White, fontSize = 13.5.sp)
                        if (entry.translatedText.isNotBlank()) {
                            Text(entry.translatedText, color = CmasterColors.AmberText, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val txt = entries.joinToString("\n\n") { e ->
                    buildString {
                        append(e.originalText)
                        if (e.translatedText.isNotBlank()) append("\n→ ${e.translatedText}")
                    }
                }
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("Cmaster OCR", txt))
                Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
            }) {
                Text("Copy All", color = CmasterColors.GlowSoft, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = CmasterColors.TextSecondary)
            }
        }
    )
}
