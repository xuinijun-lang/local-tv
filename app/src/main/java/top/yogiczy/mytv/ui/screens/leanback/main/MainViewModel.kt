package io.github.localtv.ui.screens.leanback.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import io.github.localtv.data.scanner.ChannelScanner
import io.github.localtv.data.scanner.USBScanEvent
import io.github.localtv.data.scanner.USBScanEvents
import io.github.localtv.data.store.DebugMainUiState
import io.github.localtv.data.entities.Channel
import io.github.localtv.data.store.SettingsManager
import io.github.localtv.data.utils.Constants
import io.github.localtv.utils.Logger

class LeanbackMainViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val scanner = ChannelScanner(application)
    private var refreshSequence = 0L

    private val _uiState = MutableStateFlow<LeanbackMainUiState>(
        LeanbackMainUiState.Loading("正在扫描本地视频...")
    )
    val uiState: StateFlow<LeanbackMainUiState> = _uiState.asStateFlow()

    private val log = Logger.create("LeanbackMainViewModel")

    init {
        refreshChannels()
        observeUsbEvents()
    }

    fun refreshChannels(extraPath: String? = null) {
        refreshSequence += 1
        val sequence = refreshSequence

        viewModelScope.launch {
            fun isStale() = sequence != refreshSequence

            val scanPaths = buildScanPaths(extraPath)
            val debugUiState = SettingsManager.debugMainUiState
            if (debugUiState == DebugMainUiState.LOADING) {
                _uiState.value = LeanbackMainUiState.Loading(
                    message = "调试模式：强制显示加载状态",
                    scanPaths = scanPaths,
                )
                return@launch
            }

            val loadingState = LeanbackMainUiState.Loading(
                message = "正在扫描本地视频...",
                scanPaths = scanPaths,
            )
            _uiState.value = loadingState

            var quickResult = io.github.localtv.data.scanner.ScanResult()
            var emittedQuickReady = false

            runCatching {
                if (debugUiState == DebugMainUiState.NONE) {
                    quickResult = scanner.scanFirstChannel(scanPaths)
                    if (isStale()) return@launch

                    when {
                        !quickResult.isUsbDetected -> {
                            _uiState.value = LeanbackMainUiState.NoUsb(scanPaths)
                            startNoUsbRetry(scanPaths, sequence)
                            return@launch
                        }

                        quickResult.channels.isNotEmpty() -> {
                            rememberSuccessfulScanRoots(quickResult.scannedRoots)
                            emittedQuickReady = true
                            _uiState.value = LeanbackMainUiState.Ready(
                                channels = quickResult.channels,
                                scannedRoots = quickResult.scannedRoots,
                                isScanning = true,
                            )
                        }

                        quickResult.isEmpty -> {
                            _uiState.value = LeanbackMainUiState.Loading(
                                message = "正在等待 U 盘目录就绪...",
                                scanPaths = scanPaths,
                            )
                            startNoUsbRetry(
                                scanPaths = scanPaths,
                                sequence = sequence,
                                maxDuration = Constants.USB_SCAN_EMPTY_RETRY_MAX_DURATION,
                                finishWithFullScan = true,
                            )
                            return@launch
                        }
                    }
                }

                scanner.scan(scanPaths)
            }.onSuccess { result ->
                if (isStale()) return@onSuccess

                val actualState = when {
                    !result.isUsbDetected -> LeanbackMainUiState.NoUsb(scanPaths)
                    result.isEmpty -> LeanbackMainUiState.Empty(
                        scannedRoots = result.scannedRoots,
                        scanPaths = scanPaths,
                    )
                    else -> {
                        rememberSuccessfulScanRoots(result.scannedRoots)
                        LeanbackMainUiState.Ready(
                            channels = result.channels,
                            scannedRoots = result.scannedRoots,
                            isScanning = false,
                        )
                    }
                }
                _uiState.value = applyDebugOverride(
                    debugUiState = debugUiState,
                    actualState = actualState,
                    loadingState = loadingState,
                    scanPaths = scanPaths,
                    scannedRoots = result.scannedRoots,
                )
            }.onFailure {
                if (isStale()) return@onFailure

                log.e("扫描本地视频失败", it)

                if (emittedQuickReady) {
                    _uiState.value = LeanbackMainUiState.Ready(
                        channels = quickResult.channels,
                        scannedRoots = quickResult.scannedRoots,
                        isScanning = false,
                    )
                    return@onFailure
                }

                val errorState = LeanbackMainUiState.Error(
                    message = it.message ?: "扫描本地视频失败",
                    scanPaths = scanPaths,
                )
                _uiState.value = applyDebugOverride(
                    debugUiState = debugUiState,
                    actualState = errorState,
                    loadingState = loadingState,
                    scanPaths = scanPaths,
                    scannedRoots = emptyList(),
                )
            }
        }
    }

    private fun startNoUsbRetry(
        scanPaths: List<String>,
        sequence: Long,
        maxDuration: Long = Constants.USB_SCAN_RETRY_MAX_DURATION,
        finishWithFullScan: Boolean = false,
    ) {
        viewModelScope.launch {
            val deadline = System.currentTimeMillis() + maxDuration

            while (System.currentTimeMillis() < deadline) {
                delay(Constants.USB_SCAN_RETRY_INTERVAL)
                if (sequence != refreshSequence) return@launch

                runCatching {
                    val result = scanner.scanFirstChannel(scanPaths)
                    if (sequence != refreshSequence) return@launch

                    if (result.isUsbDetected && result.channels.isNotEmpty()) {
                        rememberSuccessfulScanRoots(result.scannedRoots)
                        _uiState.value = LeanbackMainUiState.Ready(
                            channels = result.channels,
                            scannedRoots = result.scannedRoots,
                            isScanning = true,
                        )
                        launchFullScan(scanPaths, result, sequence)
                        return@launch
                    }
                }.onFailure {
                    if (it is CancellationException) throw it
                    if (sequence != refreshSequence) return@launch
                    log.e("USB 扫描重试失败", it)
                }
            }

            if (finishWithFullScan && sequence == refreshSequence) {
                runCatching {
                    scanner.scan(scanPaths)
                }.onSuccess { result ->
                    if (sequence != refreshSequence) return@onSuccess

                    _uiState.value = when {
                        !result.isUsbDetected -> LeanbackMainUiState.NoUsb(scanPaths)
                        result.isEmpty -> LeanbackMainUiState.Empty(
                            scannedRoots = result.scannedRoots,
                            scanPaths = scanPaths,
                        )
                        else -> {
                            rememberSuccessfulScanRoots(result.scannedRoots)
                            LeanbackMainUiState.Ready(
                                channels = result.channels,
                                scannedRoots = result.scannedRoots,
                                isScanning = false,
                            )
                        }
                    }
                }.onFailure {
                    if (it is CancellationException) throw it
                    if (sequence != refreshSequence) return@onFailure
                    log.e("USB 重试结束后的完整扫描失败", it)
                    _uiState.value = LeanbackMainUiState.Error(
                        message = it.message ?: "扫描本地视频失败",
                        scanPaths = scanPaths,
                    )
                }
            }
        }
    }

    private suspend fun launchFullScan(
        scanPaths: List<String>,
        quickResult: io.github.localtv.data.scanner.ScanResult,
        sequence: Long,
    ) {
        val fullResult = scanner.scan(scanPaths)
        if (sequence != refreshSequence) return

        val channels = fullResult.channels.ifEmpty { quickResult.channels }
        rememberSuccessfulScanRoots(fullResult.scannedRoots.ifEmpty { quickResult.scannedRoots })
        _uiState.value = LeanbackMainUiState.Ready(
            channels = channels,
            scannedRoots = fullResult.scannedRoots.ifEmpty { quickResult.scannedRoots },
            isScanning = false,
        )
    }

    private fun observeUsbEvents() {
        viewModelScope.launch {
            USBScanEvents.events.collect { event ->
                when (event) {
                    is USBScanEvent.Mounted -> refreshChannels(event.path)
                    USBScanEvent.Removed -> {
                        refreshSequence += 1
                        _uiState.value = LeanbackMainUiState.NoUsb(buildScanPaths())
                    }
                }
            }
        }
    }

    private fun rememberSuccessfulScanRoots(scannedRoots: List<String>) {
        val normalizedRoots = scannedRoots
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (normalizedRoots.isNotEmpty()) {
            SettingsManager.lastUsbScanPaths = normalizedRoots
        }
    }

    private fun buildScanPaths(extraPath: String? = null): List<String> =
        buildList {
            if (!extraPath.isNullOrBlank()) add(extraPath)
            addAll(SettingsManager.lastUsbScanPaths)
            addAll(SettingsManager.scanPaths)
        }.distinct()

    private fun applyDebugOverride(
        debugUiState: DebugMainUiState,
        actualState: LeanbackMainUiState,
        loadingState: LeanbackMainUiState.Loading,
        scanPaths: List<String>,
        scannedRoots: List<String>,
    ): LeanbackMainUiState = when (debugUiState) {
        DebugMainUiState.NONE -> actualState
        DebugMainUiState.LOADING -> loadingState
        DebugMainUiState.NO_USB -> LeanbackMainUiState.NoUsb(scanPaths)
        DebugMainUiState.EMPTY -> LeanbackMainUiState.Empty(
            scannedRoots = scannedRoots.ifEmpty { scanner.detectUsbPaths() },
            scanPaths = scanPaths,
        )
        DebugMainUiState.ERROR -> LeanbackMainUiState.Error(
            message = "调试模式：强制显示错误状态",
            scanPaths = scanPaths,
        )
    }
}

sealed interface LeanbackMainUiState {
    data class Loading(
        val message: String? = null,
        val scanPaths: List<String> = emptyList(),
    ) : LeanbackMainUiState

    data class NoUsb(
        val scanPaths: List<String> = emptyList(),
    ) : LeanbackMainUiState

    data class Empty(
        val scannedRoots: List<String> = emptyList(),
        val scanPaths: List<String> = emptyList(),
    ) : LeanbackMainUiState

    data class Error(
        val message: String? = null,
        val scanPaths: List<String> = emptyList(),
    ) : LeanbackMainUiState

    data class Ready(
        val channels: List<Channel> = emptyList(),
        val scannedRoots: List<String> = emptyList(),
        val isScanning: Boolean = false,
    ) : LeanbackMainUiState
}
