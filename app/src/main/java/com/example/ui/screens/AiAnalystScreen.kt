package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.AiChatTurn
import com.example.data.firebase.AiMarketBrief
import com.example.data.model.ChartTimeframe
import com.example.data.model.MarketInstrument
import com.example.data.model.UiState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated

@Composable
fun AiAnalystScreen(
    instruments: List<MarketInstrument>,
    selectedSymbol: String,
    selectedTimeframe: ChartTimeframe,
    briefState: UiState<AiMarketBrief>?,
    chatMessages: List<AiChatTurn>,
    chatLoading: Boolean,
    chatError: String?,
    onSelectSymbol: (String) -> Unit,
    onGenerateBrief: (String) -> Unit,
    onSendChat: (String) -> Unit,
    onClearChat: () -> Unit
) {
    var promptInput by remember { mutableStateOf("") }
    val activeInstrument = remember(instruments, selectedSymbol) {
        instruments.firstOrNull { it.symbol == selectedSymbol } ?: instruments.first()
    }

    val quickPrompts = remember(activeInstrument.symbol) {
        listOf(
            "What is the technical & macro outlook for ${activeInstrument.symbol}?",
            "Key upcoming USD & central bank catalysts this week?",
            "Explain Gold (XAU/USD) vs US yields correlation",
            "How do BOS, FVG, and Order Blocks align on ${selectedTimeframe.label}?"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "AI Market Analyst",
                    subtitle = "Structured technical setup briefs & grounded macro Q&A via Gemini"
                )
            }

            // Instrument Picker + Structured Brief Trigger
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    instruments.take(12).forEach { inst ->
                        FilterChip(
                            selected = inst.symbol == activeInstrument.symbol,
                            onClick = { onSelectSymbol(inst.symbol) },
                            label = { Text(inst.symbol) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanTelemetry.copy(alpha = 0.2f),
                                selectedLabelColor = CyanTelemetry
                            )
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TerminalSurface),
                    border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanTelemetry)
                                Text(
                                    text = "${activeInstrument.symbol} · ${selectedTimeframe.label} Setup Brief",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = { onGenerateBrief(activeInstrument.symbol) },
                                enabled = briefState !is UiState.Loading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldBull,
                                    contentColor = Color(0xFF022C22)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("generate_ai_brief_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (briefState == null) "Analyze" else "Refresh", fontWeight = FontWeight.Bold)
                            }
                        }

                        when (briefState) {
                            null -> {
                                Text(
                                    text = "Tap Analyze to synthesize current candle structure, support/resistance levels, and upcoming economic catalysts for ${activeInstrument.symbol}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is UiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CyanTelemetry, strokeWidth = 2.5.dp)
                                    Text(
                                        text = "Analyzing ${activeInstrument.symbol} market structure & macro catalysts...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyanTelemetry
                                    )
                                }
                            }
                            is UiState.Error -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = briefState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            is UiState.Success -> {
                                val brief = briefState.data
                                val (biasBg, biasFg) = when (brief.bias.uppercase()) {
                                    "BULLISH" -> EmeraldBull.copy(alpha = 0.18f) to EmeraldBull
                                    "BEARISH" -> CrimsonBear.copy(alpha = 0.18f) to CrimsonBear
                                    else -> GoldAccent.copy(alpha = 0.18f) to GoldAccent
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(color = biasBg, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = "BIAS: ${brief.bias}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = biasFg,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(color = CyanTelemetry.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = "CONFIDENCE: ${brief.confidence}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyanTelemetry,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(brief.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                BriefDetailBlock("Key Levels & Liquidity", brief.keyLevels)
                                BriefDetailBlock("Macro Catalysts", brief.catalysts)
                                Text(
                                    text = "Risk Note: ${brief.riskNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldAccent
                                )
                            }
                        }
                    }
                }
            }

            // Quick Prompt Suggestions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ask Market Analyst", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (chatMessages.isNotEmpty()) {
                        OutlinedButton(onClick = onClearChat) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { suggestion ->
                        FilterChip(
                            selected = false,
                            onClick = { if (!chatLoading) onSendChat(suggestion) },
                            label = { Text(suggestion, maxLines = 1) }
                        )
                    }
                }
            }

            if (!chatError.isNullOrBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = chatError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (chatMessages.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TerminalSurfaceElevated),
                        border = BorderStroke(1.dp, GridOutline),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Ask about currency pairs, XAU/USD drivers, central bank policy, or SMC price action. Responses use live/delayed terminal prices and calendar data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(chatMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isUser) EmeraldBull.copy(alpha = 0.18f) else TerminalSurface,
                            border = BorderStroke(
                                1.dp,
                                if (msg.isUser) EmeraldBull.copy(alpha = 0.45f) else GridOutline
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (msg.isUser) "You" else if (msg.isStreaming) "Xsychofx AI · Streaming..." else "Xsychofx AI Analyst",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isUser) EmeraldBull else CyanTelemetry,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = msg.text.ifBlank { "..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Chat Input Bar
        Surface(
            color = TerminalSurface,
            border = BorderStroke(1.dp, GridOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("Ask about FX, Gold, CPI/FOMC, or technicals...") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanTelemetry,
                        unfocusedBorderColor = GridOutline,
                        focusedContainerColor = ObsidianBackground,
                        unfocusedContainerColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Surface(
                    color = if (promptInput.isNotBlank() && !chatLoading) EmeraldBull else TerminalSurfaceElevated,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            val trimmed = promptInput.trim()
                            if (trimmed.isNotEmpty() && !chatLoading) {
                                promptInput = ""
                                onSendChat(trimmed)
                            }
                        },
                        enabled = promptInput.isNotBlank() && !chatLoading,
                        modifier = Modifier.testTag("ai_chat_send_button")
                    ) {
                        if (chatLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CyanTelemetry, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send prompt to Gemini",
                                tint = if (promptInput.isNotBlank()) Color(0xFF022C22) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BriefDetailBlock(title: String, body: String) {
    Surface(
        color = TerminalSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = CyanTelemetry, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
