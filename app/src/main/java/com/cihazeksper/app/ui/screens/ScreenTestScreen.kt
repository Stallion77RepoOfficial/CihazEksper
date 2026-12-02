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
import androidx.compose.material.icons.filled.CheckCircle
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
import kotlinx.coroutines.delay
import kotlin.math.floor

private enum class ScreenSubTest(val title: String) {
    TOUCH_GRID("1. Dokunmatik"),
    MULTI_TOUCH("2. Çoklu Dokunma"),
    DEAD_PIXEL("3. Ölü Piksel")
}

@Composable
fun ScreenTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    var activeTab by remember { mutableStateOf(ScreenSubTest.TOUCH_GRID) }
    var fullScreenPixelIndex by remember { mutableStateOf<Int?>(null) }
    var pixelSweepDone by remember { mutableStateOf(false) }

    var touchGridStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var multiTouchStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var deadPixelStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var maxFingersSeen by remember { mutableStateOf(0) }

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

    // Tam ekran olu piksel taramasi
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
                        pixelSweepDone = true
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = "$label (${idx + 1}/${pixelColors.size}) — Sonraki renk için dokun",
                color = textColor.copy(alpha = 0.72f),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 36.dp)
            )
        }
        return
    }

    // Touch-Grid otomatik gecince 900ms sonra otomatik Coklu Dokunmaya gec
    LaunchedEffect(touchGridStatus) {
        if (touchGridStatus == TestStatus.PASS && activeTab == ScreenSubTest.TOUCH_GRID) {
            delay(900L)
            activeTab = ScreenSubTest.MULTI_TOUCH
        }
    }

    // Multi-Touch otomatik gecince 1000ms sonra otomatik Olu Piksele gec
    LaunchedEffect(multiTouchStatus) {
        if (multiTouchStatus == TestStatus.PASS && activeTab == ScreenSubTest.MULTI_TOUCH) {
            delay(1000L)
            activeTab = ScreenSubTest.DEAD_PIXEL
        }
    }

    // 3. asama da bitince hizli akistaysa otomatik Batarya/Sarj testine gec
    LaunchedEffect(deadPixelStatus) {
        if (deadPixelStatus != TestStatus.PENDING && onNextInFlow != null) {
            delay(900L)
            onNextInFlow()
        }
    }

    Scaffold(containerColor = NavyBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ekran & Dokunmatik Testi", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Otomatik doğrulamalı 3 aşamalı ekran testi", color = TextMuted, fontSize = 12.sp)
                }
            }

            // Asama gostergesi
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ScreenSubTest.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val st = when (tab) {
                        ScreenSubTest.TOUCH_GRID -> touchGridStatus
                        ScreenSubTest.MULTI_TOUCH -> multiTouchStatus
                        ScreenSubTest.DEAD_PIXEL -> deadPixelStatus
                    }
                    Surface(
                        onClick = { activeTab = tab },
                        color = if (selected) AccentBlue else CardBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(tab.title, color = if (selected) NavyBg else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(st.label, color = if (selected) NavyBg.copy(alpha = 0.8f) else statusColor(st), fontSize = 10.sp)
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    ScreenSubTest.TOUCH_GRID -> {
                        TouchGridAutoPanel(
                            passed = touchGridStatus == TestStatus.PASS,
                            onAutoPassed = { pct ->
                                if (touchGridStatus == TestStatus.PENDING) {
                                    touchGridStatus = TestStatus.PASS
                                    onResultRecorded(
                                        TestResult(
                                            category = TestCategory.SCREEN,
                                            testName = "Dokunmatik Izgara (Otomatik)",
                                            status = TestStatus.PASS,
                                            measuredValue = "%$pct hücre otomatik doğrulandı"
                                        )
                                    )
                                }
                            },
                            onSkipFailed = { pct ->
                                touchGridStatus = TestStatus.FAIL
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Dokunmatik Izgara (Otomatik)",
                                        status = TestStatus.FAIL,
                                        measuredValue = "Ölü bölge / eksik tarama (%$pct)"
                                    )
                                )
                                activeTab = ScreenSubTest.MULTI_TOUCH
                            }
                        )
                    }

                    ScreenSubTest.MULTI_TOUCH -> {
                        MultiTouchAutoPanel(
                            maxFingers = maxFingersSeen,
                            passed = multiTouchStatus == TestStatus.PASS,
                            onFingersDetected = { count ->
                                if (count > maxFingersSeen) maxFingersSeen = count
                                if (count >= 2 && multiTouchStatus == TestStatus.PENDING) {
                                    multiTouchStatus = TestStatus.PASS
                                    onResultRecorded(
                                        TestResult(
                                            category = TestCategory.SCREEN,
                                            testName = "Çoklu Dokunma (Otomatik)",
                                            status = TestStatus.PASS,
                                            measuredValue = "Aynı anda $count parmak algılandı"
                                        )
                                    )
                                }
                            },
                            onSkipFailed = {
                                multiTouchStatus = TestStatus.FAIL
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Çoklu Dokunma (Otomatik)",
                                        status = TestStatus.FAIL,
                                        measuredValue = "Çoklu dokunma algılanamadı (Maks $maxFingersSeen)"
                                    )
                                )
                                activeTab = ScreenSubTest.DEAD_PIXEL
                            }
                        )
                    }

                    ScreenSubTest.DEAD_PIXEL -> {
                        DeadPixelPanel(
                            sweepDone = pixelSweepDone,
                            status = deadPixelStatus,
                            onStartFullScreen = { fullScreenPixelIndex = 0 },
                            onMark = { st ->
                                deadPixelStatus = st
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Ölü Piksel & Yanık (RGB)",
                                        status = st,
                                        measuredValue = if (st == TestStatus.PASS) "6/6 tam ekran renk temiz" else "Ölü piksel / AMOLED yanığı tespit edildi"
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TouchGridAutoPanel(
    passed: Boolean,
    onAutoPassed: (Int) -> Unit,
    onSkipFailed: (Int) -> Unit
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
            val pct = (updated.size * 100) / total
            if (pct >= 96) {
                onAutoPassed(pct)
            }
        }
    }

    val pct = (touchedCells.size * 100) / total

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (passed) "✓ Dokunmatik Izgara Doğrulandı! Geçiliyor..." else "Parmağını tüm karelerde gezdir: %$pct (${touchedCells.size}/$total)",
                color = if (passed) AccentGreen else TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { touchedCells = emptySet() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Sıfırla", tint = AccentBlue)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CardBg, RoundedCornerShape(10.dp))
                .border(1.dp, if (passed) AccentGreen else CardBorder, RoundedCornerShape(10.dp))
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
                            color = if (hit) AccentGreen.copy(alpha = 0.78f) else Color.Transparent,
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

        if (!passed) {
            OutlinedButton(
                onClick = { onSkipFailed(pct) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) {
                Text("Ölü Bölge Var / Boyanmıyor — Sorunlu İşaretle & Geç", color = AccentAmber, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun MultiTouchAutoPanel(
    maxFingers: Int,
    passed: Boolean,
    onFingersDetected: (Int) -> Unit,
    onSkipFailed: () -> Unit
) {
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (passed) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen)
            Text(
                if (passed) "✓ Çoklu Dokunma Doğrulandı ($maxFingers parmak)! Geçiliyor..."
                else "Aynı anda 2 veya daha fazla parmağınızı ekrana koyun (Maks: $maxFingers)",
                color = if (passed) AccentGreen else TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CardBg, RoundedCornerShape(12.dp))
                .border(1.dp, if (passed) AccentGreen else CardBorder, RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pts = event.changes.filter { it.pressed }.map { it.position }
                            activePoints = pts
                            if (pts.isNotEmpty()) {
                                onFingersDetected(pts.size)
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (activePoints.isEmpty()) {
                Text(
                    if (passed) "✓ $maxFingers Parmak Algılandı" else "Buraya 2+ parmakla aynı anda dokunun",
                    color = if (passed) AccentGreen else TextMuted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                activePoints.forEach { pt ->
                    drawCircle(color = AccentBlue.copy(alpha = 0.45f), radius = 58f, center = pt)
                    drawCircle(color = AccentBlue, radius = 20f, center = pt)
                }
            }
        }

        if (!passed) {
            OutlinedButton(
                onClick = onSkipFailed,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) {
                Text("Çoklu Dokunma Algılamıyor — Sorunlu İşaretle & Geç", color = AccentAmber, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DeadPixelPanel(
    sweepDone: Boolean,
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
            Text("Tam Ekran Ölü Piksel ve Yanık Kontrolü", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "Ölü piksel ve ekran yanığı yalnızca görsel olarak tespit edilir. 6 tam ekran rengi sırayla inceleyin; ardından tek dokunuşla sonucu tamamlayın.",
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
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    if (sweepDone) "Renk Testini Tekrar Aç" else "Tam Ekran 6 Renk Taramasını Başlat",
                    color = NavyBg,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (sweepDone || status != TestStatus.PENDING) {
                Text("6 rengi incelediniz — ekranda ölü piksel veya yanık gördünüz mü?", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onMark(TestStatus.PASS) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Hayır, Ekran Temiz", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onMark(TestStatus.FAIL) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Evet, Kusur Var", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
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
