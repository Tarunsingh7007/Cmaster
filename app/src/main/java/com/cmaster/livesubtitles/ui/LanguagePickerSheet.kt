package com.cmaster.livesubtitles.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cmaster.livesubtitles.data.LanguageItem
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.ui.theme.CmasterColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerSheet(
    isSourcePicker: Boolean,
    selectedSourceCode: String,
    selectedTargetCode: String,
    onSelect: (String) -> Unit,
    onSwap: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val baseList: List<LanguageItem> = if (isSourcePicker) {
        Languages.SPEECH_LANGUAGES
    } else {
        Languages.ALL
    }

    val filtered = remember(query, baseList) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) baseList
        else baseList.filter {
            it.englishName.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
        }
    }

    val srcItem = Languages.byCode(selectedSourceCode)
    val tgtItem = Languages.byCode(selectedTargetCode)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CmasterColors.SurfaceSheet,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isSourcePicker) "50+ speech languages" else "70+ target languages",
                color = CmasterColors.TextPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (isSourcePicker) "Pick the language you hear, or Auto Detect"
                else "Pick the language to translate into",
                color = CmasterColors.TextSecondary,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search language…", color = CmasterColors.TextMuted, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = CmasterColors.TextSecondary
                    )
                },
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

            // 3-column grid of native-script language pills (mirrors Screenshot 9!)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.code }) { item ->
                    val isSelected = if (isSourcePicker) {
                        item.code == selectedSourceCode
                    } else {
                        item.code == selectedTargetCode
                    }
                    val bgColor = when {
                        isSelected && !isSourcePicker -> CmasterColors.Amber
                        isSelected && isSourcePicker -> Color.White
                        else -> Color(0xFF0D1326)
                    }
                    val txtColor = when {
                        isSelected -> Color(0xFF0B0F1A)
                        else -> CmasterColors.TextPrimary
                    }

                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) Color.Transparent else CmasterColors.BorderSubtle,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onSelect(item.code)
                                onDismiss()
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.nativeName,
                            color = txtColor,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom pinned pair summary pill (matching Screenshot 9!)
            Row(
                modifier = Modifier
                    .padding(top = 6.dp, bottom = 18.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF1A223D))
                    .border(1.dp, CmasterColors.BorderSubtle, RoundedCornerShape(24.dp))
                    .clickable(onClick = onSwap)
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(text = srcItem.flag, fontSize = 17.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = srcItem.nativeName,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = "Swap",
                    tint = Color(0xFF93C5FD),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = tgtItem.flag, fontSize = 17.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tgtItem.nativeName,
                    color = CmasterColors.AmberText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
