package com.likhon.totomusic.data

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/** One saved EQ profile for a specific output device. */
data class EqProfile(
    val key: String,
    val name: String,
    val preset: EqPreset,
    val bands: List<Int>
)

fun parseEqProfiles(raw: String): List<EqProfile> =
    raw.lines().mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size < 4) return@mapNotNull null
        val preset = runCatching { EqPreset.valueOf(parts[2]) }.getOrDefault(EqPreset.CUSTOM)
        val bands = parts[3].split(",").map { it.trim().toIntOrNull() ?: 0 }
        EqProfile(
            key = parts[0],
            name = parts[1].ifBlank { parts[0] },
            preset = preset,
            bands = List(5) { i -> (bands.getOrElse(i) { 0 }).coerceIn(-1500, 1500) }
        )
    }

fun encodeEqProfiles(profiles: List<EqProfile>): String =
    profiles.joinToString("\n") { p ->
        val cleanName = p.name.replace("|", " ").replace("\n", " ").trim().take(40)
        "${p.key}|$cleanName|${p.preset.name}|${p.bands.joinToString(",")}"
    }

/** Current output device identity: stable key + human name. */
data class AudioOutput(val key: String, val name: String, val isHeadphones: Boolean)

/**
 * Best-effort current output device. Bluetooth names need BLUETOOTH_CONNECT
 * on API 31+; without it productName may be empty, so we fall back gracefully.
 */
fun currentAudioOutput(context: Context): AudioOutput {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        ?: return AudioOutput("speaker", "Speaker", false)
    val devices = runCatching {
        am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
    }.getOrDefault(emptyList())
    fun nameOf(d: AudioDeviceInfo, fallback: String): String {
        val n = runCatching { d.productName?.toString()?.trim().orEmpty() }.getOrDefault("")
        return if (n.isNotBlank() && !n.equals("unknown", true)) n else fallback
    }
    val bt = devices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
    }
    if (bt != null) {
        val name = nameOf(bt, "Bluetooth headphones")
        val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { bt.address.orEmpty() }.getOrDefault("")
        } else ""
        val key = "bt:" + address.ifBlank { name.lowercase() }
        return AudioOutput(key, name, true)
    }
    val wired = devices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE
    }
    if (wired != null) {
        val name = nameOf(wired, "Headphones")
        return AudioOutput("wired:" + name.lowercase(), name, true)
    }
    return AudioOutput("speaker", "Speaker", false)
}
