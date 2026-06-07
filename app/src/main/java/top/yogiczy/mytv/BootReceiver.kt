package io.github.localtv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import io.github.localtv.activities.LeanbackActivity
import io.github.localtv.data.store.SettingsManager
import io.github.localtv.utils.Logger

/**
 * 开机自启动监听
 */
class BootReceiver : BroadcastReceiver() {
    private val log = Logger.create("BootReceiver")

    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_BOOT_COMPLETED == intent.action) {
            if (SettingsManager.bootLaunch) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                val wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "LocalTV:BootReceiver"
                )
                wakeLock.acquire(10_000L)
                runCatching {
                    context.startActivity(Intent(context, LeanbackActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                        )
                    })
                }.onFailure {
                    log.e("开机自启动失败", it)
                }
            }
        }
    }
}
