package com.example.system.terminal

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.model.SystemTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class TermuxApiBridge(
    private val context: Context,
    var onRequestPermission: ((String) -> Unit)? = null,
    var onOpenUrlOrFile: ((String, Boolean) -> Unit)? = null
) {
    private val channelId = "deskdroid_termux_api"
    val apiToken: String = UUID.randomUUID().toString().replace("-", "")
    private var serverSocket: ServerSocket? = null
    private var serverPort: Int = 0
    private val serverRunning = AtomicBoolean(false)

    @Volatile
    private var ttsInstance: TextToSpeech? = null
    @Volatile
    private var ttsReady = false

    val bridgeUrl: String
        get() = if (serverPort > 0) "http://127.0.0.1:$serverPort" else ""

    fun isHandledCommand(verb: String): Boolean = verb in SUPPORTED_COMMANDS

    fun startLoopbackBridgeIfNeeded(latestTelemetry: () -> SystemTelemetry) {
        if (serverRunning.get()) return
        runCatching {
            val socket = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
            serverSocket = socket
            serverPort = socket.localPort
            serverRunning.set(true)
            Thread({
                while (serverRunning.get() && !socket.isClosed) {
                    runCatching {
                        val client = socket.accept()
                        client.use { conn ->
                            val reader = BufferedReader(InputStreamReader(conn.getInputStream()))
                            val requestLine = reader.readLine().orEmpty()
                            var tokenHeader = ""
                            while (true) {
                                val h = reader.readLine() ?: break
                                if (h.isBlank()) break
                                if (h.lowercase().startsWith("x-deskdroid-token:")) {
                                    tokenHeader = h.substringAfter(':').trim()
                                }
                            }
                            if (tokenHeader != apiToken) {
                                val err = "{\"error\":\"unauthorized\"}"
                                val out = OutputStreamWriter(conn.getOutputStream())
                                out.write("HTTP/1.1 403 Forbidden\r\nContent-Type: application/json\r\nContent-Length: ${err.length}\r\n\r\n$err")
                                out.flush()
                                return@use
                            }
                            val pathAndQuery = requestLine.split(' ').getOrNull(1).orEmpty()
                            val cmd = pathAndQuery.substringBefore('?').trimStart('/')
                            val query = pathAndQuery.substringAfter('?', "")
                            val args = if (query.isBlank()) emptyList() else {
                                query.split('&')
                                    .filter { it.startsWith("a=") }
                                    .map { URLDecoder.decode(it.removePrefix("a="), "UTF-8") }
                            }
                            val result = executeSync(cmd, args, null, latestTelemetry()) { File(it) }
                            val body = result.lines.joinToString("\n")
                            val bodyBytes = body.toByteArray(Charsets.UTF_8)
                            val resp = "HTTP/1.1 ${if (result.exitCode == 0) "200 OK" else "400 Bad Request"}\r\n" +
                                "Content-Type: text/plain; charset=utf-8\r\n" +
                                "Content-Length: ${bodyBytes.size}\r\n\r\n"
                            conn.getOutputStream().write(resp.toByteArray(Charsets.UTF_8))
                            conn.getOutputStream().write(bodyBytes)
                            conn.getOutputStream().flush()
                        }
                    }
                }
            }, "TermuxApiLoopback").apply { isDaemon = true }.start()
        }
    }

    fun shutdown() {
        serverRunning.set(false)
        runCatching { serverSocket?.close() }
        runCatching { ttsInstance?.shutdown() }
    }

    suspend fun execute(
        verb: String,
        args: List<String>,
        stdinText: String?,
        telemetry: SystemTelemetry,
        resolvePath: (String) -> File
    ): ToolOutput = withContext(Dispatchers.IO) {
        executeSync(verb, args, stdinText, telemetry, resolvePath)
    }

    fun executeSync(
        verb: String,
        args: List<String>,
        stdinText: String?,
        telemetry: SystemTelemetry,
        resolvePath: (String) -> File
    ): ToolOutput = when (verb) {
        "termux-battery-status" -> batteryStatus(telemetry)
        "termux-clipboard-get" -> clipboardGet()
        "termux-clipboard-set" -> clipboardSet(args, stdinText)
        "termux-toast" -> showToast(args, stdinText)
        "termux-vibrate" -> vibrateDevice(args)
        "termux-notification" -> postNotification(args)
        "termux-location" -> getLocation(args)
        "termux-camera-info" -> getCameraInfo()
        "termux-wifi-connectioninfo" -> getWifiConnectionInfo()
        "termux-tts-speak" -> speakTts(args, stdinText)
        "termux-volume" -> handleVolume(args)
        "termux-open" -> openFileOrUri(args, isUrl = false, resolvePath = resolvePath)
        "termux-open-url" -> openFileOrUri(args, isUrl = true, resolvePath = resolvePath)
        else -> ToolOutput(listOf(AnsiParser.red("$verb: unknown Termux-API command")), 1)
    }

    private fun batteryStatus(telemetry: SystemTelemetry): ToolOutput {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else telemetry.batteryPercent
        val statusCode = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val statusStr = when (statusCode) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "CHARGING"
            BatteryManager.BATTERY_STATUS_FULL -> "FULL"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "NOT_CHARGING"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "DISCHARGING"
            else -> if (telemetry.isCharging) "CHARGING" else "DISCHARGING"
        }
        val pluggedCode = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val pluggedStr = when (pluggedCode) {
            BatteryManager.BATTERY_PLUGGED_AC -> "PLUGGED_AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "PLUGGED_USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "PLUGGED_WIRELESS"
            else -> if (telemetry.isCharging) "PLUGGED_USB" else "UNPLUGGED"
        }
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280) ?: 280
        val healthCode = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
        val healthStr = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "GOOD"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "OVERHEAT"
            BatteryManager.BATTERY_HEALTH_DEAD -> "DEAD"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "OVER_VOLTAGE"
            else -> "GOOD"
        }
        val json = JSONObject().apply {
            put("health", healthStr)
            put("percentage", pct)
            put("plugged", pluggedStr)
            put("status", statusStr)
            put("temperature", tempTenths / 10.0)
            put("current", intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0)
        }
        return ToolOutput(json.toString(2).split('\n'))
    }

    private fun clipboardGet(): ToolOutput {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        return ToolOutput(if (text.isEmpty()) emptyList() else text.split('\n'))
    }

    private fun clipboardSet(args: List<String>, stdinText: String?): ToolOutput {
        val content = args.joinToString(" ").ifEmpty { stdinText.orEmpty() }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Termux", content))
        return ToolOutput(emptyList(), 0)
    }

    private fun showToast(args: List<String>, stdinText: String?): ToolOutput {
        val shortMode = args.contains("-s")
        val msg = args.filterNot { it == "-s" || it == "-g" || it == "-m" || it == "-b" || it == "-c" }
            .joinToString(" ").ifBlank { stdinText.orEmpty() }.ifBlank { "Termux Toast" }
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, msg, if (shortMode) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
        }
        return ToolOutput(emptyList(), 0)
    }

    private fun vibrateDevice(args: List<String>): ToolOutput {
        var duration = 200L
        val dIdx = args.indexOf("-d")
        if (dIdx >= 0) duration = args.getOrNull(dIdx + 1)?.toLongOrNull()?.coerceIn(20L, 5000L) ?: 200L
        else args.firstOrNull { !it.startsWith("-") }?.toLongOrNull()?.let { duration = it.coerceIn(20L, 5000L) }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(duration)
                }
            }
        }
        return ToolOutput(emptyList(), 0)
    }

    private fun postNotification(args: List<String>): ToolOutput {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            onRequestPermission?.invoke(Manifest.permission.POST_NOTIFICATIONS)
            return ToolOutput(listOf(AnsiParser.yellow("termux-notification: POST_NOTIFICATIONS permission requested. Re-run after granting.")), 1)
        }
        var title = "DeskDroid Termux"
        var content = ""
        var notifId = 4100
        var i = 0
        while (i < args.size) {
            when (args[i]) {
                "-t", "--title" -> title = args.getOrNull(++i).orEmpty().ifBlank { title }
                "-c", "--content" -> content = args.getOrNull(++i).orEmpty()
                "-i", "--id" -> notifId = args.getOrNull(++i)?.toIntOrNull() ?: notifId
                else -> if (!args[i].startsWith("-") && content.isBlank()) content = args[i]
            }
            i++
        }
        if (content.isBlank()) content = "Notification from Windows Terminal"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Termux API Notifications", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(content)
            .setAutoCancel(true)
            .build()
        nm.notify(notifId, notif)
        return ToolOutput(emptyList(), 0)
    }

    @SuppressLint("MissingPermission")
    private fun getLocation(args: List<String>): ToolOutput {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) {
            onRequestPermission?.invoke(Manifest.permission.ACCESS_FINE_LOCATION)
            return ToolOutput(listOf(AnsiParser.yellow("termux-location: Location permission requested. Grant permission and re-run.")), 1)
        }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return ToolOutput(listOf(AnsiParser.red("termux-location: LocationManager unavailable")), 1)
        val pIdx = args.indexOf("-p")
        val requestedProvider = if (pIdx >= 0) args.getOrNull(pIdx + 1) else null
        val providers = listOfNotNull(
            requestedProvider,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).distinct()
        val loc = providers.firstNotNullOfOrNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            ?: return ToolOutput(listOf("{\"error\":\"No cached location fix available on device yet\"}"), 0)
        val json = JSONObject().apply {
            put("latitude", loc.latitude)
            put("longitude", loc.longitude)
            put("altitude", loc.altitude)
            put("accuracy", loc.accuracy.toDouble())
            put("bearing", loc.bearing.toDouble())
            put("speed", loc.speed.toDouble())
            put("provider", loc.provider ?: "unknown")
            put("elapsedMs", System.currentTimeMillis() - loc.time)
        }
        return ToolOutput(json.toString(2).split('\n'))
    }

    private fun getCameraInfo(): ToolOutput {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ToolOutput(listOf("[]"))
        val arr = JSONArray()
        runCatching {
            cm.cameraIdList.forEach { id ->
                val chars = cm.getCameraCharacteristics(id)
                val facing = when (chars.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_FRONT -> "front"
                    CameraCharacteristics.LENS_FACING_BACK -> "back"
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> "external"
                    else -> "unknown"
                }
                val flash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
                val focalLengths = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.toList().orEmpty()
                arr.put(
                    JSONObject().apply {
                        put("id", id)
                        put("facing", facing)
                        put("flash_available", flash)
                        put("focal_lengths", JSONArray(focalLengths))
                    }
                )
            }
        }
        return ToolOutput(arr.toString(2).split('\n'))
    }

    @Suppress("DEPRECATION")
    private fun getWifiConnectionInfo(): ToolOutput {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return ToolOutput(listOf("{\"error\":\"WifiManager unavailable\"}"), 1)
        val info = runCatching { wm.connectionInfo }.getOrNull()
        val ipInt = info?.ipAddress ?: 0
        val ipStr = String.format(
            Locale.US,
            "%d.%d.%d.%d",
            ipInt and 0xff,
            ipInt shr 8 and 0xff,
            ipInt shr 16 and 0xff,
            ipInt shr 24 and 0xff
        )
        val json = JSONObject().apply {
            put("ssid", info?.ssid?.trim('"') ?: "<unknown>")
            put("bssid", info?.bssid ?: "02:00:00:00:00:00")
            put("ip", ipStr)
            put("link_speed_mbps", info?.linkSpeed ?: -1)
            put("rssi", info?.rssi ?: -127)
            put("frequency_mhz", info?.frequency ?: -1)
            put("network_id", info?.networkId ?: -1)
        }
        return ToolOutput(json.toString(2).split('\n'))
    }

    private fun speakTts(args: List<String>, stdinText: String?): ToolOutput {
        val text = args.filterNot { it.startsWith("-") }.joinToString(" ").ifBlank { stdinText.orEmpty() }
        if (text.isBlank()) return ToolOutput(listOf("Usage: termux-tts-speak <text>"), 1)
        Handler(Looper.getMainLooper()).post {
            if (ttsInstance == null) {
                ttsInstance = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        ttsInstance?.language = Locale.US
                        ttsInstance?.speak(text, TextToSpeech.QUEUE_ADD, null, UUID.randomUUID().toString())
                    }
                }
            } else if (ttsReady) {
                ttsInstance?.speak(text, TextToSpeech.QUEUE_ADD, null, UUID.randomUUID().toString())
            }
        }
        return ToolOutput(emptyList(), 0)
    }

    private fun handleVolume(args: List<String>): ToolOutput {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ToolOutput(listOf("[]"), 1)
        val streams = mapOf(
            "music" to AudioManager.STREAM_MUSIC,
            "ring" to AudioManager.STREAM_RING,
            "alarm" to AudioManager.STREAM_ALARM,
            "notification" to AudioManager.STREAM_NOTIFICATION,
            "system" to AudioManager.STREAM_SYSTEM
        )
        if (args.size >= 2) {
            val streamKey = args[0].lowercase()
            val targetVol = args[1].toIntOrNull()
            val streamId = streams[streamKey]
            if (streamId != null && targetVol != null) {
                val max = am.getStreamMaxVolume(streamId)
                am.setStreamVolume(streamId, targetVol.coerceIn(0, max), 0)
                return ToolOutput(emptyList(), 0)
            }
        }
        val arr = JSONArray()
        streams.forEach { (name, id) ->
            arr.put(
                JSONObject().apply {
                    put("stream", name)
                    put("volume", am.getStreamVolume(id))
                    put("max_volume", am.getStreamMaxVolume(id))
                }
            )
        }
        return ToolOutput(arr.toString(2).split('\n'))
    }

    private fun openFileOrUri(
        args: List<String>,
        isUrl: Boolean,
        resolvePath: (String) -> File
    ): ToolOutput {
        val target = args.lastOrNull { !it.startsWith("-") }
            ?: return ToolOutput(listOf("Usage: ${if (isUrl) "termux-open-url" else "termux-open"} <target>"), 1)
        if (isUrl || target.startsWith("http://") || target.startsWith("https://")) {
            onOpenUrlOrFile?.invoke(target, true)
            return ToolOutput(listOf(AnsiParser.cyan("Opening URL: $target")))
        }
        val file = resolvePath(target)
        if (!file.exists()) {
            return ToolOutput(listOf(AnsiParser.red("termux-open: '$target': No such file")), 1)
        }
        onOpenUrlOrFile?.invoke(file.absolutePath, false)
        return ToolOutput(listOf(AnsiParser.cyan("Opening ${file.name}...")))
    }

    fun writePRootBridgeScripts(binDir: File) {
        if (bridgeUrl.isBlank()) return
        binDir.mkdirs()
        SUPPORTED_COMMANDS.forEach { cmd ->
            val script = File(binDir, cmd)
            script.writeText(
                """
                #!/data/data/com.termux/files/usr/bin/sh
                # DeskDroid Local Termux-API Bridge
                if [ -z "${'$'}DESKDROID_API_URL" ]; then
                  echo "DeskDroid API bridge not active" >&2
                  exit 1
                fi
                QUERY=""
                for ARG in "${'$'}@"; do
                  ENC=${'$'}(printf '%s' "${'$'}ARG" | sed 's/ /%20/g; s/&/%26/g; s/?/%3F/g; s/#/%23/g')
                  if [ -z "${'$'}QUERY" ]; then QUERY="a=${'$'}ENC"; else QUERY="${'$'}QUERY&a=${'$'}ENC"; fi
                done
                if command -v curl >/dev/null 2>&1; then
                  curl -fsS -H "X-DeskDroid-Token: ${'$'}DESKDROID_API_TOKEN" "${'$'}DESKDROID_API_URL/$cmd?${'$'}QUERY"
                else
                  echo "curl required inside PRoot to query DeskDroid API bridge" >&2
                  exit 1
                fi
                """.trimIndent() + "\n"
            )
            script.setExecutable(true, false)
        }
    }

    companion object {
        val SUPPORTED_COMMANDS = setOf(
            "termux-battery-status",
            "termux-clipboard-get",
            "termux-clipboard-set",
            "termux-toast",
            "termux-vibrate",
            "termux-notification",
            "termux-location",
            "termux-camera-info",
            "termux-wifi-connectioninfo",
            "termux-tts-speak",
            "termux-volume",
            "termux-open",
            "termux-open-url"
        )
    }
}
