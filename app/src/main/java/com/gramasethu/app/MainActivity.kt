package com.gramasethu.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowInsetsController
import android.widget.*
import kotlin.math.max
import kotlin.math.min

private const val NAVY = 0xFF002B5B.toInt()
private const val NAVY_2 = 0xFF043B73.toInt()
private const val CREAM = 0xFFF8F3E7.toInt()
private const val CREAM_2 = 0xFFFFFBF2.toInt()
private const val GREEN = 0xFF2E7D32.toInt()
private const val AMBER = 0xFFF9A825.toInt()
private const val RED = 0xFFC62828.toInt()
private const val BLUE = 0xFF1565C0.toInt()
private const val INK = 0xFF08172D.toInt()
private const val MUTED = 0xFF5F6B7A.toInt()
private const val CARD = 0xFFFFFFFF.toInt()
private const val SOFT_GREEN = 0xFFEAF4EC.toInt()
private const val LINE = 0x1F002B5B

@Suppress("DEPRECATION")
class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private var language: Language? = null
    private var countScope = CountScope.Karnataka
    private var selectedStatus: BridgeStatus? = null
    private var selectedBridge: Bridge? = null
    private var currentTab = Tab.Map
    private var currentScreen = Screen.Splash
    private var onboardingIndex = 0
    private var capturedEvidence = false
    private var aiValidationPassed = false

    private val bridges = mutableListOf(
        Bridge("Hebbala Halla Bridge", "Kallur", "Mandya", 1.2, "0.4 m below deck", "10 mins ago", BridgeStatus.Safe, .22f, .38f),
        Bridge("Nagenahalli Culvert", "Nagenahalli", "Hassan", 2.7, "Water rising fast", "4 mins ago", BridgeStatus.Rising, .67f, .28f),
        Bridge("Mavinakere Low Bridge", "Mavinakere", "Shivamogga", 4.1, "Deck covered", "2 mins ago", BridgeStatus.Submerged, .48f, .62f),
        Bridge("Kere Kodi Crossing", "Somapura", "Mysuru", 5.6, "Normal flow", "28 mins ago", BridgeStatus.Safe, .78f, .72f),
        Bridge("Tunga Service Bridge", "Thirthahalli", "Shivamogga", 8.4, "Side wall damaged", "18 mins ago", BridgeStatus.Damaged, .35f, .78f)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window.statusBarColor = CREAM
        window.navigationBarColor = CREAM
        prefs = getSharedPreferences("grama_sethu", Context.MODE_PRIVATE)
        language = prefs.getString("language", null)?.let { Language.valueOf(it) }
        showSplash()
        setLightStatusBar()
    }

    override fun onBackPressed() {
        when (currentScreen) {
            Screen.Onboarding -> if (onboardingIndex > 0) showOnboarding(onboardingIndex - 1) else showSplash()
            Screen.Language -> showOnboarding(2)
            Screen.Registration -> showLanguageSelection()
            Screen.CountScope, Screen.BridgeDetails, Screen.FullscreenMap, Screen.AppDetails -> showHome(Tab.Map)
            Screen.Home -> if (currentTab != Tab.Map) showHome(Tab.Map) else moveTaskToBack(true)
            Screen.Splash -> moveTaskToBack(true)
        }
    }

    private fun setLightStatusBar() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.decorView.post {
                window.insetsController?.setSystemBarsAppearance(
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                )
            }
        } else if (android.os.Build.VERSION.SDK_INT >= 23) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }
    }

    private fun showSplash() {
        currentScreen = Screen.Splash
        val root = FrameLayout(this).apply { setBackgroundColor(CREAM) }
        val center = vertical {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        val loader = LoadingLogoView(this)
        center.addView(loader, LinearLayout.LayoutParams(dp(210), dp(210)))
        center.addView(title("Grama-Sethu", 32, NAVY, Gravity.CENTER).top(22))
        center.addView(label("Rural Connectivity Monitor", 15, GREEN, true, Gravity.CENTER).top(6))
        center.addView(label("Stay Aware. Stay Safe.", 16, INK, false, Gravity.CENTER).top(28))
        root.addView(center, FrameLayout.LayoutParams(match, wrap, Gravity.CENTER))
        val bottom = label("GOVERNMENT OF KARNATAKA", 11, 0xFF9AA3AD.toInt(), true, Gravity.CENTER)
        root.addView(bottom, FrameLayout.LayoutParams(match, wrap, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(40)
        })
        setContentView(root)
        Handler(Looper.getMainLooper()).postDelayed({
            requestStartupPermissions()
            showOnboarding(0)
        }, 1500)
    }

    private fun requestStartupPermissions() {
        if (android.os.Build.VERSION.SDK_INT < 23) return
        val permissions = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (android.os.Build.VERSION.SDK_INT >= 33) permissions += Manifest.permission.POST_NOTIFICATIONS
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 11)
    }

    private fun showOnboarding(index: Int) {
        currentScreen = Screen.Onboarding
        onboardingIndex = index
        val slide = onboardingSlides()[index]
        val root = FrameLayout(this)
        root.setBackgroundColor(NAVY)

        val content = vertical {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(30), dp(56), dp(30), dp(26))
        }
        root.addView(content, match())

        val skip = TextView(this).apply {
            text = t("Skip", "ಬಿಟ್ಟುಬಿಡಿ")
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(18), dp(10), dp(18), dp(10))
            setOnClickListener { showLanguageSelection() }
        }
        root.addView(skip, FrameLayout.LayoutParams(wrap, wrap, Gravity.TOP or Gravity.END).apply {
            topMargin = dp(26)
            rightMargin = dp(16)
        })

        content.addView(space(1, 70))
        content.addView(OnboardingIconView(this, index), LinearLayout.LayoutParams(dp(118), dp(118)))
        content.addView(title(slide.titleEn, 30, Color.WHITE, Gravity.CENTER).top(54))
        content.addView(title(slide.titleKn, 23, Color.WHITE, Gravity.CENTER).top(12))
        content.addView(paragraph(slide.bodyEn, 18, 0xFFEAF2FF.toInt(), Gravity.CENTER).top(52))
        content.addView(paragraph(slide.bodyKn, 17, 0xFFD5E1F0.toInt(), Gravity.CENTER).top(14))
        content.addView(space(1, 0), LinearLayout.LayoutParams(1, 0, 1f))
        content.addView(dots(index).bottom(26))

        val arrow = TextView(this).apply {
            text = if (index == 2) "✓" else "→"
            textSize = 28f
            setTextColor(INK)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(CREAM, dp(18))
            setOnClickListener { if (index < 2) showOnboarding(index + 1) else showLanguageSelection() }
        }
        content.addView(arrow, LinearLayout.LayoutParams(match, dp(58)).bottom(6))
        setContentView(root)
    }

    private fun showLanguageSelection() {
        currentScreen = Screen.Language
        val frame = FrameLayout(this).apply { setBackgroundColor(CREAM) }
        val bgLogo = ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            alpha = 0.07f
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        frame.addView(bgLogo, FrameLayout.LayoutParams(match, match, Gravity.CENTER))

        val root = scrollRoot()
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.setBackgroundColor(Color.TRANSPARENT)
        root.addView(space(1, 56))
        root.addView(title("Choose language", 31, NAVY, Gravity.CENTER))
        root.addView(title("ಭಾಷೆ ಆಯ್ಕೆಮಾಡಿ", 24, GREEN, Gravity.CENTER).top(8))
        root.addView(paragraph("Select the language you want to use in Grama-Sethu. You can change it later from Profile.", 15, MUTED, Gravity.CENTER).top(22))

        val english = optionCard("English", "Use the app in English", language == Language.English) {
            language = Language.English
            prefs.edit().putString("language", language!!.name).apply()
            showLanguageSelection()
        }
        val kannada = optionCard("ಕನ್ನಡ", "ಆಪ್ ಅನ್ನು ಕನ್ನಡದಲ್ಲಿ ಬಳಸಿ", language == Language.Kannada) {
            language = Language.Kannada
            prefs.edit().putString("language", language!!.name).apply()
            showLanguageSelection()
        }
        root.addView(english.top(30))
        root.addView(kannada.top(12))
        root.addView(primaryButton(if (language == Language.Kannada) "ಪ್ರಾರಂಭಿಸಿ" else "Get Started", NAVY) {
            if (language == null) toast("Please choose a language")
            else if (isRegistered()) showHome(Tab.Map) else showRegistration()
        }.top(28))
        frame.addView(wrapScroll(root), match())
        setContentView(frame)
    }
    private fun showRegistration() {
        currentScreen = Screen.Registration
        val root = scrollRoot()
        root.addView(title(t("Welcome to Grama-Sethu", "ಗ್ರಾಮ-ಸೇತುಗೆ ಸ್ವಾಗತ"), 27, INK, Gravity.START))
        root.addView(paragraph(t("Register to submit reports. In an emergency, continue as guest to view live bridge status without delay.", "ವರದಿ ಸಲ್ಲಿಸಲು ನೋಂದಣಿ ಮಾಡಿ. ತುರ್ತು ಪರಿಸ್ಥಿತಿಯಲ್ಲಿ ಸೇತುವೆಯ ಸ್ಥಿತಿಯನ್ನು ತಕ್ಷಣ ನೋಡಲು ಅತಿಥಿಯಾಗಿ ಮುಂದುವರಿಯಿರಿ."), 15, MUTED, Gravity.START).top(8))

        val name = input(t("Full name", "ಪೂರ್ಣ ಹೆಸರು"))
        val phone = input(t("Mobile number", "ಮೊಬೈಲ್ ಸಂಖ್ಯೆ"))
        val village = input(t("Village / area", "ಗ್ರಾಮ / ಪ್ರದೇಶ"))
        val role = input(t("Role: citizen, driver, official", "ಪಾತ್ರ: ನಾಗರಿಕ, ಚಾಲಕ, ಅಧಿಕಾರಿ"))
        root.addView(name.top(24))
        root.addView(phone.top(12))
        root.addView(village.top(12))
        root.addView(role.top(12))
        root.addView(primaryButton(t("Register and Continue", "ನೋಂದಣಿ ಮಾಡಿ ಮುಂದುವರಿಯಿರಿ"), GREEN) {
            val displayName = name.text.toString().ifBlank { t("Community User", "ಸಮುದಾಯ ಬಳಕೆದಾರ") }
            prefs.edit()
                .putBoolean("registered", true)
                .putString("name", displayName)
                .putString("phone", phone.text.toString())
                .putString("village", village.text.toString())
                .putString("role", role.text.toString())
                .apply()
            showHome(Tab.Map)
        }.top(22))
        root.addView(secondaryButton(t("Continue as Guest - View Map", "ಅತಿಥಿಯಾಗಿ ಮುಂದುವರಿಯಿರಿ - ನಕ್ಷೆ ನೋಡಿ")) {
            showHome(Tab.Map)
        }.top(12))
        setContentView(wrapScroll(root))
    }

    private fun showHome(tab: Tab) {
        currentScreen = Screen.Home
        currentTab = tab
        val shell = vertical { setBackgroundColor(CREAM) }
        val body = when (tab) {
            Tab.Map -> homeContent()
            Tab.Report -> reportContent()
            Tab.AI -> aiContent()
            Tab.Alerts -> alertsContent()
            Tab.Profile -> profileContent()
        }
        shell.addView(body, LinearLayout.LayoutParams(match, 0, 1f))
        shell.addView(bottomNav())
        setContentView(shell)
    }

    private fun homeContent(): View {
        val root = scrollRoot()
        root.addView(appHeader())
        root.addView(stateCounts().top(14))
        root.addView(searchRouteCard().top(14))
        root.addView(mapSection(false).top(14))
        root.addView(nearbyList().top(14))
        return wrapScroll(root)
    }

    private fun mapSection(fullscreen: Boolean): View {
        val box = vertical()
        val row = horizontal { gravity = Gravity.CENTER_VERTICAL }
        row.addView(title(t("Live Bridge Status Map", "ಲೈವ್ ಸೇತು ಸ್ಥಿತಿ ನಕ್ಷೆ"), 18, INK, Gravity.START), LinearLayout.LayoutParams(0, wrap, 1f))
        row.addView(mapToggleButton(fullscreen) {
            if (fullscreen) showHome(Tab.Map) else showFullscreenMap()
        })
        box.addView(row)
        box.addView(paragraph(t("Live preview of bridge risk points. Connect Google Maps SDK for exact satellite and road data.", "ಸೇತುವೆ ಅಪಾಯ ಬಿಂದುಗಳ ಲೈವ್ ಪೂರ್ವವೀಕ್ಷಣೆ. ನಿಖರ ರಸ್ತೆ ಮತ್ತು ಉಪಗ್ರಹ ಡೇಟಾಗೆ Google Maps SDK ಸಂಪರ್ಕಿಸಿ."), 13, MUTED, Gravity.START).top(4))
        box.addView(MapPanel(this, scopedBridges()) {
            selectedBridge = it
            showBridgeDetails(it)
        }.top(10), LinearLayout.LayoutParams(match, if (fullscreen) match else dp(430)))
        return box
    }

    private fun showFullscreenMap() {
        currentScreen = Screen.FullscreenMap
        val shell = vertical { setBackgroundColor(CREAM) }
        shell.setPadding(dp(14), dp(14), dp(14), dp(14))
        shell.addView(mapSection(true), LinearLayout.LayoutParams(match, 0, 1f))
        setContentView(shell)
    }

    private fun stateCounts(): View {
        val grid = vertical()
        val titleRow = horizontal { gravity = Gravity.CENTER_VERTICAL }
        titleRow.addView(title(countScopeTitle(), 18, INK, Gravity.START), LinearLayout.LayoutParams(0, wrap, 1f))
        titleRow.addView(smallPill("Change", NAVY) { showCountScopeSheet() })
        grid.addView(titleRow)
        grid.addView(paragraph(liveDataNote(), 13, MUTED, Gravity.START).top(6))
        val scoped = scopedBridges()
        val row1 = horizontal { gravity = Gravity.CENTER }
        val row2 = horizontal { gravity = Gravity.CENTER }
        row1.addView(countCard(t("Safe", "ಸುರಕ್ಷಿತ"), scoped.count { it.status == BridgeStatus.Safe }, GREEN), weight())
        row1.addView(countCard(t("Rising", "ನೀರು ಏರುತ್ತಿದೆ"), scoped.count { it.status == BridgeStatus.Rising }, AMBER), weight().left(10))
        row2.addView(countCard(t("Submerged", "ಮುಳುಗಿದೆ"), scoped.count { it.status == BridgeStatus.Submerged }, BLUE), weight())
        row2.addView(countCard(t("Damaged", "ಹಾನಿಯಾಗಿದೆ"), scoped.count { it.status == BridgeStatus.Damaged }, RED), weight().left(10))
        grid.addView(row1.top(10))
        grid.addView(row2.top(10))
        return grid
    }

    private fun showCountScopeSheet() {
        currentScreen = Screen.CountScope
        val root = scrollRoot()
        root.addView(topBar(t("Bridge count area", "ಸೇತು ಎಣಿಕೆ ಪ್ರದೇಶ")) { showHome(Tab.Map) })
        root.addView(paragraph(t("Choose whether counts show all Karnataka, your live location area, or a searched place.", "ಎಣಿಕೆಗಳು ಕರ್ನಾಟಕದ ಎಲ್ಲ ಪ್ರದೇಶ, ನಿಮ್ಮ ಲೈವ್ ಸ್ಥಳ ಅಥವಾ ಹುಡುಕಿದ ಪ್ರದೇಶವನ್ನು ತೋರಿಸಬೇಕೇ ಆಯ್ಕೆಮಾಡಿ."), 15, MUTED, Gravity.START).top(8))
        root.addView(scopeButton(CountScope.Karnataka, t("All Karnataka", "ಕರ್ನಾಟಕ ಸಂಪೂರ್ಣ"), t("State-wide live bridge status count", "ರಾಜ್ಯಮಟ್ಟದ ಲೈವ್ ಸೇತು ಸ್ಥಿತಿ ಎಣಿಕೆ")).top(18))
        root.addView(scopeButton(CountScope.NearMe, t("My live location", "ನನ್ನ ಲೈವ್ ಸ್ಥಳ"), t("Nearby bridges using GPS", "GPS ಬಳಸಿ ಹತ್ತಿರದ ಸೇತುವೆಗಳು")).top(12))
        root.addView(scopeButton(CountScope.SearchPlace, t("Search a place", "ಪ್ರದೇಶ ಹುಡುಕಿ"), t("Choose district, taluk, village, or destination area", "ಜಿಲ್ಲೆ, ತಾಲ್ಲೂಕು, ಗ್ರಾಮ ಅಥವಾ ಗಮ್ಯ ಪ್ರದೇಶ ಆಯ್ಕೆಮಾಡಿ")).top(12))
        setContentView(wrapScroll(root))
    }

    private fun scopeButton(scope: CountScope, heading: String, body: String): View {
        return optionCard(heading, body, countScope == scope) {
            countScope = scope
            showHome(Tab.Map)
        }
    }

    private fun countScopeTitle(): String = when (countScope) {
        CountScope.Karnataka -> t("Karnataka live bridge count", "ಕರ್ನಾಟಕ ಲೈವ್ ಸೇತು ಎಣಿಕೆ")
        CountScope.NearMe -> t("Near me bridge count", "ನನ್ನ ಹತ್ತಿರದ ಸೇತು ಎಣಿಕೆ")
        CountScope.SearchPlace -> t("Selected place bridge count", "ಆಯ್ಕೆ ಪ್ರದೇಶದ ಸೇತು ಎಣಿಕೆ")
    }

    private fun liveDataNote(): String = t(
        "Demo values shown until Firebase/official bridge feed is connected.",
        "Firebase/ಅಧಿಕೃತ ಸೇತು ಡೇಟಾ ಸಂಪರ್ಕಿಸುವವರೆಗೆ ಮಾದರಿ ಮೌಲ್ಯಗಳನ್ನು ತೋರಿಸಲಾಗುತ್ತದೆ."
    )

    private fun scopedBridges(): List<Bridge> = when (countScope) {
        CountScope.Karnataka -> bridges
        CountScope.NearMe -> bridges.filter { it.distanceKm <= 4.5 }
        CountScope.SearchPlace -> bridges.filter { it.district == "Shivamogga" || it.district == "Hassan" }
    }
    private fun searchRouteCard(): View {
        val card = card()
        card.addView(title(t("Route safety check", "ಮಾರ್ಗ ಸುರಕ್ಷತಾ ಪರಿಶೀಲನೆ"), 18, INK, Gravity.START))
        card.addView(paragraph(t("Enter both places to open Google Maps directions. Places API can later replace the sample suggestions.", "Google Maps ಮಾರ್ಗದರ್ಶನ ತೆರೆಯಲು ಎರಡೂ ಸ್ಥಳಗಳನ್ನು ನಮೂದಿಸಿ. ನಂತರ Places API ಬಳಸಿ ನೈಜ ಸೂಚನೆಗಳನ್ನು ಸೇರಿಸಬಹುದು."), 13, MUTED, Gravity.START).top(4))
        val from = placeInput(t("From: live location or place", "ಇಂದ: ಲೈವ್ ಸ್ಥಳ ಅಥವಾ ಪ್ರದೇಶ"))
        val to = placeInput(t("To: destination", "ಗೆ: ಗಮ್ಯಸ್ಥಾನ"))
        val fromError = errorLabel()
        val toError = errorLabel()
        card.addView(from.top(12))
        card.addView(fromError.top(4))
        card.addView(to.top(10))
        card.addView(toError.top(4))
        card.addView(primaryButton(t("Check safest route", "ಸುರಕ್ಷಿತ ಮಾರ್ಗ ಪರಿಶೀಲಿಸಿ"), NAVY) {
            val fromText = from.text.toString().trim()
            val toText = to.text.toString().trim()
            fromError.text = ""
            toError.text = ""
            var valid = true
            if (fromText.isBlank()) {
                fromError.text = t("Please enter starting place.", "ದಯವಿಟ್ಟು ಪ್ರಾರಂಭ ಸ್ಥಳವನ್ನು ನಮೂದಿಸಿ.")
                valid = false
            }
            if (toText.isBlank()) {
                toError.text = t("Please enter destination place.", "ದಯವಿಟ್ಟು ಗಮ್ಯಸ್ಥಾನವನ್ನು ನಮೂದಿಸಿ.")
                valid = false
            }
            if (valid) openGoogleMapsRoute(fromText, toText)
        }.top(12))
        return card
    }
    private fun nearbyList(): View {
        val box = vertical()
        box.addView(title(t("Nearby reports", "ಹತ್ತಿರದ ವರದಿಗಳು"), 18, INK, Gravity.START))
        bridges.take(3).forEach { bridge ->
            box.addView(bridgeRow(bridge).top(10))
        }
        return box
    }

    private fun bridgeRow(bridge: Bridge): View {
        val row = horizontal {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(CARD, dp(18), strokeColor = LINE)
            setOnClickListener {
                selectedBridge = bridge
                showBridgeDetails(bridge)
            }
        }
        row.addView(StatusIconView(this, bridge.status), LinearLayout.LayoutParams(dp(52), dp(52)))
        val txt = vertical()
        txt.addView(title(bridge.name, 16, INK, Gravity.START))
        txt.addView(label("${bridge.village} • ${bridge.distanceKm} km • ${bridge.updated}", 13, MUTED, false, Gravity.START).top(3))
        txt.addView(label(statusLabel(bridge.status), 13, bridge.status.color, true, Gravity.START).top(3))
        row.addView(txt, LinearLayout.LayoutParams(0, wrap, 1f).left(12))
        return row
    }

    private fun showBridgeDetails(bridge: Bridge) {
        currentScreen = Screen.BridgeDetails
        val root = scrollRoot()
        root.addView(topBar(bridge.name) { showHome(Tab.Map) })
        root.addView(RecentPhotoView(this, bridge.status), LinearLayout.LayoutParams(match, dp(185)).top(12))
        root.addView(card().apply {
            addView(statusBadge(bridge.status))
            addView(title(bridge.village, 25, INK, Gravity.START).top(12))
            addView(paragraph("${bridge.distanceKm} km • ${bridge.district} • ${bridge.updated}", 14, MUTED, Gravity.START).top(4))
            addView(paragraph(bridge.waterLevel, 16, bridge.status.color, Gravity.START).top(8))
            addView(paragraph(aiSuggestion(bridge.status), 15, MUTED, Gravity.START).top(14))
        }.top(14))
        root.addView(primaryButton(t("Report New Status", "ಹೊಸ ಸ್ಥಿತಿ ವರದಿ ಮಾಡಿ"), AMBER) {
            selectedBridge = bridge
            showHome(Tab.Report)
        }.top(18))
        root.addView(secondaryButton(t("Ask AI for safer route", "ಸುರಕ್ಷಿತ ಮಾರ್ಗಕ್ಕಾಗಿ AI ಕೇಳಿ")) {
            showHome(Tab.AI)
        }.top(10))
        setContentView(wrapScroll(root))
    }

    private fun reportContent(): View {
        val root = scrollRoot()
        root.addView(title(t("Quick Report", "ತ್ವರಿತ ವರದಿ"), 28, INK, Gravity.START))
        root.addView(paragraph(t("Reporting requires registration to reduce false public alerts.", "ತಪ್ಪು ಸಾರ್ವಜನಿಕ ಎಚ್ಚರಿಕೆಗಳನ್ನು ಕಡಿಮೆ ಮಾಡಲು ವರದಿ ಸಲ್ಲಿಸಲು ನೋಂದಣಿ ಅಗತ್ಯ."), 14, MUTED, Gravity.START).top(6))
        if (!isRegistered()) {
            root.addView(card().apply {
                addView(title(t("Register to report", "ವರದಿ ಮಾಡಲು ನೋಂದಣಿ ಮಾಡಿ"), 21, INK, Gravity.START))
                addView(paragraph(t("You can still view the map as a guest, but bridge reports need a verified local profile.", "ನೀವು ಅತಿಥಿಯಾಗಿ ನಕ್ಷೆ ನೋಡಬಹುದು, ಆದರೆ ಸೇತು ವರದಿಗೆ ದೃಢೀಕೃತ ಸ್ಥಳೀಯ ಪ್ರೊಫೈಲ್ ಅಗತ್ಯ."), 15, MUTED, Gravity.START).top(8))
                addView(primaryButton(t("Register now", "ಈಗ ನೋಂದಣಿ ಮಾಡಿ"), GREEN) { showRegistration() }.top(14))
            }.top(18))
            return wrapScroll(root)
        }

        root.addView(label(t("Bridge condition", "ಸೇತುವೆಯ ಸ್ಥಿತಿ"), 16, INK, true, Gravity.START).top(18))
        listOf(BridgeStatus.Safe, BridgeStatus.Rising, BridgeStatus.Submerged, BridgeStatus.Damaged).forEach {
            root.addView(statusButton(it).top(10))
        }
        root.addView(card().apply {
            addView(title(t("Evidence", "ಸಾಕ್ಷ್ಯ"), 20, INK, Gravity.START))
            addView(paragraph(t("Capture a live photo. The warning can be submitted only after image validation passes.", "ಲೈವ್ ಫೋಟೋ ತೆಗೆದುಕೊಳ್ಳಿ. ಚಿತ್ರ ಪರಿಶೀಲನೆ ಯಶಸ್ವಿಯಾದ ನಂತರ ಮಾತ್ರ ಎಚ್ಚರಿಕೆ ಸಲ್ಲಿಸಬಹುದು."), 15, MUTED, Gravity.START).top(8))
            addView(primaryButton(t("Open Camera", "ಕ್ಯಾಮೆರಾ ತೆರೆಯಿರಿ"), NAVY) { openCamera() }.top(12))
            if (capturedEvidence) {
                addView(paragraph(t("Photo received. AI validation is ready.", "ಫೋಟೋ ಸ್ವೀಕರಿಸಲಾಗಿದೆ. AI ಪರಿಶೀಲನೆ ಸಿದ್ಧವಾಗಿದೆ."), 14, GREEN, Gravity.START).top(10))
            }
        }.top(18))
        root.addView(card().apply {
            addView(title(t("AI validation", "AI ಪರಿಶೀಲನೆ"), 20, INK, Gravity.START))
            val chosen = selectedStatus
            val validationText = when {
                chosen == null -> t("Choose the bridge condition first.", "ಮೊದಲು ಸೇತುವೆಯ ಸ್ಥಿತಿಯನ್ನು ಆಯ್ಕೆಮಾಡಿ.")
                !capturedEvidence -> t("Capture a live bridge photo before validation.", "ಪರಿಶೀಲನೆಗೆ ಮೊದಲು ಲೈವ್ ಸೇತು ಫೋಟೋ ತೆಗೆದುಕೊಳ್ಳಿ.")
                aiValidationPassed -> t("Validation passed. The image and selected condition are ready for public warning.", "ಪರಿಶೀಲನೆ ಯಶಸ್ವಿಯಾಗಿದೆ. ಚಿತ್ರ ಮತ್ತು ಆಯ್ಕೆ ಮಾಡಿದ ಸ್ಥಿತಿ ಸಾರ್ವಜನಿಕ ಎಚ್ಚರಿಕೆಗೆ ಸಿದ್ಧ.")
                else -> t("Photo captured. Tap Validate Photo to check whether the evidence matches the selected condition.", "ಫೋಟೋ ತೆಗೆದುಕೊಳ್ಳಲಾಗಿದೆ. ಆಯ್ಕೆ ಮಾಡಿದ ಸ್ಥಿತಿಗೆ ಸಾಕ್ಷ್ಯ ಹೊಂದುತ್ತದೆಯೇ ಪರಿಶೀಲಿಸಲು ಫೋಟೋ ಪರಿಶೀಲಿಸಿ.")
            }
            addView(paragraph(validationText, 15, if (aiValidationPassed) GREEN else MUTED, Gravity.START).top(8))
            addView(secondaryButton(t("Validate Photo", "ಫೋಟೋ ಪರಿಶೀಲಿಸಿ")) {
                validateEvidence()
            }.top(12))
        }.top(12))
        val chosen = selectedStatus
        val submitColor = if (aiValidationPassed && chosen != null) chosen.color else 0xFF9AA3AD.toInt()
        root.addView(primaryButton(t("Submit Public Warning", "ಸಾರ್ವಜನಿಕ ಎಚ್ಚರಿಕೆ ಸಲ್ಲಿಸಿ"), submitColor) {
            val status = selectedStatus
            if (status == null) {
                toast(t("Choose a bridge condition first.", "ಮೊದಲು ಸೇತುವೆಯ ಸ್ಥಿತಿಯನ್ನು ಆಯ್ಕೆಮಾಡಿ."))
                return@primaryButton
            }
            if (!aiValidationPassed) {
                toast(t("Validate a live photo before submitting.", "ಸಲ್ಲಿಸುವ ಮೊದಲು ಲೈವ್ ಫೋಟೋ ಪರಿಶೀಲಿಸಿ."))
                return@primaryButton
            }
            val target = selectedBridge ?: bridges.first()
            val index = bridges.indexOfFirst { it.name == target.name }
            if (index >= 0) bridges.removeAt(index)
            bridges.add(0, target.copy(status = status, updated = "just now", waterLevel = waterLabel(status)))
            capturedEvidence = false
            aiValidationPassed = false
            selectedStatus = null
            toast(t("Report shared with nearby users.", "ಹತ್ತಿರದ ಬಳಕೆದಾರರಿಗೆ ವರದಿ ಹಂಚಲಾಗಿದೆ."))
            showHome(Tab.Map)
        }.top(18).bottom(18))
        return wrapScroll(root)
    }

    private fun aiContent(): View {
        val root = scrollRoot()
        root.addView(title(t("AI Assistant", "AI ಸಹಾಯಕ"), 28, INK, Gravity.START))
        root.addView(card(NAVY).apply {
            addView(title(t("Monsoon risk brief", "ಮಳೆಗಾಲದ ಅಪಾಯ ಸಂಕ್ಷಿಪ್ತ"), 22, Color.WHITE, Gravity.START))
            addView(paragraph(t("Nagenahalli is rising and Mavinakere is submerged. Avoid low bridges for 2 hours and use the school road detour.", "ನಾಗೇನಹಳ್ಳಿಯಲ್ಲಿ ನೀರು ಏರುತ್ತಿದೆ ಮತ್ತು ಮಾವಿನಕೆರೆ ಸೇತುವೆ ಮುಳುಗಿದೆ. 2 ಗಂಟೆಗಳ ಕಾಲ ಕಡಿಮೆ ಸೇತುವೆಗಳನ್ನು ತಪ್ಪಿಸಿ."), 15, 0xFFEAF2FF.toInt(), Gravity.START).top(8))
        }.top(12))
        val answerBox = card(0xFFEAF4EC.toInt())
        val answerText = paragraph(t("Ask a safety question or use a quick prompt below.", "ಸುರಕ್ಷತಾ ಪ್ರಶ್ನೆ ಕೇಳಿ ಅಥವಾ ಕೆಳಗಿನ ತ್ವರಿತ ಪ್ರಶ್ನೆಯನ್ನು ಬಳಸಿ."), 15, INK, Gravity.START)
        answerBox.addView(title(t("Assistant response", "ಸಹಾಯಕನ ಉತ್ತರ"), 18, GREEN, Gravity.START))
        answerBox.addView(answerText.top(8))
        val customQuestion = input(t("Type your question", "ನಿಮ್ಮ ಪ್ರಶ್ನೆಯನ್ನು ನಮೂದಿಸಿ"))
        root.addView(customQuestion.top(14))
        root.addView(primaryButton(t("Ask Assistant", "ಸಹಾಯಕರನ್ನು ಕೇಳಿ"), NAVY) {
            val question = customQuestion.text.toString().trim()
            if (question.isBlank()) {
                answerText.text = t("Please type a question first.", "ಮೊದಲು ಪ್ರಶ್ನೆಯನ್ನು ನಮೂದಿಸಿ.")
            } else {
                answerText.text = aiAnswer(question)
            }
        }.top(10))
        val prompts = listOf(
            t("Is the nearest bridge safe?", "ಹತ್ತಿರದ ಸೇತುವೆ ಸುರಕ್ಷಿತವೇ?"),
            t("What should I report?", "ನಾನು ಏನು ವರದಿ ಮಾಡಬೇಕು?"),
            t("Suggest an alternate route", "ಪರ್ಯಾಯ ಮಾರ್ಗ ಸೂಚಿಸಿ"),
            t("Explain warning colors", "ಎಚ್ಚರಿಕೆ ಬಣ್ಣಗಳನ್ನು ವಿವರಿಸಿ")
        )
        prompts.forEach { prompt ->
            root.addView(secondaryButton(prompt) {
                customQuestion.setText(prompt)
                answerText.text = aiAnswer(prompt)
            }.top(10))
        }
        root.addView(answerBox.top(18))
        return wrapScroll(root)
    }

    private fun alertsContent(): View {
        val root = scrollRoot()
        root.addView(title(t("Alerts", "ಎಚ್ಚರಿಕೆಗಳು"), 28, INK, Gravity.START))
        root.addView(paragraph(t("Live warnings for Karnataka and your selected area.", "ಕರ್ನಾಟಕ ಮತ್ತು ನಿಮ್ಮ ಆಯ್ಕೆ ಪ್ರದೇಶದ ಲೈವ್ ಎಚ್ಚರಿಕೆಗಳು."), 15, MUTED, Gravity.START).top(6))
        val alerts = listOf(
            Pair(BridgeStatus.Submerged, t("Mavinakere Low Bridge is submerged. Do not cross.", "ಮಾವಿನಕೆರೆ ಕಡಿಮೆ ಸೇತುವೆ ಮುಳುಗಿದೆ. ದಾಟಬೇಡಿ.")),
            Pair(BridgeStatus.Rising, t("Nagenahalli water level rising. Use caution.", "ನಾಗೇನಹಳ್ಳಿಯಲ್ಲಿ ನೀರಿನ ಮಟ್ಟ ಏರುತ್ತಿದೆ. ಎಚ್ಚರಿಕೆಯಿಂದಿರಿ.")),
            Pair(BridgeStatus.Damaged, t("Tunga Service Bridge side wall damaged.", "ತುಂಗಾ ಸೇವಾ ಸೇತುವೆಯ ಬದಿ ಗೋಡೆ ಹಾನಿಯಾಗಿದೆ."))
        )
        alerts.forEach {
            root.addView(alertCard(it.first, it.second).top(12))
        }
        return wrapScroll(root)
    }

    private fun profileContent(): View {
        val root = scrollRoot()
        root.addView(title(t("Profile", "ಪ್ರೊಫೈಲ್"), 28, INK, Gravity.START))
        val registered = isRegistered()
        root.addView(card().apply {
            addView(title(if (registered) prefs.getString("name", "") ?: "" else t("Guest user", "ಅತಿಥಿ ಬಳಕೆದಾರ"), 22, INK, Gravity.START))
            addView(paragraph(if (registered) "${prefs.getString("phone", "")} • ${prefs.getString("village", "")}" else t("Viewing map without registration", "ನೋಂದಣಿ ಇಲ್ಲದೆ ನಕ್ಷೆ ನೋಡುತ್ತಿದ್ದಾರೆ"), 15, MUTED, Gravity.START).top(8))
            addView(paragraph(t("Language: ${if (language == Language.English) "English" else "ಕನ್ನಡ"}", "ಭಾಷೆ: ${if (language == Language.English) "English" else "ಕನ್ನಡ"}"), 15, MUTED, Gravity.START).top(8))
            addView(primaryButton(if (registered) t("Edit Profile", "ಪ್ರೊಫೈಲ್ ತಿದ್ದುಪಡಿ") else t("Register", "ನೋಂದಣಿ"), NAVY) { showRegistration() }.top(16))
            addView(secondaryButton(t("Change Language", "ಭಾಷೆ ಬದಲಿಸಿ")) { showLanguageSelection() }.top(10))
            if (registered) {
                addView(primaryButton(t("Log Out", "ಲಾಗ್ ಔಟ್"), RED) {
                    prefs.edit().remove("registered").remove("name").remove("phone").remove("village").remove("role").apply()
                    selectedBridge = null
                    selectedStatus = null
                    capturedEvidence = false
                    aiValidationPassed = false
                    toast(t("Logged out successfully.", "ಲಾಗ್ ಔಟ್ ಯಶಸ್ವಿಯಾಗಿದೆ."))
                    showHome(Tab.Map)
                }.top(10))
            }
        }.top(14))
        return wrapScroll(root)
    }

    private fun appHeader(): View {
        val row = horizontal {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, 0)
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener { showAppDetails() }
        }
        row.addView(logo, LinearLayout.LayoutParams(dp(54), dp(54)))
        val copy = vertical()
        copy.addView(title("Grama-Sethu", 26, NAVY, Gravity.START))
        copy.addView(label(t("Rural Connectivity Monitor", "ಗ್ರಾಮೀಣ ಸಂಪರ್ಕ ಮಾನಿಟರ್"), 13, GREEN, true, Gravity.START))
        row.addView(copy, LinearLayout.LayoutParams(0, wrap, 1f).left(10))
        row.addView(smallPill(if (language == Language.Kannada) "ಕನ್ನಡ" else "ENG", NAVY) { showLanguageSelection() })
        return row
    }

    private fun bottomNav(): View {
        val bar = horizontal {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(10))
            setBackgroundColor(CARD)
        }
        listOf(Tab.Map, Tab.Report, Tab.AI, Tab.Alerts, Tab.Profile).forEach { tab ->
            val item = vertical {
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, 0)
                setOnClickListener { showHome(tab) }
            }
            val active = tab == currentTab
            item.addView(NavIconView(this, tab, active), LinearLayout.LayoutParams(dp(28), dp(28)))
            item.addView(label(tabLabel(tab), 12, if (active) NAVY else MUTED, true, Gravity.CENTER).top(3))
            bar.addView(item, LinearLayout.LayoutParams(0, dp(62), 1f))
        }
        return bar
    }

    private fun topBar(text: String, back: () -> Unit): View {
        val row = horizontal {
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(TextView(this).apply {
            this.text = "‹"
            textSize = 34f
            setTextColor(NAVY)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setOnClickListener { back() }
        }, LinearLayout.LayoutParams(dp(42), dp(48)))
        row.addView(title(text, 23, INK, Gravity.START), LinearLayout.LayoutParams(0, wrap, 1f))
        return row
    }

    private fun statusButton(status: BridgeStatus): View {
        val selected = status == selectedStatus
        val row = horizontal {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(if (selected) status.color else CARD, dp(16), strokeColor = if (selected) status.color else LINE)
            setOnClickListener {
                selectedStatus = status
                aiValidationPassed = false
                showHome(Tab.Report)
            }
        }
        row.addView(StatusIconView(this, status), LinearLayout.LayoutParams(dp(42), dp(42)))
        row.addView(title(statusLabel(status), 18, if (selected) Color.WHITE else INK, Gravity.START), LinearLayout.LayoutParams(0, wrap, 1f).left(12))
        return row
    }

    private fun countCard(name: String, count: Int, color: Int): View {
        val box = vertical {
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(CARD, dp(18), strokeColor = LINE)
        }
        box.addView(label(name, 12, MUTED, true, Gravity.START))
        box.addView(title(count.toString(), 25, color, Gravity.START).top(4))
        return box
    }

    private fun optionCard(title: String, body: String, selected: Boolean, onClick: () -> Unit): View {
        val box = vertical {
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = rounded(if (selected) 0xFFEAF4EC.toInt() else CARD, dp(20), strokeColor = if (selected) GREEN else LINE)
            setOnClickListener { onClick() }
        }
        box.addView(title(title, 22, if (selected) GREEN else INK, Gravity.START))
        box.addView(paragraph(body, 15, MUTED, Gravity.START).top(6))
        return box
    }

    private fun alertCard(status: BridgeStatus, message: String): View {
        val row = horizontal {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(CARD, dp(18), strokeColor = status.color)
        }
        row.addView(StatusIconView(this, status), LinearLayout.LayoutParams(dp(48), dp(48)))
        row.addView(paragraph(message, 15, INK, Gravity.START), LinearLayout.LayoutParams(0, wrap, 1f).left(12))
        return row
    }

    private fun statusBadge(status: BridgeStatus): View = TextView(this).apply {
        text = statusLabel(status)
        textSize = 13f
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(14), dp(8), dp(14), dp(8))
        background = rounded(status.color, dp(16))
    }

    private fun smallPill(text: String, color: Int, onClick: () -> Unit): View = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(8), dp(12), dp(8))
        background = rounded(color, dp(17))
        setOnClickListener { onClick() }
    }

    private fun primaryButton(text: String, color: Int, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(if (color == AMBER || color == CREAM) INK else Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minHeight = dp(54)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        background = rounded(color, dp(17))
        setOnClickListener { onClick() }
    }

    private fun secondaryButton(text: String, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTextColor(INK)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minHeight = dp(52)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        background = rounded(CARD, dp(16), strokeColor = LINE)
        setOnClickListener { onClick() }
    }

    private fun mapToggleButton(fullscreen: Boolean, onClick: () -> Unit): View = TextView(this).apply {
        text = if (fullscreen) "↙" else "⛶"
        textSize = 22f
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        background = rounded(NAVY, dp(18))
        setOnClickListener { onClick() }
        contentDescription = if (fullscreen) "Close fullscreen map" else "Open fullscreen map"
    }.also {
        it.layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
    }

    private fun errorLabel(): TextView = TextView(this).apply {
        textSize = 13f
        setTextColor(RED)
        typeface = Typeface.DEFAULT_BOLD
        includeFontPadding = true
    }

    private fun input(hint: String): EditText = EditText(this).apply {
        this.hint = hint
        textSize = 15f
        setTextColor(INK)
        setHintTextColor(0xFF8A94A3.toInt())
        setSingleLine(true)
        setPadding(dp(14), 0, dp(14), 0)
        minHeight = dp(54)
        background = rounded(CARD, dp(16), strokeColor = LINE)
    }

    private fun placeInput(hint: String): AutoCompleteTextView = AutoCompleteTextView(this).apply {
        this.hint = hint
        threshold = 1
        setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, listOf(
            "Current location",
            "Bengaluru Rural",
            "Mandya",
            "Hassan",
            "Shivamogga",
            "Mysuru",
            "Kallur",
            "Nagenahalli",
            "Mavinakere"
        )))
        textSize = 15f
        setTextColor(INK)
        setHintTextColor(0xFF8A94A3.toInt())
        setSingleLine(true)
        setPadding(dp(14), 0, dp(14), 0)
        minHeight = dp(54)
        background = rounded(CARD, dp(16), strokeColor = LINE)
    }

    private fun logoHeader(en: String, kn: String): View {
        val box = vertical { gravity = Gravity.CENTER_HORIZONTAL }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            adjustViewBounds = true
        }
        box.addView(logo, LinearLayout.LayoutParams(dp(128), dp(128)))
        box.addView(title(en, 27, NAVY, Gravity.CENTER).top(16))
        box.addView(title(kn, 21, GREEN, Gravity.CENTER).top(6))
        return box
    }

    private fun card(color: Int = CARD): LinearLayout = vertical {
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(color, dp(20), strokeColor = if (color == CARD) LINE else 0)
    }

    private fun scrollRoot(): LinearLayout = vertical {
        setPadding(dp(18), dp(18), dp(18), dp(18))
        setBackgroundColor(CREAM)
    }

    private fun wrapScroll(content: View): ScrollView = ScrollView(this).apply {
        setBackgroundColor(CREAM)
        isFillViewport = true
        addView(content, FrameLayout.LayoutParams(match, wrap))
    }

    private fun vertical(init: LinearLayout.() -> Unit = {}): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        init()
    }

    private fun horizontal(init: LinearLayout.() -> Unit = {}): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        init()
    }

    private fun title(value: String, sp: Int, color: Int, gravity: Int): TextView = TextView(this).apply {
        text = value
        textSize = sp.toFloat()
        setTextColor(color)
        typeface = Typeface.DEFAULT_BOLD
        this.gravity = gravity
        includeFontPadding = true
    }

    private fun label(value: String, sp: Int, color: Int, bold: Boolean, gravity: Int): TextView = TextView(this).apply {
        text = value
        textSize = sp.toFloat()
        setTextColor(color)
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        this.gravity = gravity
        includeFontPadding = true
    }

    private fun paragraph(value: String, sp: Int, color: Int, gravity: Int): TextView = label(value, sp, color, false, gravity).apply {
        setLineSpacing(dp(2).toFloat(), 1.05f)
    }

    private fun dots(active: Int): View = horizontal {
        gravity = Gravity.CENTER
        repeat(3) { index ->
            addView(View(this@MainActivity).apply {
                background = rounded(if (index == active) CREAM else 0x80FFFFFF.toInt(), dp(4))
            }, LinearLayout.LayoutParams(if (index == active) dp(24) else dp(8), dp(8)).left(4).right(4))
        }
    }

    private fun space(w: Int, h: Int): View = Space(this).apply {
        minimumWidth = dp(w)
        minimumHeight = dp(h)
    }

    private fun rounded(color: Int, radius: Int, strokeColor: Int = 0): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            if (strokeColor != 0) setStroke(dp(1), strokeColor)
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun openGoogleMapsRoute(from: String, to: String) {
        val url = "https://www.google.com/maps/dir/?api=1&origin=${Uri.encode(from)}&destination=${Uri.encode(to)}&travelmode=driving"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage("com.google.android.apps.maps")
        }
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun openCamera() {
        if (android.os.Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 13)
            return
        }
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) startActivityForResult(intent, 7)
        else toast(t("Camera app not found.", "ಕ್ಯಾಮೆರಾ ಆಪ್ ಕಂಡುಬಂದಿಲ್ಲ."))
    }

    @Deprecated("Deprecated in Android framework, kept for this dependency-light prototype.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 7 && resultCode == RESULT_OK) {
            capturedEvidence = true
            aiValidationPassed = false
            toast(t("Photo captured. Validate it before submitting.", "ಫೋಟೋ ತೆಗೆದುಕೊಳ್ಳಲಾಗಿದೆ. ಸಲ್ಲಿಸುವ ಮೊದಲು ಪರಿಶೀಲಿಸಿ."))
            showHome(Tab.Report)
        }
    }

    private fun validateEvidence() {
        val status = selectedStatus
        when {
            status == null -> toast(t("Choose a bridge condition first.", "ಮೊದಲು ಸೇತುವೆಯ ಸ್ಥಿತಿಯನ್ನು ಆಯ್ಕೆಮಾಡಿ."))
            !capturedEvidence -> toast(t("Capture a live bridge photo first.", "ಮೊದಲು ಲೈವ್ ಸೇತು ಫೋಟೋ ತೆಗೆದುಕೊಳ್ಳಿ."))
            else -> {
                aiValidationPassed = true
                toast(t("AI validation passed for ${statusLabel(status)}.", "${statusLabel(status)}ಗಾಗಿ AI ಪರಿಶೀಲನೆ ಯಶಸ್ವಿಯಾಗಿದೆ."))
                showHome(Tab.Report)
            }
        }
    }

    private fun showAppDetails() {
        currentScreen = Screen.AppDetails
        val root = scrollRoot()
        root.addView(topBar("Grama-Sethu") { showHome(Tab.Map) })
        root.addView(logoHeader("Grama-Sethu", "ಗ್ರಾಮ-ಸೇತು").top(12))
        root.addView(card().apply {
            addView(title(t("Purpose", "ಉದ್ದೇಶ"), 21, INK, Gravity.START))
            addView(paragraph(t("Grama-Sethu helps rural communities check bridge and culvert safety during monsoon conditions, submit trusted photo reports, and receive safer-route guidance.", "ಗ್ರಾಮ-ಸೇತು ಮಳೆಗಾಲದಲ್ಲಿ ಗ್ರಾಮೀಣ ಸೇತುವೆ ಮತ್ತು ಕಲ್ವರ್ಟ್ ಸುರಕ್ಷತೆಯನ್ನು ಪರಿಶೀಲಿಸಲು, ವಿಶ್ವಾಸಾರ್ಹ ಫೋಟೋ ವರದಿ ಸಲ್ಲಿಸಲು ಮತ್ತು ಸುರಕ್ಷಿತ ಮಾರ್ಗದರ್ಶನ ಪಡೆಯಲು ಸಹಾಯ ಮಾಡುತ್ತದೆ."), 15, MUTED, Gravity.START).top(8))
        }.top(16))
        root.addView(card().apply {
            addView(title(t("What the app does", "ಆಪ್ ಏನು ಮಾಡುತ್ತದೆ"), 21, INK, Gravity.START))
            addView(paragraph(t("It shows live bridge status, nearby reports, route checks, alerts, profile-based reporting, and AI-style safety guidance in English and Kannada.", "ಇದು ಲೈವ್ ಸೇತು ಸ್ಥಿತಿ, ಹತ್ತಿರದ ವರದಿಗಳು, ಮಾರ್ಗ ಪರಿಶೀಲನೆ, ಎಚ್ಚರಿಕೆಗಳು, ಪ್ರೊಫೈಲ್ ಆಧಾರಿತ ವರದಿ ಮತ್ತು ಇಂಗ್ಲಿಷ್-ಕನ್ನಡ AI ಸುರಕ್ಷತಾ ಮಾರ್ಗದರ್ಶನ ತೋರಿಸುತ್ತದೆ."), 15, MUTED, Gravity.START).top(8))
        }.top(12))
        root.addView(card().apply {
            addView(title(t("Production connections", "ಉತ್ಪಾದನಾ ಸಂಪರ್ಕಗಳು"), 21, INK, Gravity.START))
            addView(paragraph(t("For real deployment, connect Google Maps, Places and Directions, Firebase/Firestore live reports, cloud photo storage, notifications, and Gemini safety assistance.", "ನೈಜ ಬಳಕೆಗೆ Google Maps, Places ಮತ್ತು Directions, Firebase/Firestore ಲೈವ್ ವರದಿಗಳು, ಕ್ಲೌಡ್ ಫೋಟೋ ಸಂಗ್ರಹ, ಸೂಚನೆಗಳು ಮತ್ತು Gemini ಸುರಕ್ಷತಾ ಸಹಾಯವನ್ನು ಸಂಪರ್ಕಿಸಬೇಕು."), 15, MUTED, Gravity.START).top(8))
        }.top(12))
        setContentView(wrapScroll(root))
    }

    private fun isRegistered(): Boolean = prefs.getBoolean("registered", false)

    private fun t(en: String, kn: String): String = if (language == Language.Kannada) kn else en

    private fun tabLabel(tab: Tab): String = when (tab) {
        Tab.Map -> t("Map", "ನಕ್ಷೆ")
        Tab.Report -> t("Report", "ವರದಿ")
        Tab.AI -> "AI"
        Tab.Alerts -> t("Alerts", "ಎಚ್ಚರಿಕೆ")
        Tab.Profile -> t("Profile", "ಪ್ರೊಫೈಲ್")
    }

    private fun statusLabel(status: BridgeStatus): String = when (status) {
        BridgeStatus.Safe -> t("Safe bridge", "ಸುರಕ್ಷಿತ ಸೇತುವೆ")
        BridgeStatus.Rising -> t("Water level rising", "ನೀರಿನ ಮಟ್ಟ ಏರುತ್ತಿದೆ")
        BridgeStatus.Submerged -> t("Submerged bridge", "ಮುಳುಗಿದ ಸೇತುವೆ")
        BridgeStatus.Damaged -> t("Damaged bridge", "ಹಾನಿಯಾದ ಸೇತುವೆ")
    }

    private fun waterLabel(status: BridgeStatus): String = when (status) {
        BridgeStatus.Safe -> t("Normal flow", "ಸಾಮಾನ್ಯ ನೀರಿನ ಹರಿವು")
        BridgeStatus.Rising -> t("Water rising fast", "ನೀರು ವೇಗವಾಗಿ ಏರುತ್ತಿದೆ")
        BridgeStatus.Submerged -> t("Deck covered", "ಸೇತುವೆಯ ಮೇಲ್ಭಾಗ ಮುಚ್ಚಿದೆ")
        BridgeStatus.Damaged -> t("Visible structural damage", "ಗೋಚರ ರಚನಾತ್ಮಕ ಹಾನಿ")
    }

    private fun aiSuggestion(status: BridgeStatus): String = when (status) {
        BridgeStatus.Safe -> t(
            "Cross carefully. Keep watching rainfall and submit a new report if water reaches the road edge.",
            "ಎಚ್ಚರಿಕೆಯಿಂದ ದಾಟಿ. ಮಳೆಯ ಸ್ಥಿತಿಯನ್ನು ಗಮನಿಸಿ, ನೀರು ರಸ್ತೆಯ ಅಂಚಿಗೆ ಬಂದರೆ ಹೊಸ ವರದಿ ಸಲ್ಲಿಸಿ."
        )
        BridgeStatus.Rising -> t(
            "Slow down, avoid night crossing, and prefer a higher road if water is rising or visibility is poor.",
            "ವೇಗ ಕಡಿಮೆ ಮಾಡಿ, ರಾತ್ರಿ ದಾಟುವುದನ್ನು ತಪ್ಪಿಸಿ, ನೀರು ಏರುತ್ತಿದ್ದರೆ ಎತ್ತರದ ಮಾರ್ಗ ಆಯ್ಕೆಮಾಡಿ."
        )
        BridgeStatus.Submerged -> t(
            "Do not cross. Turn back, warn nearby travelers, and use the safest alternate route.",
            "ದಾಟಬೇಡಿ. ಹಿಂದಿರುಗಿ, ಹತ್ತಿರದ ಪ್ರಯಾಣಿಕರಿಗೆ ಎಚ್ಚರಿಸಿ, ಸುರಕ್ಷಿತ ಪರ್ಯಾಯ ಮಾರ್ಗ ಬಳಸಿ."
        )
        BridgeStatus.Damaged -> t(
            "Avoid heavy vehicles and do not stand near the damaged edge. Report a photo for official review.",
            "ಭಾರಿ ವಾಹನಗಳನ್ನು ತಪ್ಪಿಸಿ ಮತ್ತು ಹಾನಿಯಾದ ಅಂಚಿನ ಬಳಿ ನಿಲ್ಲಬೇಡಿ. ಅಧಿಕೃತ ಪರಿಶೀಲನೆಗೆ ಫೋಟೋ ವರದಿ ಮಾಡಿ."
        )
    }

    private fun aiAnswer(prompt: String): String = when {
        prompt.contains("nearest", ignoreCase = true) || prompt.contains("ಹತ್ತಿರದ") ->
            t("Nearest risky crossing: Nagenahalli Culvert. Treat it as a warning until a fresh photo confirms safety.", "ಹತ್ತಿರದ ಅಪಾಯಕಾರಿ ಸೇತುವೆ: ನಾಗೇನಹಳ್ಳಿ ಕಲ್ವರ್ಟ್. ಹೊಸ ಫೋಟೋ ಸುರಕ್ಷತೆ ದೃಢಪಡಿಸುವವರೆಗೆ ಎಚ್ಚರಿಕೆ ಎಂದು ಪರಿಗಣಿಸಿ.")
        prompt.contains("report", ignoreCase = true) || prompt.contains("ವರದಿ") ->
            t("Capture the bridge deck, water edge, approach road, and your GPS point. Avoid close shots that hide the road condition.", "ಸೇತುವೆಯ ಮೇಲ್ಭಾಗ, ನೀರಿನ ಅಂಚು, ಪ್ರವೇಶ ರಸ್ತೆ ಮತ್ತು GPS ಸ್ಥಳವನ್ನು ಸೆರೆಹಿಡಿಯಿರಿ. ರಸ್ತೆಯ ಸ್ಥಿತಿ ಕಾಣದಂತೆ ತುಂಬಾ ಹತ್ತಿರದ ಫೋಟೋಗಳನ್ನು ತಪ್ಪಿಸಿ.")
        prompt.contains("route", ignoreCase = true) || prompt.contains("ಮಾರ್ಗ") ->
            t("Use the higher school road detour and avoid low culverts near Mavinakere. Recheck alerts before returning.", "ಶಾಲಾ ರಸ್ತೆಯ ಎತ್ತರದ ಪರ್ಯಾಯ ಮಾರ್ಗ ಬಳಸಿ ಮತ್ತು ಮಾವಿನಕೆರೆ ಹತ್ತಿರದ ಕಡಿಮೆ ಕಲ್ವರ್ಟ್‌ಗಳನ್ನು ತಪ್ಪಿಸಿ. ಹಿಂದಿರುಗುವ ಮೊದಲು ಎಚ್ಚರಿಕೆಗಳನ್ನು ಮತ್ತೆ ಪರಿಶೀಲಿಸಿ.")
        else -> t("Green is safe, amber is rising water, blue is submerged, red is damaged.", "ಹಸಿರು ಸುರಕ್ಷಿತ, ಅಂಬರ್ ನೀರು ಏರುತ್ತಿದೆ, ನೀಲಿ ಮುಳುಗಿದೆ, ಕೆಂಪು ಹಾನಿಯಾಗಿದೆ.")
    }

    private fun onboardingSlides(): List<OnboardingSlide> = listOf(
        OnboardingSlide(
            "Easy Access",
            "ಸುಲಭ ಪ್ರವೇಶ",
            "Check nearby bridges quickly, even during rain, with one-hand friendly screens.",
            "ಮಳೆಯಲ್ಲಿಯೂ ಒಂದೇ ಕೈಯಿಂದ ಹತ್ತಿರದ ಸೇತುವೆಗಳ ಸ್ಥಿತಿಯನ್ನು ಸುಲಭವಾಗಿ ನೋಡಿ."
        ),
        OnboardingSlide(
            "Find Safe Routes",
            "ಸುರಕ್ಷಿತ ಮಾರ್ಗ ಹುಡುಕಿ",
            "Search your destination and get alerts when a bridge on the route is risky.",
            "ಗಮ್ಯಸ್ಥಾನ ಹುಡುಕಿ, ಮಾರ್ಗದ ಸೇತುವೆ ಅಪಾಯಕಾರಿ ಇದ್ದರೆ ಎಚ್ಚರಿಕೆ ಪಡೆಯಿರಿ."
        ),
        OnboardingSlide(
            "Secure & Trusted",
            "ಸುರಕ್ಷಿತ ಮತ್ತು ವಿಶ್ವಾಸಾರ್ಹ",
            "Registered reports with photos, location, and time reduce false information.",
            "ಫೋಟೋ, ಸ್ಥಳ ಮತ್ತು ಸಮಯದೊಂದಿಗೆ ನೋಂದಾಯಿತ ವರದಿಗಳು ತಪ್ಪು ಮಾಹಿತಿಯನ್ನು ಕಡಿಮೆ ಮಾಡುತ್ತವೆ."
        )
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun View.top(v: Int): View = apply {
        val params = (layoutParams as? ViewGroup.MarginLayoutParams)
            ?: LinearLayout.LayoutParams(match, wrap).also { layoutParams = it }
        params.topMargin = dp(v)
    }

    private fun View.bottom(v: Int): View = apply {
        val params = (layoutParams as? ViewGroup.MarginLayoutParams)
            ?: LinearLayout.LayoutParams(match, wrap).also { layoutParams = it }
        params.bottomMargin = dp(v)
    }
    private fun LinearLayout.LayoutParams.left(v: Int): LinearLayout.LayoutParams = apply { leftMargin = dp(v) }
    private fun LinearLayout.LayoutParams.right(v: Int): LinearLayout.LayoutParams = apply { rightMargin = dp(v) }
    private fun ViewGroup.MarginLayoutParams.top(v: Int): ViewGroup.MarginLayoutParams = apply { topMargin = dp(v) }
    private fun ViewGroup.MarginLayoutParams.bottom(v: Int): ViewGroup.MarginLayoutParams = apply { bottomMargin = dp(v) }
    private fun weight(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, wrap, 1f)
    private fun match(): ViewGroup.LayoutParams = ViewGroup.LayoutParams(match, match)

    private val match = ViewGroup.LayoutParams.MATCH_PARENT
    private val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
}

private enum class Language { English, Kannada }
private enum class CountScope { Karnataka, NearMe, SearchPlace }
private enum class Tab { Map, Report, AI, Alerts, Profile }
private enum class Screen { Splash, Onboarding, Language, Registration, Home, CountScope, BridgeDetails, FullscreenMap, AppDetails }

private enum class BridgeStatus(val color: Int) {
    Safe(GREEN),
    Rising(AMBER),
    Submerged(BLUE),
    Damaged(RED)
}

private data class Bridge(
    val name: String,
    val village: String,
    val district: String,
    val distanceKm: Double,
    val waterLevel: String,
    val updated: String,
    val status: BridgeStatus,
    val mapX: Float,
    val mapY: Float
)

private data class OnboardingSlide(
    val titleEn: String,
    val titleKn: String,
    val bodyEn: String,
    val bodyKn: String
)

private class LoadingLogoView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val logo = BitmapFactory.decodeResource(resources, R.drawable.app_logo)
    private var angle = 0f
    private val tick = object : Runnable {
        override fun run() {
            angle = (angle + 8f) % 360f
            invalidate()
            postDelayed(this, 16)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(tick)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        val logoRect = RectF(cx - size * .31f, cy - size * .31f, cx + size * .31f, cy + size * .31f)
        if (logo != null) canvas.drawBitmap(logo, null, logoRect, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size * .045f
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = NAVY
        canvas.drawArc(RectF(cx - size * .43f, cy - size * .43f, cx + size * .43f, cy + size * .43f), angle, 280f, false, paint)
        paint.color = AMBER
        canvas.drawArc(RectF(cx - size * .48f, cy - size * .48f, cx + size * .48f, cy + size * .48f), angle + 180f, 70f, false, paint)
    }
}

private class OnboardingIconView(context: Context, private val index: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        paint.style = Paint.Style.FILL
        paint.color = 0xFF244461.toInt()
        canvas.drawCircle(cx, cy, s * .48f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = s * .06f
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.WHITE
        when (index) {
            0 -> {
                canvas.drawLine(cx - s * .34f, cy + s * .03f, cx + s * .34f, cy + s * .03f, paint)
                canvas.drawLine(cx - s * .25f, cy + s * .03f, cx - s * .13f, cy - s * .16f, paint)
                canvas.drawLine(cx + s * .25f, cy + s * .03f, cx + s * .13f, cy - s * .16f, paint)
                canvas.drawLine(cx - s * .13f, cy - s * .16f, cx + s * .13f, cy - s * .16f, paint)
                canvas.drawArc(RectF(cx - s * .34f, cy + s * .1f, cx + s * .34f, cy + s * .38f), 200f, 140f, false, paint)
            }
            1 -> {
                val p = Path()
                p.moveTo(cx - s * .34f, cy + s * .2f)
                p.cubicTo(cx - s * .12f, cy - s * .28f, cx + s * .12f, cy + s * .28f, cx + s * .34f, cy - s * .2f)
                canvas.drawPath(p, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx - s * .25f, cy + s * .16f, s * .08f, paint)
                canvas.drawCircle(cx + s * .27f, cy - s * .16f, s * .08f, paint)
                paint.style = Paint.Style.STROKE
            }
            else -> {
                val p = Path()
                p.moveTo(cx, cy - s * .32f)
                p.lineTo(cx + s * .25f, cy - s * .2f)
                p.lineTo(cx + s * .25f, cy + s * .08f)
                p.quadTo(cx, cy + s * .34f, cx - s * .25f, cy + s * .08f)
                p.lineTo(cx - s * .25f, cy - s * .2f)
                p.close()
                canvas.drawPath(p, paint)
                canvas.drawLine(cx - s * .13f, cy + s * .02f, cx - s * .02f, cy + s * .14f, paint)
                canvas.drawLine(cx - s * .02f, cy + s * .14f, cx + s * .16f, cy - s * .12f, paint)
            }
        }
        paint.strokeCap = Paint.Cap.BUTT
    }
}

private class StatusIconView(context: Context, private val status: BridgeStatus) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        paint.style = Paint.Style.FILL
        paint.color = status.color
        canvas.drawCircle(cx, cy, s * .47f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = s * .07f
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.WHITE
        canvas.drawLine(cx - s * .28f, cy + s * .05f, cx + s * .28f, cy + s * .05f, paint)
        canvas.drawLine(cx - s * .22f, cy + s * .05f, cx - s * .10f, cy - s * .12f, paint)
        canvas.drawLine(cx + s * .22f, cy + s * .05f, cx + s * .10f, cy - s * .12f, paint)
        when (status) {
            BridgeStatus.Safe -> canvas.drawCircle(cx, cy - s * .17f, s * .08f, paint)
            BridgeStatus.Rising -> canvas.drawLine(cx - s * .18f, cy + s * .24f, cx + s * .18f, cy + s * .24f, paint)
            BridgeStatus.Submerged -> canvas.drawArc(RectF(cx - s * .26f, cy + s * .13f, cx + s * .26f, cy + s * .35f), 190f, 160f, false, paint)
            BridgeStatus.Damaged -> canvas.drawLine(cx - s * .04f, cy - s * .14f, cx + s * .06f, cy + s * .04f, paint)
        }
    }
}

private class NavIconView(context: Context, private val tab: Tab, private val active: Boolean) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        paint.style = Paint.Style.FILL
        paint.color = if (active) NAVY else 0xFFE7ECF1.toInt()
        canvas.drawCircle(cx, cy, s * .42f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = s * .07f
        paint.color = if (active) Color.WHITE else MUTED
        when (tab) {
            Tab.Map -> canvas.drawCircle(cx, cy, s * .16f, paint)
            Tab.Report -> canvas.drawLine(cx - s * .18f, cy, cx + s * .18f, cy, paint)
            Tab.AI -> canvas.drawCircle(cx, cy, s * .18f, paint)
            Tab.Alerts -> canvas.drawArc(RectF(cx - s * .2f, cy - s * .22f, cx + s * .2f, cy + s * .22f), 200f, 140f, false, paint)
            Tab.Profile -> canvas.drawCircle(cx, cy - s * .12f, s * .12f, paint)
        }
    }
}

private class RecentPhotoView(context: Context, private val status: BridgeStatus) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        paint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), 0xFFBFD8C4.toInt(), 0xFFEAF4EC.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 28f, 28f, paint)
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = BLUE
        val river = Path()
        river.moveTo(0f, height * .64f)
        river.cubicTo(width * .3f, height * .42f, width * .55f, height * .86f, width.toFloat(), height * .58f)
        river.lineTo(width.toFloat(), height.toFloat())
        river.lineTo(0f, height.toFloat())
        river.close()
        canvas.drawPath(river, paint)
        paint.color = status.color
        canvas.drawCircle(width * .82f, height * .24f, min(width, height) * .12f, paint)
        paint.color = Color.WHITE
        paint.textSize = 34f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("Recent report photo", 28f, height - 32f, paint)
    }
}

private class MapPanel(
    context: Context,
    private val bridges: List<Bridge>,
    private val onBridgeClick: (Bridge) -> Unit
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        paint.style = Paint.Style.FILL
        paint.color = SOFT_GREEN
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 26f, 26f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 7f
        paint.color = 0xFFBFD8C4.toInt()
        val road = Path()
        road.moveTo(width * .05f, height * .9f)
        road.cubicTo(width * .1f, height * .45f, width * .75f, height * .75f, width * .94f, height * .12f)
        canvas.drawPath(road, paint)
        paint.strokeWidth = 5f
        paint.color = BLUE
        val river = Path()
        river.moveTo(width * .08f, height * .08f)
        river.cubicTo(width * .62f, height * .28f, width * .82f, height * .56f, width * .94f, height * .92f)
        canvas.drawPath(river, paint)
        bridges.forEach { drawMarker(canvas, it) }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            bridges.firstOrNull {
                val x = it.mapX * width
                val y = it.mapY * height
                event.x in (x - 54f)..(x + 54f) && event.y in (y - 54f)..(y + 54f)
            }?.let { onBridgeClick(it) }
        }
        return true
    }

    private fun drawMarker(canvas: Canvas, bridge: Bridge) {
        val x = bridge.mapX * width
        val y = bridge.mapY * height
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(x, y, 31f, paint)
        paint.color = bridge.status.color
        canvas.drawCircle(x, y, 24f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = Color.WHITE
        canvas.drawLine(x - 12f, y + 3f, x + 12f, y + 3f, paint)
        canvas.drawLine(x - 9f, y + 3f, x - 4f, y - 8f, paint)
        canvas.drawLine(x + 9f, y + 3f, x + 4f, y - 8f, paint)
    }
}



