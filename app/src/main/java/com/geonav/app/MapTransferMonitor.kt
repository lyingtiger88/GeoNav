package com.geonav.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime

enum class MapTransferEventType {
    NETWORK_REQUEST,
    NETWORK_LOADED,
    CACHE_REQUEST,
    CACHE_LOADED,
    FAILED,
    WEATHER_FAILED,
    CANCELLED,
    INFO
}

data class MapTransferEvent(
    val type: MapTransferEventType,
    val message: String
)

data class MapTransferState(
    val networkRequested: Int = 0,
    val networkLoaded: Int = 0,
    val cacheRequested: Int = 0,
    val cacheLoaded: Int = 0,
    val activeRequests: Int = 0,
    val errors: Int = 0,
    val logs: List<String> = emptyList()
) {
    fun record(event: MapTransferEvent): MapTransferState {
        val updated = when (event.type) {
            MapTransferEventType.NETWORK_REQUEST ->
                copy(networkRequested = networkRequested + 1, activeRequests = activeRequests + 1)
            MapTransferEventType.NETWORK_LOADED ->
                copy(networkLoaded = networkLoaded + 1, activeRequests = (activeRequests - 1).coerceAtLeast(0))
            MapTransferEventType.CACHE_REQUEST ->
                copy(cacheRequested = cacheRequested + 1)
            MapTransferEventType.CACHE_LOADED ->
                copy(cacheLoaded = cacheLoaded + 1)
            MapTransferEventType.FAILED ->
                copy(errors = errors + 1, activeRequests = (activeRequests - 1).coerceAtLeast(0))
            MapTransferEventType.WEATHER_FAILED ->
                copy(errors = errors + 1)
            MapTransferEventType.CANCELLED ->
                copy(activeRequests = (activeRequests - 1).coerceAtLeast(0))
            MapTransferEventType.INFO -> this
        }
        val timestamp = LocalTime.now().toString().take(8)
        return updated.copy(logs = (listOf("$timestamp  ${event.message}") + updated.logs).take(40))
    }
}

@Composable
fun MapTransferPanel(
    state: MapTransferState,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xF2111F34),
        shape = RoundedCornerShape(15.dp),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Color(0xFF00D9F5), modifier = Modifier.size(18.dp))
                Text(
                    "دانلود نقشه و وضعیت اتصال",
                    color = Color(0xFFF3F7FC),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 7.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (state.activeRequests > 0) "در حال دریافت: ${state.activeRequests}" else "بدون دانلود فعال",
                    color = if (state.activeRequests > 0) Color(0xFF62D8C7) else Color(0xFF9BAEC5),
                    fontSize = 10.sp
                )
                IconButton(onClick = onToggle, modifier = Modifier.size(28.dp)) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "جمع کردن گزارش" else "نمایش گزارش",
                        tint = Color(0xFF9BAEC5)
                    )
                }
            }
            if (expanded) {
                if (state.activeRequests > 0) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 7.dp),
                        color = Color(0xFF00D9F5),
                        trackColor = Color(0xFF30435B)
                    )
                } else {
                    Text(
                        "در حال حاضر درخواست دانلود شبکه‌ای فعال نیست؛ با حرکت یا بزرگ‌نمایی نقشه درخواست‌های جدید ثبت می‌شوند.",
                        color = Color(0xFF9BAEC5),
                        fontSize = 9.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TransferCounter("درخواست شبکه", state.networkRequested)
                    TransferCounter("دریافت موفق", state.networkLoaded)
                    TransferCounter("از حافظه", state.cacheLoaded)
                    TransferCounter("خطا", state.errors)
                }
                Text("گزارش اتصال", color = Color(0xFF00D9F5), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 7.dp, bottom = 3.dp))
                if (state.logs.isEmpty()) {
                    Text("هنوز رویداد شبکه‌ای ثبت نشده است.", color = Color(0xFF9BAEC5), fontSize = 10.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 112.dp), reverseLayout = false) {
                        items(state.logs.take(8)) { line ->
                            Text(line, color = Color(0xFFD8E4F2), fontSize = 9.sp, lineHeight = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferCounter(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), color = Color(0xFFF3F7FC), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Color(0xFF9BAEC5), fontSize = 8.sp)
    }
}
