package com.bitwig.androidmixer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitwig.androidmixer.model.BrowserState
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode

@Composable
fun PresetBrowserDialog(
    browser: BrowserState,
    onAction: (String, Int) -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val visibleCategories = browser.categories.filter { it.exists && it.name.isNotBlank() }
    val visibleItems = browser.items.filter { it.exists && it.name.isNotBlank() }

    Dialog(
        onDismissRequest = { onAction("cancel", -1) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.85f)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = colors.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = browser.title.ifBlank { "Explorar Presets" },
                        color = colors.orange,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onAction("cancel", -1) }) {
                        Icon(Icons.Default.Close, "Cerrar", tint = colors.text)
                    }
                }

                // Content Type Tabs (Presets / Devices / etc.)
                if (browser.contentTypes.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        browser.contentTypes.forEachIndexed { idx, label ->
                            if (label.isNotBlank()) {
                                val selected = idx == browser.selectedContentTypeIndex
                                Text(
                                    text = label,
                                    color = when {
                                        selected && isEInk -> Color.White
                                        selected -> colors.orange
                                        else -> colors.mutedText
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when {
                                                selected && isEInk -> Color.Black
                                                selected -> colors.orange.copy(alpha = 0.16f)
                                                else -> colors.surfaceVariant
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            if (selected && !isEInk) colors.orange else colors.border,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable { onAction("set_content_type", idx) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Category filter chips
                if (visibleCategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleCategories.forEach { cat ->
                            Text(
                                text = cat.name,
                                color = when {
                                    cat.selected && isEInk -> Color.White
                                    cat.selected -> colors.green
                                    else -> colors.text
                                },
                                fontSize = 11.sp,
                                fontWeight = if (cat.selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            cat.selected && isEInk -> Color.Black
                                            cat.selected -> colors.green.copy(alpha = 0.18f)
                                            else -> colors.surfaceVariant
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (cat.selected && !isEInk) colors.green else colors.border,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onAction("select_category", cat.index) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Results list
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (visibleItems.isEmpty()) {
                        item {
                            Text(
                                text = "Sin elementos en \"${browser.selectedContentType.ifBlank { "esta pestaña" }}\"",
                                color = colors.mutedText,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    items(visibleItems, key = { it.index }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        item.selected && isEInk -> Color.Black
                                        item.selected -> colors.orange.copy(alpha = 0.22f)
                                        else -> colors.surface
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (item.selected && !isEInk) colors.orange else colors.border,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { onAction("select_item", item.index) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                color = if (item.selected && isEInk) Color.White else colors.text,
                                fontSize = 13.sp,
                                fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Pagination + Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onAction("scroll_up", -1) },
                            enabled = browser.canScrollUp
                        ) {
                            Text("Anterior", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onAction("scroll_down", -1) },
                            enabled = browser.canScrollDown
                        ) {
                            Text("Siguiente", fontSize = 12.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onAction("cancel", -1) }) {
                            Text("Cancelar", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { onAction("commit", -1) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEInk) Color.Black else colors.orange,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Cargar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
