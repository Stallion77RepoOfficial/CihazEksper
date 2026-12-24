package com.cihazeksper.app.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.*
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.Locale
import kotlin.random.Random

private data class StorageSpaceInfo(
    val totalGb: Double,
    val freeGb: Double,
    val usedPct: Float
)

private fun readStorageSpace(): StorageSpaceInfo {
    return runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.toDouble()
        val avail = stat.availableBytes.toDouble()
        val totalGb = total / (1024.0 * 1024.0 * 1024.0)
        val freeGb = avail / (1024.0 * 1024.0 * 1024.0)
        val used = ((total - avail) / total.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
        StorageSpaceInfo(totalGb, freeGb, used)
    }.getOrDefault(StorageSpaceInfo(0.0, 0.0, 0f))
}

@Composable
fun StorageBenchmarkScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    val scope = rememberCoroutineScope()

    var space by remember { mutableStateOf(readStorageSpace()) }
    var testSizeMb by rememberSaveable { mutableIntStateOf(64) }
    var randomOpsCount by rememberSaveable { mutableIntStateOf(1024) }

    var isRunning by remember { mutableStateOf(false) }
    var stageText by rememberSaveable { mutableStateOf("Hazır") }
    var progress by remember { mutableFloatStateOf(0f) }

    var seqWriteMbS by rememberSaveable { mutableDoubleStateOf(0.0) }
    var seqReadMbS by rememberSaveable { mutableDoubleStateOf(0.0) }
    var random4kIops by rememberSaveable { mutableIntStateOf(0) }
    var verifiedOk by rememberSaveable { mutableStateOf(false) }
    var statusName by rememberSaveable { mutableStateOf<String?>(null) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    var benchJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose { benchJob?.cancel() }
    }

    fun startBenchmark() {
        if (isRunning) return
        benchJob?.cancel()
        benchJob = scope.launch {
            isRunning = true
            errorMsg = null
            statusName = null
            progress = 0.05f
            space = readStorageSpace()
            val t0 = System.currentTimeMillis()

            val neededBytes = testSizeMb.toLong() * 1024L * 1024L
            val freeBytes = runCatching { StatFs(context.cacheDir.path).availableBytes }.getOrDefault(0L)
            if (freeBytes < neededBytes + 32L * 1024L * 1024L) {
                isRunning = false
                errorMsg = "Yeterli boş depolama alanı yok."
                stageText = "Yetersiz alan"
                return@launch
            }

            val tempFile = File(context.cacheDir, "cihazeksper_io_bench.bin")
            try {
                val res = withContext(Dispatchers.IO) {
                    val blockBytes = 1024 * 1024
                    val block = ByteArray(blockBytes) { idx -> ((idx * 37 + 13) and 0xFF).toByte() }
                    var expectedChecksum = 0L
                    for (k in 0 until blockBytes step 256) {
                        expectedChecksum += block[k].toInt()
                    }
                    val totalExpectedChecksum = expectedChecksum * testSizeMb

                    withContext(Dispatchers.Main) {
                        stageText = "Sıralı yazma ($testSizeMb MB)"
                        progress = 0.15f
                    }
                    val writeStart = System.nanoTime()
                    FileOutputStream(tempFile).use { fos ->
                        for (m in 0 until testSizeMb) {
                            if (!isActive) throw CancellationException()
                            fos.write(block)
                            if (m % 8 == 0) {
                                val frac = 0.15f + (m.toFloat() / testSizeMb.toFloat()) * 0.30f
                                withContext(Dispatchers.Main) { progress = frac }
                            }
                        }
                        fos.flush()
                        fos.fd.sync()
                    }
                    val writeSec = ((System.nanoTime() - writeStart) / 1_000_000_000.0).coerceAtLeast(0.005)
                    val writeSpeed = testSizeMb.toDouble() / writeSec

                    withContext(Dispatchers.Main) {
                        stageText = "Sıralı okuma"
                        seqWriteMbS = writeSpeed
                        progress = 0.50f
                    }
                    val readBuf = ByteArray(blockBytes)
                    var actualChecksum = 0L
                    var readBlocks = 0
                    val readStart = System.nanoTime()
                    FileInputStream(tempFile).use { fis ->
                        while (true) {
                            if (!isActive) throw CancellationException()
                            var offset = 0
                            while (offset < blockBytes) {
                                val n = fis.read(readBuf, offset, blockBytes - offset)
                                if (n <= 0) break
                                offset += n
                            }
                            if (offset < blockBytes) break
                            for (k in 0 until blockBytes step 256) {
                                actualChecksum += readBuf[k].toInt()
                            }
                            readBlocks++
                            if (readBlocks % 8 == 0) {
                                val frac = 0.50f + (readBlocks.toFloat() / testSizeMb.toFloat()) * 0.25f
                                withContext(Dispatchers.Main) { progress = frac }
                            }
                        }
                    }
                    val readSec = ((System.nanoTime() - readStart) / 1_000_000_000.0).coerceAtLeast(0.005)
                    val readSpeed = readBlocks.toDouble() / readSec
                    val integrityOk = readBlocks == testSizeMb && actualChecksum == totalExpectedChecksum

                    withContext(Dispatchers.Main) {
                        stageText = "Rastgele 4K ($randomOpsCount)"
                        seqReadMbS = readSpeed
                        progress = 0.78f
                    }
                    val chunk4k = ByteArray(4096) { 0x5A }
                    val maxSlot = ((tempFile.length() / 4096L) - 1L).coerceAtLeast(1L).toInt()
                    val rnd = Random(42)
                    val rndStart = System.nanoTime()
                    RandomAccessFile(tempFile, "rw").use { raf ->
                        for (op in 0 until randomOpsCount) {
                            if (!isActive) throw CancellationException()
                            val pos = rnd.nextInt(maxSlot).toLong() * 4096L
                            raf.seek(pos)
                            if (op % 2 == 0) raf.read(chunk4k) else raf.write(chunk4k)
                        }
                        raf.fd.sync()
                    }
                    val rndSec = ((System.nanoTime() - rndStart) / 1_000_000_000.0).coerceAtLeast(0.005)
                    val iops = (randomOpsCount.toDouble() / rndSec).toInt().coerceAtLeast(1)

                    QuadStorage(writeSpeed, readSpeed, iops, integrityOk)
                }

                seqWriteMbS = res.writeMbS
                seqReadMbS = res.readMbS
                random4kIops = res.iops
                verifiedOk = res.integrityOk
                progress = 1f

                val status = when {
                    !res.integrityOk -> TestStatus.FAIL
                    res.writeMbS < 35.0 || res.readMbS < 60.0 -> TestStatus.WARN
                    else -> TestStatus.PASS
                }
                statusName = status.name
                stageText = "Sonuç"
                space = readStorageSpace()

                val measured = String.format(
                    Locale.US,
                    "Yazma %.0f MB/s, Okuma %.0f MB/s, 4K %d IOPS (%d MB)",
                    res.writeMbS, res.readMbS, res.iops, testSizeMb
                )
                onResultRecorded(
                    TestResult(
                        category = TestCategory.STORAGE,
                        testName = "Depolama Hız Testi",
                        status = status,
                        measuredValue = measured,
                        durationMs = System.currentTimeMillis() - t0
                    )
                )
            } catch (ce: CancellationException) {
                stageText = "Durduruldu"
                throw ce
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "I/O hatası"
                errorMsg = msg
                statusName = TestStatus.FAIL.name
                stageText = TestStatus.FAIL.label
                onResultRecorded(
                    TestResult(
                        category = TestCategory.STORAGE,
                        testName = "Depolama Hız Testi",
                        status = TestStatus.FAIL,
                        measuredValue = msg,
                        durationMs = System.currentTimeMillis() - t0
                    )
                )
            } finally {
                withContext(NonCancellable + Dispatchers.IO) {
                    runCatching { if (tempFile.exists()) tempFile.delete() }
                }
                isRunning = false
            }
        }
    }

    Scaffold(containerColor = cs.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiagnosticTopBar(
                title = "Depolama",
                onBack = { benchJob?.cancel(); onBack() }
            )

            FlatCard {
                SectionLabel("Dahili Depolama")
                KeyValueRow(
                    "Boş / Toplam",
                    String.format(Locale.US, "%.1f GB / %.0f GB", space.freeGb, space.totalGb),
                    mono = true
                )
                LinearProgressIndicator(
                    progress = { space.usedPct },
                    color = if (space.usedPct > 0.9f) sem.fail else cs.primary,
                    trackColor = cs.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }

            FlatCard {
                SectionLabel("Ayarlar")
                OptionRow(
                    label = "Dosya Boyutu",
                    options = listOf(32 to "32 MB", 64 to "64 MB", 128 to "128 MB", 256 to "256 MB"),
                    selected = testSizeMb,
                    enabled = !isRunning,
                    onSelect = { testSizeMb = it }
                )
                OptionRow(
                    label = "Rastgele 4K İşlem",
                    options = listOf(512 to "512", 1024 to "1024", 2048 to "2048"),
                    selected = randomOpsCount,
                    enabled = !isRunning,
                    onSelect = { randomOpsCount = it }
                )
            }

            val st = statusName?.let { TestStatus.valueOf(it) }
            FlatCard(borderColor = st?.let { statusColorClean(it) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stageText, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    if (st != null) {
                        StatusTag(st.label, statusColorClean(st))
                    }
                }
                if (isRunning || progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = st?.let { statusColorClean(it) } ?: cs.primary,
                        trackColor = cs.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                    )
                }
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                KeyValueRow("Sıralı Yazma", if (seqWriteMbS > 0) String.format(Locale.US, "%.1f MB/s", seqWriteMbS) else "-", mono = true)
                KeyValueRow("Sıralı Okuma", if (seqReadMbS > 0) String.format(Locale.US, "%.1f MB/s", seqReadMbS) else "-", mono = true)
                KeyValueRow("Rastgele 4K", if (random4kIops > 0) "$random4kIops IOPS" else "-", mono = true)
                KeyValueRow(
                    "Bütünlük",
                    when {
                        st == null -> "-"
                        verifiedOk -> "Geçti"
                        else -> "Kaldı"
                    },
                    valueColor = when {
                        st == null -> cs.onSurfaceVariant
                        verifiedOk -> sem.pass
                        else -> sem.fail
                    }
                )
                errorMsg?.let {
                    Text(it, color = sem.fail, style = MaterialTheme.typography.bodySmall)
                }
            }

            Button(
                onClick = { if (isRunning) benchJob?.cancel() else startBenchmark() },
                colors = if (isRunning) {
                    ButtonDefaults.buttonColors(containerColor = sem.fail, contentColor = Color.White)
                } else ButtonDefaults.buttonColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(if (isRunning) "Durdur" else if (statusName != null) "Tekrarla" else "Depolama Testini Başlat")
            }

            if (onNextInFlow != null) {
                OutlinedButton(
                    onClick = { benchJob?.cancel(); onNextInFlow() },
                    enabled = !isRunning,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("Sonraki: Biyometrik ve Kamera")
                }
            }
        }
    }
}

private data class QuadStorage(
    val writeMbS: Double,
    val readMbS: Double,
    val iops: Int,
    val integrityOk: Boolean
)
