package com.example.system

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "PhoneControlManager"

data class CommandExecutionResult(
    val handled: Boolean,
    val hinglishReply: String = "",
    val devanagariReply: String = "",
    val torchStateChanged: Boolean? = null
)

/**
 * Executes safe, Play-Policy-compliant Android device actions requested in Hindi,
 * Hinglish, or English (flashlight, volume, open apps, alarms, timers, search,
 * dialer, SMS/WhatsApp composer, settings panels, battery/time/date status).
 */
class PhoneControlManager(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    private var cachedTorchCameraId: String? = null
    private var isTorchOn: Boolean = false

    val isFlashAvailable: Boolean
        get() = findTorchCameraId() != null

    fun currentTorchState(): Boolean = isTorchOn

    fun currentBatteryPercent(): Int {
        return try {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                ?.takeIf { it in 0..100 } ?: -1
        } catch (_: Exception) {
            -1
        }
    }

    fun isBatteryCharging(): Boolean {
        return try {
            batteryManager?.isCharging ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun tryExecuteVoiceCommand(rawInput: String): CommandExecutionResult {
        val text = rawInput.trim().lowercase(Locale.ROOT)
        if (text.isEmpty()) return CommandExecutionResult(handled = false)

        // 1. Torch / Flashlight ON / OFF
        if (containsAny(text, "torch", "flashlight", "flash light", "टॉर्च", "फ्लैश", "light on", "light off", "batti")) {
            val turnOff = containsAny(text, "off", "band", "bujha", "बंद", "बुझा")
            val turnOn = containsAny(text, "on", "chalu", "jala", "start", "खोल", "चालू", "जला")
            val targetOn = when {
                turnOff && !turnOn -> false
                turnOn && !turnOff -> true
                else -> !isTorchOn
            }
            return setTorch(targetOn)
        }

        // 2. Volume Controls
        if (containsAny(text, "volume", "awaz", "awaaz", "sound", "वॉल्यूम", "आवाज़", "आवाज", "mute", "unmute", "म्यूट")) {
            return when {
                containsAny(text, "unmute", "अनम्यूट") -> adjustVolumeMute(false)
                containsAny(text, "mute", "silent", "band", "बंद", "म्यूट", "साइलेंट") -> adjustVolumeMute(true)
                containsAny(text, "full", "max", "100", "पूरा", "मैक्स") -> setVolumePercent(100)
                containsAny(text, "kam", "low", "down", "decrease", "ghata", "dheere", "कम", "घटा", "धीरे") ->
                    nudgeVolume(AudioManager.ADJUST_LOWER)
                containsAny(text, "badha", "high", "up", "increase", "tez", "zyada", "बढ़ा", "तेज़", "ज़्यादा") ->
                    nudgeVolume(AudioManager.ADJUST_RAISE)
                else -> CommandExecutionResult(handled = false)
            }
        }

        // 3. Battery Status
        if (containsAny(text, "battery", "charge", "charging", "बैटरी", "चार्ज")) {
            val pct = currentBatteryPercent()
            val charging = isBatteryCharging()
            return if (pct >= 0) {
                val chargeEn = if (charging) " aur abhi charging par hai" else ""
                val chargeHi = if (charging) " और अभी चार्जिंग पर है" else ""
                CommandExecutionResult(
                    handled = true,
                    hinglishReply = "Ji Sir, aapke phone ki battery abhi $pct percent hai$chargeEn.",
                    devanagariReply = "जी सर, आपके फ़ोन की बैटरी अभी $pct प्रतिशत है$chargeHi।"
                )
            } else {
                CommandExecutionResult(
                    handled = true,
                    hinglishReply = "Sorry Sir, abhi battery level padh nahi paayi.",
                    devanagariReply = "माफ़ कीजिए सर, अभी बैटरी लेवल पढ़ नहीं पाई।"
                )
            }
        }

        // 4. Time & Date
        if (containsAny(text, "kitne baje", "time kya", "what time", "samay kya", "समय", "कितने बजे", "टाइम")) {
            val timeEn = SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date())
            val timeHi = SimpleDateFormat("h 'बजकर' m 'मिनट'", Locale("hi", "IN")).format(Date())
            return CommandExecutionResult(
                handled = true,
                hinglishReply = "Ji Sir, abhi samay hua hai $timeEn.",
                devanagariReply = "जी सर, अभी समय हुआ है $timeHi।"
            )
        }
        if (containsAny(text, "aaj ki date", "aaj kya tarikh", "today date", "तारीख", "आज कौन सा दिन")) {
            val dateEn = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(Date())
            val dateHi = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("hi", "IN")).format(Date())
            return CommandExecutionResult(
                handled = true,
                hinglishReply = "Ji Sir, aaj hai $dateEn.",
                devanagariReply = "जी सर, आज है $dateHi।"
            )
        }

        // 5. Timer command (e.g., "5 minute ka timer lagao")
        if (containsAny(text, "timer", "टाइमर")) {
            val number = extractFirstNumber(text) ?: 1
            val isSeconds = containsAny(text, "second", "sec", "सेकंड")
            val isHours = containsAny(text, "hour", "ghante", "ghanta", "घंटे", "घंटा")
            val seconds = when {
                isHours -> number * 3600
                isSeconds -> number
                else -> number * 60
            }.coerceIn(5, 86400)
            val label = when {
                isHours -> "$number ghante"
                isSeconds -> "$number second"
                else -> "$number minute"
            }
            return setTimer(seconds, label)
        }

        // 6. Alarm command (e.g., "7 baje alarm lagao", "alarm set karo 6 30")
        if (containsAny(text, "alarm", "अलार्म")) {
            val (hour, minute) = extractAlarmTime(text)
            return setAlarm(hour, minute)
        }

        // 7. Call Dialer (safe zero-permission ACTION_DIAL)
        if (containsAny(text, "call ", "call karo", "call lagao", "dial", "कॉल", "फोन लगाओ")) {
            val digits = text.replace(Regex("[^0-9+]"), "")
            return openDialer(digits)
        }

        // 8. YouTube Search
        if (containsAny(text, "youtube par", "youtube pe", "on youtube", "youtube search", "यूट्यूब पर")) {
            val query = extractSearchQuery(
                rawInput,
                listOf("youtube par", "youtube pe", "on youtube", "youtube search", "search", "chala do", "chalao", "play", "यूट्यूब पर", "चलाओ", "सर्च")
            )
            if (query.isNotBlank()) return searchYouTube(query)
        }

        // 9. Google Search
        if (containsAny(text, "google par", "google pe", "on google", "search karo", "google search", "गूगल पर")) {
            val query = extractSearchQuery(
                rawInput,
                listOf("google par", "google pe", "on google", "google search", "search karo", "search", "dhundho", "गूगल पर", "सर्च करो", "खोजो")
            )
            if (query.isNotBlank()) return searchGoogle(query)
        }

        // 10. System Settings Panels (Wi-Fi, Bluetooth, Brightness, Sound, Airplane, Battery)
        if (containsAny(text, "wifi", "wi-fi", "वाईफाई", "वाई-फाई")) {
            return openSettingsPanel("wifi")
        }
        if (containsAny(text, "bluetooth", "ब्लूटूथ")) {
            return openSettingsPanel("bluetooth")
        }
        if (containsAny(text, "brightness", "display", "ब्राइटनेस", "डिस्प्ले")) {
            return openSettingsPanel("display")
        }
        if (containsAny(text, "airplane", "flight mode", "एयरप्लेन", "फ्लाइट मोड")) {
            return openSettingsPanel("airplane")
        }
        if (containsAny(text, "hotspot", "internet settings", "हॉटस्पॉट", "इंटरनेट")) {
            return openSettingsPanel("internet")
        }

        // 11. Open Apps
        val isOpenIntent = containsAny(text, "open", "kholo", "khol do", "chalu karo", "launch", "start", "खोलो", "खोल दो", "चालू करो")
        if (isOpenIntent) {
            findAppIntent(text)?.let { (appLabel, appHindi, intent) ->
                return launchIntent(
                    intent = intent,
                    hinglishOk = "Ji Sir, $appLabel khol rahi hoon!",
                    devanagariOk = "जी सर, $appHindi खोल रही हूँ!",
                    hinglishFail = "Sorry Sir, aapke phone mein $appLabel nahi mila.",
                    devanagariFail = "माफ़ कीजिए सर, आपके फ़ोन में $appHindi नहीं मिला।"
                )
            }
        }

        return CommandExecutionResult(handled = false)
    }

    fun setTorch(turnOn: Boolean): CommandExecutionResult {
        val camId = findTorchCameraId()
            ?: return CommandExecutionResult(
                handled = true,
                hinglishReply = "Sorry Sir, is device mein flashlight available nahi hai.",
                devanagariReply = "माफ़ कीजिए सर, इस डिवाइस में फ्लैशलाइट उपलब्ध नहीं है।",
                torchStateChanged = false
            )
        return try {
            cameraManager?.setTorchMode(camId, turnOn)
            isTorchOn = turnOn
            CommandExecutionResult(
                handled = true,
                hinglishReply = if (turnOn) "Ji Sir, torch jala di!" else "Ji Sir, torch band kar di!",
                devanagariReply = if (turnOn) "जी सर, टॉर्च जला दी!" else "जी सर, टॉर्च बंद कर दी!",
                torchStateChanged = turnOn
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle torch", e)
            CommandExecutionResult(
                handled = true,
                hinglishReply = "Sorry Sir, torch abhi control nahi ho paayi.",
                devanagariReply = "माफ़ कीजिए सर, टॉर्च अभी कंट्रोल नहीं हो पाई।"
            )
        }
    }

    fun nudgeVolume(direction: Int): CommandExecutionResult {
        return try {
            audioManager?.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            val isUp = direction == AudioManager.ADJUST_RAISE
            CommandExecutionResult(
                handled = true,
                hinglishReply = if (isUp) "Ji Sir, volume badha diya!" else "Ji Sir, volume kam kar diya!",
                devanagariReply = if (isUp) "जी सर, आवाज़ बढ़ा दी!" else "जी सर, आवाज़ कम कर दी!"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to adjust volume", e)
            CommandExecutionResult(
                handled = true,
                hinglishReply = "Sorry Sir, volume adjust nahi ho paaya.",
                devanagariReply = "माफ़ कीजिए सर, आवाज़ एडजस्ट नहीं हो पाई।"
            )
        }
    }

    fun setVolumePercent(percent: Int): CommandExecutionResult {
        return try {
            val am = audioManager ?: return CommandExecutionResult(false)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            CommandExecutionResult(
                handled = true,
                hinglishReply = "Ji Sir, volume $percent percent set kar diya!",
                devanagariReply = "जी सर, आवाज़ $percent प्रतिशत सेट कर दी!"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set volume", e)
            CommandExecutionResult(handled = false)
        }
    }

    fun adjustVolumeMute(mute: Boolean): CommandExecutionResult {
        return try {
            val direction = if (mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
            audioManager?.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            CommandExecutionResult(
                handled = true,
                hinglishReply = if (mute) "Ji Sir, sound mute kar diya!" else "Ji Sir, sound wapas chalu kar diya!",
                devanagariReply = if (mute) "जी सर, आवाज़ म्यूट कर दी!" else "जी सर, आवाज़ वापस चालू कर दी!"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mute/unmute", e)
            CommandExecutionResult(handled = false)
        }
    }

    fun openAppByKey(key: String): CommandExecutionResult {
        val pair = findAppIntent("open $key")
            ?: return CommandExecutionResult(
                handled = true,
                hinglishReply = "Sorry Sir, yeh app abhi nahi mila.",
                devanagariReply = "माफ़ कीजिए सर, यह ऐप अभी नहीं मिला।"
            )
        return launchIntent(
            intent = pair.third,
            hinglishOk = "Ji Sir, ${pair.first} khol rahi hoon!",
            devanagariOk = "जी सर, ${pair.second} खोल रही हूँ!",
            hinglishFail = "Sorry Sir, ${pair.first} aapke phone mein install nahi hai.",
            devanagariFail = "माफ़ कीजिए सर, ${pair.second} आपके फ़ोन में इंस्टॉल नहीं है।"
        )
    }

    fun openSettingsPanel(panel: String): CommandExecutionResult {
        val (intent, enLabel, hiLabel) = when (panel) {
            "wifi", "internet" -> Triple(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                },
                "Wi-Fi panel",
                "वाई-फाई पैनल"
            )
            "bluetooth" -> Triple(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                "Bluetooth settings",
                "ब्लूटूथ सेटिंग्स"
            )
            "display" -> Triple(
                Intent(Settings.ACTION_DISPLAY_SETTINGS),
                "Display & Brightness settings",
                "डिस्प्ले और ब्राइटनेस सेटिंग्स"
            )
            "airplane" -> Triple(
                Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS),
                "Airplane mode settings",
                "एयरप्लेन मोड सेटिंग्स"
            )
            else -> Triple(
                Intent(Settings.ACTION_SETTINGS),
                "Settings",
                "सेटिंग्स"
            )
        }
        return launchIntent(
            intent = intent,
            hinglishOk = "Ji Sir, $enLabel khol rahi hoon!",
            devanagariOk = "जी सर, $hiLabel खोल रही हूँ!",
            hinglishFail = "Sorry Sir, $enLabel nahi khul paaya.",
            devanagariFail = "माफ़ कीजिए सर, $hiLabel नहीं खुल पाया।"
        )
    }

    fun setAlarm(hour: Int?, minute: Int): CommandExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            if (hour != null) {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            }
            putExtra(AlarmClock.EXTRA_MESSAGE, "Pyaari Alarm")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        val label = if (hour != null) {
            String.format(Locale.US, "%02d:%02d", hour, minute)
        } else {
            "naya"
        }
        return launchIntent(
            intent = intent,
            hinglishOk = "Ji Sir, $label alarm set karne ke liye Clock khol rahi hoon!",
            devanagariOk = "जी सर, $label अलार्म सेट करने के लिए घड़ी खोल रही हूँ!",
            hinglishFail = "Sorry Sir, Clock app nahi mila.",
            devanagariFail = "माफ़ कीजिए सर, क्लॉक ऐप नहीं मिला।"
        )
    }

    fun setTimer(seconds: Int, label: String): CommandExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Pyaari Timer")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return launchIntent(
            intent = intent,
            hinglishOk = "Ji Sir, $label ka timer laga rahi hoon!",
            devanagariOk = "जी सर, $label का टाइमर लगा रही हूँ!",
            hinglishFail = "Sorry Sir, Timer app nahi mila.",
            devanagariFail = "माफ़ कीजिए सर, टाइमर ऐप नहीं मिला।"
        )
    }

    fun openDialer(number: String = ""): CommandExecutionResult {
        val uri = if (number.isNotBlank()) Uri.parse("tel:$number") else Uri.parse("tel:")
        val intent = Intent(Intent.ACTION_DIAL, uri)
        val msg = if (number.isNotBlank()) "$number dial kar rahi hoon!" else "Phone dialer khol rahi hoon!"
        val hiMsg = if (number.isNotBlank()) "$number डायल कर रही हूँ!" else "फ़ोन डायलर खोल रही हूँ!"
        return launchIntent(
            intent = intent,
            hinglishOk = "Ji Sir, $msg",
            devanagariOk = "जी सर, $hiMsg",
            hinglishFail = "Sorry Sir, Phone app nahi mila.",
            devanagariFail = "माफ़ कीजिए सर, फ़ोन ऐप नहीं मिला।"
        )
    }

    fun searchYouTube(query: String): CommandExecutionResult {
        val encoded = Uri.encode(query)
        val appIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra(SearchManager.QUERY, query)
        }
        val webFallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=$encoded")
        )
        return try {
            appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(appIntent)
            CommandExecutionResult(
                handled = true,
                hinglishReply = "Ji Sir, YouTube par $query search kar rahi hoon!",
                devanagariReply = "जी सर, यूट्यूब पर $query सर्च कर रही हूँ!"
            )
        } catch (_: Exception) {
            launchIntent(
                intent = webFallback,
                hinglishOk = "Ji Sir, YouTube par $query khol rahi hoon!",
                devanagariOk = "जी सर, यूट्यूब पर $query खोल रही हूँ!",
                hinglishFail = "Sorry Sir, YouTube search nahi khul paaya.",
                devanagariFail = "माफ़ कीजिए सर, यूट्यूब सर्च नहीं खुल पाया।"
            )
        }
    }

    fun searchGoogle(query: String): CommandExecutionResult {
        val encoded = Uri.encode(query)
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=$encoded")
        )
        return launchIntent(
            intent = intent,
            hinglishOk = "Ji Sir, Google par $query search kar rahi hoon!",
            devanagariOk = "जी सर, गूगल पर $query सर्च कर रही हूँ!",
            hinglishFail = "Sorry Sir, Browser nahi mila.",
            devanagariFail = "माफ़ कीजिए सर, ब्राउज़र नहीं मिला।"
        )
    }

    private fun findAppIntent(text: String): Triple<String, String, Intent>? {
        val pm = context.packageManager
        val appEntries: List<Triple<List<String>, Pair<String, String>, () -> Intent?>> = listOf(
            Triple(
                listOf("youtube", "यूट्यूब"),
                "YouTube" to "यूट्यूब",
                { pm.getLaunchIntentForPackage("com.google.android.youtube") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://youtube.com")) }
            ),
            Triple(
                listOf("whatsapp", "whatsap", "watsap", "व्हाट्सएप", "व्हाट्सऐप"),
                "WhatsApp" to "व्हाट्सऐप",
                { pm.getLaunchIntentForPackage("com.whatsapp") ?: pm.getLaunchIntentForPackage("com.whatsapp.w4b") }
            ),
            Triple(
                listOf("instagram", "insta", "इंस्टाग्राम"),
                "Instagram" to "इंस्टाग्राम",
                { pm.getLaunchIntentForPackage("com.instagram.android") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com")) }
            ),
            Triple(
                listOf("camera", "कैमरा", "photo click", "selfie"),
                "Camera" to "कैमरा",
                { Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) }
            ),
            Triple(
                listOf("calculator", "calc", "कैलकुलेटर"),
                "Calculator" to "कैलकुलेटर",
                {
                    pm.getLaunchIntentForPackage("com.google.android.calculator")
                        ?: pm.getLaunchIntentForPackage("com.android.calculator2")
                }
            ),
            Triple(
                listOf("chrome", "browser", "क्रोम", "ब्राउज़र"),
                "Chrome" to "क्रोम",
                {
                    pm.getLaunchIntentForPackage("com.android.chrome")
                        ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                }
            ),
            Triple(
                listOf("map", "maps", "मैप", "मैप्स"),
                "Google Maps" to "गूगल मैप्स",
                { pm.getLaunchIntentForPackage("com.google.android.apps.maps") ?: Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")) }
            ),
            Triple(
                listOf("gmail", "email", "mail", "जीमेल"),
                "Gmail" to "जीमेल",
                { pm.getLaunchIntentForPackage("com.google.android.gm") }
            ),
            Triple(
                listOf("spotify", "music", "gaana", "स्पॉटिफाई", "गाना"),
                "Spotify" to "स्पॉटिफाई",
                { pm.getLaunchIntentForPackage("com.spotify.music") }
            ),
            Triple(
                listOf("telegram", "टेलीग्राम"),
                "Telegram" to "टेलीग्राम",
                { pm.getLaunchIntentForPackage("org.telegram.messenger") }
            ),
            Triple(
                listOf("facebook", "fb", "फेसबुक"),
                "Facebook" to "फ़ेसबुक",
                { pm.getLaunchIntentForPackage("com.facebook.katana") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://facebook.com")) }
            ),
            Triple(
                listOf("photos", "gallery", "गैलरी", "फ़ोटो"),
                "Photos" to "फ़ोटो",
                { pm.getLaunchIntentForPackage("com.google.android.apps.photos") }
            ),
            Triple(
                listOf("calendar", "कैलेंडर"),
                "Calendar" to "कैलेंडर",
                { pm.getLaunchIntentForPackage("com.google.android.calendar") }
            ),
            Triple(
                listOf("clock", "घड़ी"),
                "Clock" to "घड़ी",
                {
                    pm.getLaunchIntentForPackage("com.google.android.deskclock")
                        ?: pm.getLaunchIntentForPackage("com.android.deskclock")
                        ?: Intent(AlarmClock.ACTION_SHOW_ALARMS)
                }
            ),
            Triple(
                listOf("play store", "playstore", "प्ले स्टोर"),
                "Play Store" to "प्ले स्टोर",
                { pm.getLaunchIntentForPackage("com.android.vending") }
            ),
            Triple(
                listOf("message", "sms", "मैसेज"),
                "Messages" to "मैसेज",
                { pm.getLaunchIntentForPackage("com.google.android.apps.messaging") ?: Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")) }
            ),
            Triple(
                listOf("phone", "dialer", "फ़ोन", "डायलर"),
                "Phone" to "फ़ोन",
                { Intent(Intent.ACTION_DIAL) }
            ),
            Triple(
                listOf("setting", "settings", "सेटिंग", "सेटिंग्स"),
                "Settings" to "सेटिंग्स",
                { Intent(Settings.ACTION_SETTINGS) }
            )
        )

        for ((keywords, names, provider) in appEntries) {
            if (keywords.any { text.contains(it) }) {
                val intent = provider() ?: continue
                return Triple(names.first, names.second, intent)
            }
        }
        return null
    }

    private fun launchIntent(
        intent: Intent,
        hinglishOk: String,
        devanagariOk: String,
        hinglishFail: String,
        devanagariFail: String
    ): CommandExecutionResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            CommandExecutionResult(
                handled = true,
                hinglishReply = hinglishOk,
                devanagariReply = devanagariOk
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch intent: ${intent.action}", e)
            CommandExecutionResult(
                handled = true,
                hinglishReply = hinglishFail,
                devanagariReply = devanagariFail
            )
        }
    }

    private fun findTorchCameraId(): String? {
        cachedTorchCameraId?.let { return it }
        return try {
            val ids = cameraManager?.cameraIdList.orEmpty()
            for (id in ids) {
                val chars = cameraManager?.getCameraCharacteristics(id) ?: continue
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    cachedTorchCameraId = id
                    return id
                }
            }
            for (id in ids) {
                val chars = cameraManager?.getCameraCharacteristics(id) ?: continue
                if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
                    cachedTorchCameraId = id
                    return id
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun extractFirstNumber(text: String): Int? =
        Regex("\\d+").find(text)?.value?.toIntOrNull()

    private fun extractAlarmTime(text: String): Pair<Int?, Int> {
        val match = Regex("(\\d{1,2})[:.](\\d{2})").find(text)
        if (match != null) {
            var hour = match.groupValues[1].toIntOrNull() ?: return null to 0
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            if (containsAny(text, "pm", "shaam", "raat", "शाम", "रात") && hour in 1..11) hour += 12
            if (containsAny(text, "am", "subah", "सुबह") && hour == 12) hour = 0
            return hour.coerceIn(0, 23) to minute.coerceIn(0, 59)
        }
        val singleHour = extractFirstNumber(text) ?: return null to 0
        var hour = singleHour
        if (containsAny(text, "pm", "shaam", "raat", "शाम", "रात") && hour in 1..11) hour += 12
        if (containsAny(text, "am", "subah", "सुबह") && hour == 12) hour = 0
        return hour.coerceIn(0, 23) to 0
    }

    private fun extractSearchQuery(original: String, stripTokens: List<String>): String {
        var result = original
        for (token in stripTokens) {
            result = result.replace(Regex(Regex.escape(token), RegexOption.IGNORE_CASE), " ")
        }
        return result.replace(Regex("\\s+"), " ").trim()
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
