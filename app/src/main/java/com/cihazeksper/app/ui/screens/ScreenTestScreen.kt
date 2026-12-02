package com.cihazeksper.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.theme.*
import kotlin.math.floor

private enum class ScreenSubTest(val title: String) {
    DEAD_PIXEL("Ölü Piksel (RGB)"),
    TOUCH_GRID("Dokunmatik Izgara"),
    MULTI_TOUCH("Çoklu Dokunma")
}

@Composable
fun ScreenTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    var activeTab by remember { mutableStateOf(ScreenSubTest.DEAD_PIXEL) }
    var fullScreenPixelIndex by remember { mutableStateOf<Int?>(null) }

    var deadPixelStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var touchGridStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var multiTouchStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var maxFingersSeen by remember { mutableStateOf(0) }
    var gridCoveragePct by remember { mutableStateOf(0) }

    val pixelColors = remember {
        listOf(
            "Kırmızı (#FF0000)" to Color.Red,
            "Yeşil (#00FF00)" to Color.Green,
            "Mavi (#0000FF)" to Color.Blue,
            "Beyaz (#FFFFFF)" to Color.White,
            "Siyah (#000000)" to Color.Black,
            "Gri (#808080)" to Color.Gray
        )
    }

    // Tam ekran olu piksel modu
    if (fullScreenPixelIndex != null) {
        val idx = fullScreenPixelIndex!!
        val (label, color) = pixelColors[idx]
        val textColor = if (color == Color.White || color == Color.Green) Color.Black else Color.White
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color)
                .clickable {
                    if (idx + 1 < pixelColors.size) {
                        fullScreenPixelIndex = idx + 1
                    } else {
                        fullScreenPixelIndex = null
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = "$label (${idx + 1}/${pixelColors.size}) — Sonraki renk için dokun",
                color = textColor.copy(alpha = 0.7f),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 36.dp)
            )
        }
        return
    }

    Scaffold(containerColor = NavyBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ust Bar
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ekran & Dokunmatik Testi", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Ölü piksel, dokunmatik ölü bölge ve çoklu dokunma", color = TextMuted, fontSize = 12.sp)
                }
            }

            // Alt Test Sekmeleri
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScreenSubTest.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val tabStatus = when (tab) {
                        ScreenSubTest.DEAD_PIXEL -> deadPixelStatus
                        ScreenSubTest.TOUCH_GRID -> touchGridStatus
                        ScreenSubTest.MULTI_TOUCH -> multiTouchStatus
                    }
                    Surface(
                        onClick = { activeTab = tab },
                        color = if (selected) AccentBlue else CardBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab.title,
                                color = if (selected) NavyBg else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = tabStatus.label,
                                color = if (selected) NavyBg.copy(alpha = 0.8f) else statusColor(tabStatus),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // Aktif Test Icerigi
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    ScreenSubTest.DEAD_PIXEL -> {
                        DeadPixelPanel(
                            status = deadPixelStatus,
                            onStartFullScreen = { fullScreenPixelIndex = 0 },
                            onMark = { st ->
                                deadPixelStatus = st
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Ölü Piksel & Yanık (RGB)",
                                        status = st,
                                        measuredValue = if (st == TestStatus.PASS) "6/6 renk temiz" else "Piksel/yanık kusuru işaretlendi"
                                    )
                                )
                            }
                        )
                    }
                    ScreenSubTest.TOUCH_GRID -> {
                        TouchGridPanel(
                            onProgress = { pct ->
                                gridCoveragePct = pct
                                if (pct >= 95 && touchGridStatus == TestStatus.PENDING) {
                                    touchGridStatus = TestStatus.PASS
                                    onResultRecorded(
                                        TestResult(
                                            category = TestCategory.SCREEN,
                                            testName = "Dokunmatik Izgara (Touch-Grid)",
                                            status = TestStatus.PASS,
                                            measuredValue = "%$pct hücre doğrulandı"
                                        )
                                    )
                                }
                            },
                            onMark = { st, pct ->
                                touchGridStatus = st
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Dokunmatik Izgara (Touch-Grid)",
                                        status = st,
                                        measuredValue = "%$pct hücre tarandı"
                                    )
                                )
                            }
                        )
                    }
                    ScreenSubTest.MULTI_TOUCH -> {
                        MultiTouchPanel(
                            maxFingers = maxFingersSeen,
                            onMaxFingersUpdated = { count ->
                                if (count > maxFingersSeen) {
                                    maxFingersSeen = count
                                    if (count >= 2 && multiTouchStatus == TestStatus.PENDING) {
                                        multiTouchStatus = TestStatus.PASS
                                        onResultRecorded(
                                            TestResult(
                                                category = TestCategory.SCREEN,
                                                testName = "Çoklu Dokunma (Multi-Touch)",
                                                status = TestStatus.PASS,
                                                measuredValue = "Aynı anda $count parmak algılandı"
                                            )
                                        )
                                    }
                                }
                            },
                            onMark = { st ->
                                multiTouchStatus = st
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Çoklu Dokunma (Multi-Touch)",
                                        status = st,
                                        measuredValue = "Maks. $maxFingersSeen parmak"
                                    )
                                )
                            }
                        )
                    }
                }
            }

            if (onNextInFlow != null) {
                Button(
                    onClick = onNextInFlow,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Sonraki Adım: Batarya & Şarj Soketi →", color = NavyBg, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DeadPixelPanel(
    status: TestStatus,
    onStartFullScreen: () -> Unit,
    onMark: (TestStatus) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Tam Ekran Ölü Piksel ve AMOLED Yanığı Kontrolü", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "Ekranda sırasıyla Kırmızı, Yeşil, Mavi, Beyaz, Siyah ve Gri tam ekran açılır. Her renkte sabit kalan nokta, gölge veya yanık izi olup olmadığını kontrol edip dokunarak ilerleyin.",
                color = TextMuted,
                fontSize = 13.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black, Color.Gray).forEach { c ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .background(c, RoundedCornerShape(6.dp))
                            .border(1.dp, CardBorder, RoundedCornerShape(6.dp))
                    )
                }
            }

            Button(
                onClick = onStartFullScreen,
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Tam Ekran Renk Testini Başlat", color = NavyBg, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.weight(1f))

            Text("Test Sonucunu İşaretle (Mevcut: ${status.label})", color = TextMuted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onMark(TestStatus.PASS) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = NavyBg)
                    Spacer(Modifier.width(4.dp))
                    Text("Ekran Temiz", color = NavyBg, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onMark(TestStatus.FAIL) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = TextPrimary)
                    Spacer(Modifier.width(4.dp))
                    Text("Kusur Var", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TouchGridPanel(
    onProgress: (Int) -> Unit,
    onMark: (TestStatus, Int) -> Unit
) {
    val cols = 6
    val rows = 9
    val total = cols * rows
    var touchedCells by remember { mutableStateOf(setOf<Int>()) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    fun markPoint(offset: Offset) {
        if (boxSize.width == 0 || boxSize.height == 0) return
        val c = floor((offset.x / boxSize.width) * cols).toInt().coerceIn(0, cols - 1)
        val r = floor((offset.y / boxSize.height) * rows).toInt().coerceIn(0, rows - 1)
        val idx = r * cols + c
        if (idx !in touchedCells) {
            val updated = touchedCells + idx
            touchedCells = updated
            onProgress((updated.size * 100) / total)
        }
    }

    val pct = (touchedCells.size * 100) / total

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Parmağını tüm karelerde gezdir: %$pct (${touchedCells.size}/$total)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { touchedCells = emptySet(); onProgress(0) }) {
                Icon(Icons.Default.Refresh, contentDescription = "Sıfırla", tint = AccentBlue)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CardBg, RoundedCornerShape(10.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                .onSizeChanged { boxSize = it }
                .pointerInput(Unit) {
                    detectTapGestures { offset -> markPoint(offset) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        markPoint(change.position)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / cols
                val cellH = size.height / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        val hit = idx in touchedCells
                        drawRect(
                            color = if (hit) AccentGreen.copy(alpha = 0.72f) else Color.Transparent,
                            topLeft = Offset(c * cellW + 2f, r * cellH + 2f),
                            size = androidx.compose.ui.geometry.Size(cellW - 4f, cellH - 4f)
                        )
                        drawRect(
                            color = CardBorder,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = androidx.compose.ui.geometry.Size(cellW, cellH),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onMark(TestStatus.PASS, pct) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                modifier = Modifier.weight(1f)
            ) {
                Text("Dokunmatik Sağlam", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Button(
                onClick = { onMark(TestStatus.FAIL, pct) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                modifier = Modifier.weight(1f)
            ) {
                Text("Ölü Bölge Var", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun MultiTouchPanel(
    maxFingers: Int,
    onMaxFingersUpdated: (Int) -> Unit,
    onMark: (TestStatus) -> Unit
) {
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Ekrana aynı anda 2 veya daha fazla parmakla dokun (Aktif: ${activePoints.size} | Maksimum: $maxFingers)",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CardBg, RoundedCornerShape(12.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pts = event.changes.filter { it.pressed }.map { it.position }
                            activePoints = pts
                            if (pts.isNotEmpty()) {
                                onMaxFingersUpdated(pts.size)
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (activePoints.isEmpty()) {
                Text("Buraya çoklu parmakla dokunun", color = TextMuted, fontSize = 14.sp)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                activePoints.forEach { pt ->
                    drawCircle(color = AccentBlue.copy(alpha = 0.45f), radius = 56f, center = pt)
                    drawCircle(color = AccentBlue, radius = 18f, center = pt)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onMark(TestStatus.PASS) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                modifier = Modifier.weight(1f)
            ) {
                Text("Çoklu Dokunma Geçti", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Button(
                onClick = { onMark(TestStatus.FAIL) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                modifier = Modifier.weight(1f)
            ) {
                Text("Sorunlu", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

fun statusColor(status: TestStatus): Color = when (status) {
    TestStatus.PASS -> AccentGreen
    TestStatus.WARN -> AccentAmber
    TestStatus.FAIL -> AccentRed
    TestStatus.PENDING -> TextMuted
}
