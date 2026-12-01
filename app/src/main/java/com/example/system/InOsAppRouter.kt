package com.example.system

import com.example.model.AppLaunchResolution
import com.example.model.DesktopAppType

object InOsAppRouter {

    private val browserPackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "com.microsoft.emmx",
        "org.mozilla.firefox",
        "org.mozilla.firefox_beta",
        "com.sec.android.app.sbrowser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.brave.browser",
        "com.duckduckgo.mobile.android",
        "com.uc.browser.en",
        "com.UCMobile.intl",
        "com.kiwibrowser.browser",
        "com.vivaldi.browser"
    )

    private val webAppMappings: Map<String, Pair<String, String>> = mapOf(
        "com.google.android.youtube" to ("YouTube" to "https://www.youtube.com"),
        "com.google.android.apps.youtube.music" to ("YouTube Music" to "https://music.youtube.com"),
        "com.facebook.katana" to ("Facebook" to "https://www.facebook.com"),
        "com.facebook.lite" to ("Facebook" to "https://www.facebook.com"),
        "com.facebook.orca" to ("Messenger" to "https://www.messenger.com"),
        "com.facebook.mlite" to ("Messenger" to "https://www.messenger.com"),
        "com.instagram.android" to ("Instagram" to "https://www.instagram.com"),
        "com.instagram.lite" to ("Instagram" to "https://www.instagram.com"),
        "com.whatsapp" to ("WhatsApp Web" to "https://web.whatsapp.com"),
        "com.whatsapp.w4b" to ("WhatsApp Web" to "https://web.whatsapp.com"),
        "org.telegram.messenger" to ("Telegram Web" to "https://web.telegram.org"),
        "org.telegram.plus" to ("Telegram Web" to "https://web.telegram.org"),
        "com.twitter.android" to ("X" to "https://x.com"),
        "com.zhiliaoapp.musically" to ("TikTok" to "https://www.tiktok.com"),
        "com.ss.android.ugc.trill" to ("TikTok" to "https://www.tiktok.com"),
        "com.google.android.gm" to ("Gmail" to "https://mail.google.com"),
        "com.google.android.googlequicksearchbox" to ("Google" to "https://www.google.com"),
        "com.google.android.apps.maps" to ("Google Maps" to "https://maps.google.com"),
        "com.google.android.apps.docs" to ("Google Drive" to "https://drive.google.com"),
        "com.google.android.apps.docs.editors.docs" to ("Google Docs" to "https://docs.google.com"),
        "com.google.android.apps.docs.editors.sheets" to ("Google Sheets" to "https://sheets.google.com"),
        "com.google.android.apps.meetings" to ("Google Meet" to "https://meet.google.com"),
        "com.openai.chatgpt" to ("ChatGPT" to "https://chatgpt.com"),
        "com.github.android" to ("GitHub" to "https://github.com"),
        "com.spotify.music" to ("Spotify Web" to "https://open.spotify.com"),
        "com.reddit.frontpage" to ("Reddit" to "https://www.reddit.com"),
        "com.linkedin.android" to ("LinkedIn" to "https://www.linkedin.com"),
        "com.pinterest" to ("Pinterest" to "https://www.pinterest.com"),
        "org.wikipedia" to ("Wikipedia" to "https://en.wikipedia.org"),
        "com.netflix.mediaclient" to ("Netflix" to "https://www.netflix.com"),
        "com.amazon.mShop.android.shopping" to ("Amazon" to "https://www.amazon.com"),
        "com.daraz.android" to ("Daraz" to "https://www.daraz.com.bd"),
        "com.discord" to ("Discord" to "https://discord.com/app"),
        "com.microsoft.office.outlook" to ("Outlook" to "https://outlook.live.com")
    )

    private val nativeOnlyKeywords = listOf(
        "dialer", "telecom", "phone", "contacts", "messaging", "mms",
        "vending", "playstore", "settings", "bkash", "nagad", "rocket", "upay",
        "bank", "pay", "wallet", "auth", "authenticator", "camera2.legacy"
    )

    fun resolve(
        packageName: String,
        appLabel: String = "",
        overrides: Map<String, com.example.model.AppRoutePreference> = emptyMap()
    ): AppLaunchResolution {
        val override = overrides[packageName]
        if (override == com.example.model.AppRoutePreference.EXTERNAL) {
            return AppLaunchResolution.ExternalNativeApp(packageName)
        }
        val base = resolveBase(packageName, appLabel)
        if (override == com.example.model.AppRoutePreference.IN_OS && base is AppLaunchResolution.ExternalNativeApp) {
            val cleanQuery = android.net.Uri.encode(appLabel.ifBlank { packageName })
            return AppLaunchResolution.InOsWebApp(
                title = appLabel.ifBlank { packageName.substringAfterLast('.') },
                url = "https://www.google.com/search?q=$cleanQuery"
            )
        }
        return base
    }

    private fun resolveBase(packageName: String, appLabel: String = ""): AppLaunchResolution {
        val pkg = packageName.lowercase()
        val label = appLabel.lowercase()

        // 1. All Browsers open directly inside DeskDroid's built-in Microsoft Edge window
        if (pkg in browserPackages ||
            pkg.contains("browser") ||
            pkg.contains("chrome") ||
            label == "chrome" ||
            label == "browser" ||
            label.contains("samsung internet") ||
            label.contains("firefox") ||
            label.contains("opera") ||
            label.contains("brave")
        ) {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.BROWSER)
        }

        // 2. Web-capable popular apps open inside a dedicated tab in the built-in browser
        webAppMappings[packageName]?.let { (title, url) ->
            return AppLaunchResolution.InOsWebApp(title, url)
        }
        webAppMappings[pkg]?.let { (title, url) ->
            return AppLaunchResolution.InOsWebApp(title, url)
        }

        // 3. Built-in OS Utilities & Media Apps (keep user inside DeskDroid OS)
        if (pkg.contains("calculator") || label == "calculator") {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.CALCULATOR)
        }
        if ((pkg.contains("camera") && !pkg.contains("gallery")) || label == "camera") {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.CAMERA)
        }
        if (pkg.contains("documentsui") ||
            pkg.contains("myfiles") ||
            pkg.contains("filemanager") ||
            pkg == "com.google.android.apps.nbu.files" ||
            label == "files" ||
            label == "my files"
        ) {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.FILE_EXPLORER)
        }
        if (pkg.contains("keep") || pkg.contains("notes") || pkg.contains("notepad") || label == "notes") {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.NOTEPAD)
        }
        if (pkg.contains("gallery") ||
            pkg == "com.google.android.apps.photos" ||
            pkg.contains("miui.player") ||
            pkg.contains("music") ||
            pkg.contains("videoplayer") ||
            pkg == "org.videolan.vlc" ||
            pkg.contains("mxtech.videoplayer") ||
            label in setOf("gallery", "photos", "music", "video")
        ) {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.GALLERY)
        }
        if (pkg.contains("deskclock") || pkg.endsWith(".clock") || label == "clock") {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.CLOCK)
        }
        if (pkg.contains("calendar") && !pkg.contains("exchange")) {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.CALENDAR)
        }
        if (pkg.contains("paint") || pkg.contains("sketch")) {
            return AppLaunchResolution.BuiltInWindow(DesktopAppType.PAINT)
        }

        // 4. Web-keyword heuristic for common social/web apps not explicitly listed
        if (nativeOnlyKeywords.none { pkg.contains(it) }) {
            when {
                label == "youtube" -> return AppLaunchResolution.InOsWebApp("YouTube", "https://www.youtube.com")
                label == "facebook" -> return AppLaunchResolution.InOsWebApp("Facebook", "https://www.facebook.com")
                label == "instagram" -> return AppLaunchResolution.InOsWebApp("Instagram", "https://www.instagram.com")
                label == "gmail" -> return AppLaunchResolution.InOsWebApp("Gmail", "https://mail.google.com")
                label == "maps" -> return AppLaunchResolution.InOsWebApp("Google Maps", "https://maps.google.com")
                label == "google" -> return AppLaunchResolution.InOsWebApp("Google", "https://www.google.com")
                label == "chatgpt" -> return AppLaunchResolution.InOsWebApp("ChatGPT", "https://chatgpt.com")
                label == "wikipedia" -> return AppLaunchResolution.InOsWebApp("Wikipedia", "https://en.wikipedia.org")
            }
        }

        // 5. Mandatory native-only apps (Dialer, SMS, Banking, Play Store, Settings, Native Games)
        return AppLaunchResolution.ExternalNativeApp(packageName)
    }

    fun isBuiltInOrWebMapped(packageName: String, appLabel: String = ""): Boolean {
        return resolve(packageName, appLabel) !is AppLaunchResolution.ExternalNativeApp
    }
}
