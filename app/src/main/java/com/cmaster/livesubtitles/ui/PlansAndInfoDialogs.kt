package com.cmaster.livesubtitles.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.SubtitleEntry
import com.cmaster.livesubtitles.ui.theme.CmasterColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class InfoTopic(val title: String, val body: String) {
    ADVANCED_TRANSLATOR(
        title = "Advanced Translator",
        body = "Uses natural, context-aware subtitle phrasing when a Gemini or OpenAI API key is configured. In Free Cloud mode, Cmaster optimizes sentence segmentation and caching for low-latency streaming translations."
    ),
    TAP_THROUGH(
        title = "Tap-through Mode",
        body = "When enabled, touches pass straight through the floating subtitle window to YouTube, browsers, or games underneath. You can unlock touch anytime from the persistent Cmaster notification or inside the app."
    ),
    OFFLINE(
        title = "Offline Mode",
        body = "Hints Android's SpeechRecognizer to prefer downloaded on-device language packs for lower latency and offline live captions. Translation still uses cloud engines when connected."
    )
}

@Composable
fun InfoDialog(topic: InfoTopic, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CmasterColors.SurfaceSheet,
        title = { Text(topic.title, color = CmasterColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = { Text(topic.body, color = CmasterColors.TextSecondary, fontSize = 14.sp, lineHeight = 20.sp) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it", color = CmasterColors.GlowSoft, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun TtsSettingsDialog(
    settings: CmasterSettings,
    onUpdate: ((CmasterSettings) -> CmasterSettings) -> Unit,
    onTestSpeak: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CmasterColors.SurfaceSheet,
        title = { Text("Speak Translations", color = CmasterColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Headphones are recommended so the mic doesn't pick up spoken output.",
                    color = CmasterColors.TextSecondary,
                    fontSize = 13.sp
                )
                Text(
                    "Speech Rate: ${"%.1f".format(settings.ttsRate)}×",
                    color = CmasterColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = settings.ttsRate,
                    onValueChange = { r -> onUpdate { it.copy(ttsRate = r) } },
                    valueRange = 0.6f..1.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = CmasterColors.GlowBright,
                        activeTrackColor = CmasterColors.GlowBright
                    )
                )
                Text(
                    "Pitch: ${"%.1f".format(settings.ttsPitch)}×",
                    color = CmasterColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = settings.ttsPitch,
                    onValueChange = { p -> onUpdate { it.copy(ttsPitch = p) } },
                    valueRange = 0.7f..1.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = CmasterColors.GlowBright,
                        activeTrackColor = CmasterColors.GlowBright
                    )
                )
                OutlinedButton(
                    onClick = onTestSpeak,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Test Voice", color = CmasterColors.GlowSoft)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = CmasterColors.GlowSoft, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun PlansDialog(
    settings: CmasterSettings,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CmasterColors.SurfaceSheet,
        title = {
            Text("Cmaster Plans", color = CmasterColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PlanCard(
                    title = "Free Unlimited (Active)",
                    price = "$0 / forever",
                    desc = "Live mic captions, Acoustic phone audio, free cloud translation, and full floating overlay customization.",
                    highlight = true
                )
                PlanCard(
                    title = "BYOK AI Pro",
                    price = "Your API Key",
                    desc = "Paste a free-tier Gemini key, OpenAI Whisper/GPT-4o mini key, or DeepL key in Subtitle Settings for silent internal Phone Audio capture & studio-grade translations.",
                    highlight = false
                )
                Text(
                    text = "Phone audio uses Android's screen capture permission strictly for audio playback—no screen video is ever recorded or uploaded.",
                    color = CmasterColors.TextMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CmasterColors.GlowBright)
            ) {
                Text("Awesome", color = Color.White)
            }
        }
    )
}

@Composable
private fun PlanCard(title: String, price: String, desc: String, highlight: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlight) Color(0xFF172852) else CmasterColors.SurfaceCardAlt)
            .border(
                1.dp,
                if (highlight) CmasterColors.GlowBright else CmasterColors.BorderSubtle,
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = CmasterColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                price,
                color = if (highlight) CmasterColors.AmberText else CmasterColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(desc, color = CmasterColors.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
fun SignInDialog(
    currentEmail: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var email by remember { mutableStateOf(currentEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CmasterColors.SurfaceSheet,
        title = { Text("Cmaster Account", color = CmasterColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Save your local profile identifier. API keys and settings stay strictly on your device.",
                    color = CmasterColors.TextSecondary,
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CmasterColors.GlowBright,
                        unfocusedBorderColor = CmasterColors.BorderSubtle,
                        focusedTextColor = CmasterColors.TextPrimary,
                        unfocusedTextColor = CmasterColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(email.trim())
                onDismiss()
            }) {
                Text("Save", color = CmasterColors.GlowSoft, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CmasterColors.TextSecondary)
            }
        }
    )
}

@Composable
fun SupportDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CmasterColors.SurfaceSheet,
        title = { Text("Support & Legal", color = CmasterColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Cmaster v1.0.0 — Real-time voice translator & live floating captions for Android 10+.",
                    color = CmasterColors.TextSecondary,
                    fontSize = 13.sp
                )
                LinkRow("Privacy Policy") {
                    openUrl(context, "https://live-subtitles.com/privacy")
                }
                LinkRow("Terms of Use") {
                    openUrl(context, "https://live-subtitles.com/terms")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = CmasterColors.GlowSoft)
            }
        }
    )
}

@Composable
private fun LinkRow(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CmasterColors.SurfaceCardAlt)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(label, color = CmasterColors.GlowSoft, fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
                Text("Live Transcript", color = CmasterColors.TextPrimary, fontWeight = FontWeight.Bold)
                TextButton(onClick = onClear) {
                    Text("Clear", color = CmasterColors.DangerRed, fontSize = 13.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (entries.isEmpty()) {
                    Text("No captured subtitles yet.", color = CmasterColors.TextMuted, fontSize = 13.sp)
                } else {
                    entries.forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CmasterColors.SurfaceCardAlt)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "S${entry.speakerId} · ${timeFmt.format(Date(entry.timestampMs))}",
                                color = CmasterColors.TextMuted,
                                fontSize = 10.5.sp
                            )
                            Text(
                                text = entry.originalText,
                                color = Color.White,
                                fontSize = 13.5.sp
                            )
                            if (entry.translatedText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.translatedText,
                                    color = CmasterColors.AmberText,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val txt = entries.joinToString("\n\n") { e ->
                    buildString {
                        append("[${timeFmt.format(Date(e.timestampMs))}] ${e.originalText}")
                        if (e.translatedText.isNotBlank()) append("\n→ ${e.translatedText}")
                    }
                }
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("Cmaster Transcript", txt))
                Toast.makeText(context, "Transcript copied!", Toast.LENGTH_SHORT).show()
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

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
