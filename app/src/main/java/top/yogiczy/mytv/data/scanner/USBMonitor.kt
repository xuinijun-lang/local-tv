package io.github.localtv.data.scanner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import io.github.localtv.utils.Loggable

class USBMonitor(context: Context) : Loggable("USBMonitor") {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var receiver: BroadcastReceiver? = null

    fun start(
        onMounted: (String) -> Unit,
        onRemoved: () -> Unit,
    ) {
        if (receiver != null) return

        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_MEDIA_MOUNTED -> {
                        val mountedPath = intent.data?.path.orEmpty()
                        log.i("USB 已挂载: $mountedPath")
                        mainHandler.postDelayed(
                            { onMounted(mountedPath) },
                            MOUNT_SCAN_DELAY_MS,
                        )
                    }

                    Intent.ACTION_MEDIA_REMOVED,
                    Intent.ACTION_MEDIA_UNMOUNTED,
                    Intent.ACTION_MEDIA_EJECT,
                    Intent.ACTION_MEDIA_BAD_REMOVAL -> {
                        log.i("USB 已移除: ${intent.action}")
                        mainHandler.removeCallbacksAndMessages(null)
                        onRemoved()
                    }
                }
            }
        }

        ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_MEDIA_MOUNTED)
                addAction(Intent.ACTION_MEDIA_REMOVED)
                addAction(Intent.ACTION_MEDIA_UNMOUNTED)
                addAction(Intent.ACTION_MEDIA_EJECT)
                addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
                addDataScheme("file")
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        mainHandler.postDelayed(
            { onMounted("") },
            INITIAL_SCAN_DELAY_MS,
        )
    }

    fun stop() {
        val activeReceiver = receiver ?: return
        runCatching { appContext.unregisterReceiver(activeReceiver) }
        mainHandler.removeCallbacksAndMessages(null)
        receiver = null
    }

    companion object {
        private const val INITIAL_SCAN_DELAY_MS = 1_000L
        private const val MOUNT_SCAN_DELAY_MS = 3_000L
    }
}

object USBScanEvents {
    private val _events = MutableSharedFlow<USBScanEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    fun notifyMounted(path: String) {
        _events.tryEmit(USBScanEvent.Mounted(path))
    }

    fun notifyRemoved() {
        _events.tryEmit(USBScanEvent.Removed)
    }
}

sealed interface USBScanEvent {
    data class Mounted(val path: String) : USBScanEvent
    data object Removed : USBScanEvent
}
