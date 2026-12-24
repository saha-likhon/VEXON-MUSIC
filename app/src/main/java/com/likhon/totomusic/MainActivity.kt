package com.likhon.totomusic

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.likhon.totomusic.ui.TotoAppRoot
import com.likhon.totomusic.ui.VexonSplash
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.theme.TotoTheme

class MainActivity : ComponentActivity() {

    private var viewModelRef: TotoViewModel? = null

    // Volume-button long-press skip (foreground only; Android does not
    // deliver volume keys to a background app without an accessibility
    // service, which Vexon deliberately does not ask for).
    private val keyHandler = Handler(Looper.getMainLooper())
    private var volumeKeyDownAt: Long = 0L
    private var volumeKeyCode: Int = 0
    private var volumeLongPressFired: Boolean = false
    private val volumeLongPressRunnable = Runnable {
        volumeLongPressFired = true
        when (volumeKeyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> viewModelRef?.next()
            KeyEvent.KEYCODE_VOLUME_DOWN -> viewModelRef?.previous()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isVolume = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        val enabled = viewModelRef?.settings?.value?.volumeLongPressSkip == true
        if (!isVolume || !enabled) return super.dispatchKeyEvent(event)
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                // Second key while the first is held: ignore it. Posting
                // the same runnable twice fired skip twice, and the first
                // key's release then adjusted volume with stale state.
                if (volumeKeyCode != 0 && event.keyCode != volumeKeyCode) return true
                if (event.repeatCount == 0) {
                    volumeKeyDownAt = event.eventTime
                    volumeKeyCode = event.keyCode
                    volumeLongPressFired = false
                    keyHandler.postDelayed(
                        volumeLongPressRunnable,
                        com.likhon.totomusic.data.FeatureLogic.VOLUME_LONG_PRESS_MS
                    )
                }
                return true
            }
            KeyEvent.ACTION_UP -> {
                if (event.keyCode != volumeKeyCode) return true
                keyHandler.removeCallbacks(volumeLongPressRunnable)
                val heldMs = event.eventTime - volumeKeyDownAt
                val action = com.likhon.totomusic.data.FeatureLogic.volumeKeyAction(
                    heldMs, optionEnabled = true
                )
                if (!volumeLongPressFired &&
                    action == com.likhon.totomusic.data.FeatureLogic.VolumeKeyAction.VOLUME
                ) {
                    // Short tap: change the volume as usual.
                    val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                            AudioManager.ADJUST_RAISE
                        } else {
                            AudioManager.ADJUST_LOWER
                        },
                        AudioManager.FLAG_SHOW_UI
                    )
                }
                volumeLongPressFired = false
                volumeKeyCode = 0
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val viewModel = ViewModelProvider(this)[TotoViewModel::class.java]
        viewModelRef = viewModel
        handleShortcutIntent(intent, viewModel)
        val crashFile = java.io.File(filesDir, "last_crash.txt")
        val lastCrash = runCatching {
            if (crashFile.exists()) crashFile.readText().take(4000) else null
        }.getOrNull()

        setContent {
            val settings by viewModel.settings.collectAsState()
            TotoTheme(settings = settings) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // App loads behind the entrance splash
                        TotoAppRoot(viewModel = viewModel)
                        var showSplash by remember { mutableStateOf(true) }
                        if (showSplash) {
                            VexonSplash(onFinished = { showSplash = false })
                        }
                        var crashText by remember { mutableStateOf(lastCrash) }
                        crashText?.let { text ->
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = {
                                    crashText = null
                                    runCatching { crashFile.delete() }
                                },
                                title = {
                                    androidx.compose.material3.Text("Last crash log")
                                },
                                text = {
                                    androidx.compose.foundation.text.selection.SelectionContainer {
                                        androidx.compose.material3.Text(
                                            text,
                                            modifier = Modifier
                                                .heightIn(max = 400.dp)
                                                .verticalScroll(rememberScrollState())
                                        )
                                    }
                                },
                                confirmButton = {
                                    androidx.compose.material3.TextButton(
                                        onClick = {
                                            crashText = null
                                            runCatching { crashFile.delete() }
                                        }
                                    ) { androidx.compose.material3.Text("Close") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Returning from another app / home: sync the seekbar immediately
        // instead of showing a position seconds behind.
        runCatching { viewModelRef?.onAppForeground() }
    }

    override fun onPause() {
        // A pending long-press must not skip after leaving the app.
        keyHandler.removeCallbacks(volumeLongPressRunnable)
        volumeKeyCode = 0
        volumeLongPressFired = false
        // Save the exact playback position before the process can be
        // killed in the background (long-audio resume).
        runCatching { viewModelRef?.onAppBackground() }
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModelRef?.let { handleShortcutIntent(intent, it) }
    }

    private fun handleShortcutIntent(intent: Intent?, viewModel: TotoViewModel) {
        val action = intent?.getStringExtra("shortcut_action") ?: return
        viewModel.setShortcutAction(action)
    }
}
