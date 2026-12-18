package com.cihazeksper.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.math.roundToInt

private enum class ScreenSubTest(val title: String) {
    TOUCH_GRID("Dokunmatik"),
    MULTI_TOUCH("Çoklu Dokunma"),
    DEAD_PIXEL("Ölü Piksel")
}

private enum class GridDensity(val label: String, val cols: Int, val rows: Int) {
    SMALL("5x8", 5, 8),
    MEDIUM("6x9", 6, 9),
    LARGE("8x12", 8, 12)
}

private tailrec fun Context.findScreenActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findScreenActivity()
    else -> null
}

private fun readScreenMetrics(context: Context): String {
    return runCatching {
        val dm = context.resources.displayMetrics
        val displayMgr = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = displayMgr.getDisplay(Display.DEFAULT_DISPLAY)
        val hz = display?.refreshRate?.roundToInt()?.coerceAtLeast(30) ?: 60
        val hdr = if (display?.isHdr == true) ", HDR" else ""
        "${dm.widthPixels}x${dm.heightPixels} px, ${dm.densityDpi} dpi, $hz Hz$hdr"
    }.getOrDefault("-")
}

@Composable
fun ScreenTestScreen(
    autoMaxBrightness: Boolean = false,
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val displaySpecs = remember(context) { readScreenMetrics(context) }

    var activeTabName by rememberSaveable { mutableStateOf(ScreenSubTest.TOUCH_GRID.name) }
    val activeTab = remember(activeTabName) { ScreenSubTest.valueOf(activeTabName) }

    var gridDensityName by rememberSaveable { mutableStateOf(GridDensity.MEDIUM.name) }
    val gridDensity = remember(gridDensityName) { GridDensity.valueOf(gridDensityName) }
    var requiredFingers by rememberSaveable { mutableIntStateOf(2) }
    var brightnessLevel by rememberSaveable(autoMaxBrightness) {
        mutableFloatStateOf(if (autoMaxBrightness) 1f else -1f)
    } // -1f = sistem otomatik

    var fullScreenPixelIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var pixelSweepDone by rememberSaveable { mutableStateOf(false) }

    var touchGridStatusName by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var multiTouchStatusName by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var deadPixelStatusName by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var maxFingersSeen by rememberSaveable { mutableIntStateOf(0) }

    val touchGridStatus = TestStatus.valueOf(touchGridStatusName)
    val multiTouchStatus = TestStatus.valueOf(multiTouchStatusName)
    val deadPixelStatus = TestStatus.valueOf(deadPixelStatusName)

    // Pencere parlakligini guvenle uygula ve ekrandan cikarken sisteme iade et
    DisposableEffect(context, brightnessLevel) {
        val window = context.findScreenActivity()?.window
        if (window != null) {
            val lp = window.attributes
            lp.screenBrightness = brightnessLevel
            window.attributes = lp
        }
        onDispose {
            val w = context.findScreenActivity()?.window
            if (w != null && brightnessLevel >= 0f) {
                val lp = w.attributes
                lp.screenBrightness = -1f
                w.attributes = lp
            }
        }
    }

    val pixelColors = remember {
        listOf(
            "Kırmızı" to Color.Red,
            "Yeşil" to Color.Green,
            "Mavi" to Color.Blue,
            "Beyaz" to Color.White,
            "Siyah" to Color.Black,
            "Gri" to Color.Gray
        )
    }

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
                text = "$label (${idx + 1}/${pixelColors.size}) Sonraki için dokunun",
                color = textColor.copy(alpha = 0.72f),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 36.dp)
            )
        }
        return
    }

    LaunchedEffect(touchGridStatusName) {
        if (touchGridStatus == TestStatus.PASS && activeTab == ScreenSubTest.TOUCH_GRID) {
            delay(700L)
            activeTabName = ScreenSubTest.MULTI_TOUCH.name
        }
    }

    LaunchedEffect(multiTouchStatusName) {
        if (multiTouchStatus == TestStatus.PASS && activeTab == ScreenSubTest.MULTI_TOUCH) {
            delay(700L)
            activeTabName = ScreenSubTest.DEAD_PIXEL.name
        }
    }

    LaunchedEffect(deadPixelStatusName) {
        if (deadPixelStatus != TestStatus.PENDING && onNextInFlow != null) {
            delay(700L)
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
            DiagnosticTopBar(
                title = "Ekran",
                subtitle = displaySpecs,
                onBack = onBack
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ScreenSubTest.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val st = when (tab) {
                        ScreenSubTest.TOUCH_GRID -> touchGridStatus
                        ScreenSubTest.MULTI_TOUCH -> multiTouchStatus
                        ScreenSubTest.DEAD_PIXEL -> deadPixelStatus
                    }
                    Surface(
                        onClick = { activeTabName = tab.name },
                        color = if (selected) AccentBlue else CardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (selected) AccentBlue else CardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(tab.title, color = if (selected) Color.White else TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(st.label, color = if (selected) Color.White.copy(alpha = 0.85f) else statusColorClean(st), fontSize = 10.sp)
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    ScreenSubTest.TOUCH_GRID -> {
                        TouchGridAutoPanel(
                            density = gridDensity,
                            passed = touchGridStatus == TestStatus.PASS,
                            onChangeDensity = {
                                gridDensityName = it.name
                                touchGridStatusName = TestStatus.PENDING.name
                            },
                            onAutoPassed = { pct ->
                                if (touchGridStatus == TestStatus.PENDING) {
                                    touchGridStatusName = TestStatus.PASS.name
                                    onResultRecorded(
                                        TestResult(
                                            category = TestCategory.SCREEN,
                                            testName = "Dokunmatik Izgara",
                                            status = TestStatus.PASS,
                                            measuredValue = "${gridDensity.label}, %$pct tarandı"
                                        )
                                    )
                                }
                            },
                            onSkipFailed = { pct ->
                                touchGridStatusName = TestStatus.FAIL.name
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Dokunmatik Izgara",
                                        status = TestStatus.FAIL,
                                        measuredValue = "${gridDensity.label}, eksik tarama (%$pct)"
                                    )
                                )
                                activeTabName = ScreenSubTest.MULTI_TOUCH.name
                            }
                        )
                    }

                    ScreenSubTest.MULTI_TOUCH -> {
                        MultiTouchAutoPanel(
                            targetFingers = requiredFingers,
                            maxFingers = maxFingersSeen,
                            passed = multiTouchStatus == TestStatus.PASS,
                            onChangeTarget = {
                                requiredFingers = it
                                maxFingersSeen = 0
                                multiTouchStatusName = TestStatus.PENDING.name
                            },
                            onFingersDetected = { count ->
                                if (count > maxFingersSeen) maxFingersSeen = count
                                if (count >= requiredFingers && multiTouchStatus == TestStatus.PENDING) {
                                    multiTouchStatusName = TestStatus.PASS.name
                                    onResultRecorded(
                                        TestResult(
                                            category = TestCategory.SCREEN,
                                            testName = "Çoklu Dokunma",
                                            status = TestStatus.PASS,
                                            measuredValue = "$count parmak algılandı"
                                        )
                                    )
                                }
                            },
                            onSkipFailed = {
                                multiTouchStatusName = TestStatus.FAIL.name
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Çoklu Dokunma",
                                        status = TestStatus.FAIL,
                                        measuredValue = "Hedef $requiredFingers, algılanan $maxFingersSeen"
                                    )
                                )
                                activeTabName = ScreenSubTest.DEAD_PIXEL.name
                            }
                        )
                    }

                    ScreenSubTest.DEAD_PIXEL -> {
                        DeadPixelPanel(
                            sweepDone = pixelSweepDone,
                            status = deadPixelStatus,
                            brightnessLevel = brightnessLevel,
                            onSelectBrightness = { brightnessLevel = it },
                            onStartFullScreen = { fullScreenPixelIndex = 0 },
                            onMark = { st ->
                                deadPixelStatusName = st.name
                                onResultRecorded(
                                    TestResult(
                                        category = TestCategory.SCREEN,
                                        testName = "Ölü Piksel",
                                        status = st,
                                        measuredValue = if (st == TestStatus.PASS) "6 renk temiz ($displaySpecs)" else "Ölü piksel veya yanık var"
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
    density: GridDensity,
    passed: Boolean,
    onChangeDensity: (GridDensity) -> Unit,
    onAutoPassed: (Int) -> Unit,
    onSkipFailed: (Int) -> Unit
) {
    val cols = density.cols
    val rows = density.rows
    val total = cols * rows
    var touchedCells by remember(density) { mutableStateOf(setOf<Int>()) }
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
        OptionRow(
            label = "Izgara Yoğunluğu",
            options = GridDensity.entries.map { it to it.label },
            selected = density,
            onSelect = onChangeDensity
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (passed) "Geçti" else "Tüm kareleri tarayın: %$pct (${touchedCells.size}/$total)",
                color = if (passed) AccentGreen else TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = if (passed) FontFamily.Default else FontFamily.Monospace
            )
            IconButton(onClick = { touchedCells = emptySet() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "Sıfırla", tint = AccentBlue, modifier = Modifier.size(18.dp))
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CardBg, RoundedCornerShape(10.dp))
                .border(1.dp, if (passed) AccentGreen else CardBorder, RoundedCornerShape(10.dp))
                .onSizeChanged { boxSize = it }
                .pointerInput(density) {
                    detectTapGestures { offset -> markPoint(offset) }
                }
                .pointerInput(density) {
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
                            topLeft = Offset(c * cellW + 1.5f, r * cellH + 1.5f),
                            size = androidx.compose.ui.geometry.Size(cellW - 3f, cellH - 3f)
                        )
                        drawRect(
                            color = CardBorder,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = androidx.compose.ui.geometry.Size(cellW, cellH),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
                        )
                    }
                }
            }
        }

        if (!passed) {
            OutlinedButton(
                onClick = { onSkipFailed(pct) },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                Text("Ölü Bölge Var (Kaldı)", color = AccentAmber, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun MultiTouchAutoPanel(
    targetFingers: Int,
    maxFingers: Int,
    passed: Boolean,
    onChangeTarget: (Int) -> Unit,
    onFingersDetected: (Int) -> Unit,
    onSkipFailed: () -> Unit
) {
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OptionRow(
            label = "Hedef Parmak Sayısı",
            options = listOf(2 to "2 Parmak", 3 to "3 Parmak", 5 to "5 Parmak"),
            selected = targetFingers,
            onSelect = onChangeTarget
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (passed) "Algılanan: $maxFingers parmak" else "Aynı anda $targetFingers parmakla dokunun (Maks: $maxFingers)",
                color = TextPrimary,
                fontSize = 12.5.sp
            )
            StatusTag(if (passed) "Geçti" else "Bekliyor", if (passed) AccentGreen else TextMuted)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CardBg, RoundedCornerShape(10.dp))
                .border(1.dp, if (passed) AccentGreen else CardBorder, RoundedCornerShape(10.dp))
                .pointerInput(targetFingers) {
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
                    if (passed) "Geçti ($maxFingers parmak)" else "$targetFingers parmakla ekrana dokunun",
                    color = if (passed) AccentGreen else TextMuted,
                    fontSize = 14.sp
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                activePoints.forEach { pt ->
                    drawCircle(color = AccentBlue.copy(alpha = 0.35f), radius = 56f, center = pt)
                    drawCircle(color = AccentBlue, radius = 18f, center = pt)
                }
            }
        }

        if (!passed) {
            OutlinedButton(
                onClick = onSkipFailed,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                Text("Algılanmadı (Kaldı)", color = AccentAmber, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun DeadPixelPanel(
    sweepDone: Boolean,
    status: TestStatus,
    brightnessLevel: Float,
    onSelectBrightness: (Float) -> Unit,
    onStartFullScreen: () -> Unit,
    onMark: (TestStatus) -> Unit
) {
    FlatCard(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tam Ekran Renk ve Parlaklık", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            StatusTag(status.label, statusColorClean(status))
        }
        Text(
            "6 tam ekran renkte ölü piksel, gölge veya ekran yanığı olup olmadığını kontrol edin.",
            color = TextMuted,
            fontSize = 12.5.sp
        )

        OptionRow(
            label = "Test Parlaklığı",
            options = listOf(-1f to "Sistem", 0.25f to "%25", 0.60f to "%60", 1.0f to "%100"),
            selected = brightnessLevel,
            onSelect = onSelectBrightness
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black, Color.Gray).forEach { c ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .background(c, RoundedCornerShape(6.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(6.dp))
                )
            }
        }

        Button(
            onClick = onStartFullScreen,
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
            Text(
                if (sweepDone) "Renk Taramasını Tekrarla" else "6 Renk Taramasını Başlat",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        if (sweepDone || status != TestStatus.PENDING) {
            Text("Ekranda ölü piksel veya yanık var mı?", color = TextPrimary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onMark(TestStatus.PASS) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("Ekran Temiz", color = NavyBg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Button(
                    onClick = { onMark(TestStatus.FAIL) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("Kusur Var", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

fun statusColor(status: TestStatus): Color = statusColorClean(status)
