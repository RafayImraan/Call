package com.callguardai.client

import android.Manifest
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private lateinit var liveGuardBadgeTextView: TextView
    private lateinit var liveGuardToggleButton: Button
    private lateinit var liveTranscriptTextView: TextView
    private lateinit var forwardingBadgeTextView: TextView
    private lateinit var forwardingInstructionTextView: TextView
    private lateinit var toggleForwardingButton: Button
    private lateinit var backendUrlInput: EditText
    private lateinit var apiKeyInput: EditText
    private lateinit var callIdInput: EditText
    private lateinit var connectionStateTextView: TextView
    private lateinit var alertCardLayout: LinearLayout
    private lateinit var alertLabelTextView: TextView
    private lateinit var alertScoreTextView: TextView
    private lateinit var alertReasonsTextView: TextView
    private lateinit var alertSnippetTextView: TextView
    private lateinit var alertLatencyTextView: TextView
    private lateinit var feedbackStatusTextView: TextView
    private lateinit var trustedContactInput: EditText
    private lateinit var trustedStatusTextView: TextView

    private var forwardingState: ForwardingState = ForwardingState.UNKNOWN
    private var liveGuardState: LiveGuardState = LiveGuardState.IDLE
    private var selectedLanguageTag: String = ""
    private var latestAlert: AlertEvent? = null

    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startLiveGuardService()
        } else {
            updateLiveGuardUi(
                LiveGuardState.UNAVAILABLE,
                getString(R.string.live_error_permission),
                "",
            )
        }
    }

    private val alertBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val rawAlert = intent?.getStringExtra(AlertReceiver.EXTRA_ALERT_JSON) ?: return
            val event = AlertParser.fromJson(rawAlert) ?: return
            latestAlert = event
            updateLatestAlertUi(event)
        }
    }

    private val stateBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val rawState = intent?.getStringExtra(CallBridgeService.EXTRA_STATE) ?: return
            val message = intent.getStringExtra(CallBridgeService.EXTRA_MESSAGE).orEmpty()
            val state = try {
                CallBridgeState.valueOf(rawState)
            } catch (_: IllegalArgumentException) {
                CallBridgeState.DISCONNECTED
            }
            updateConnectionState(state, message)
        }
    }

    private val liveStateBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val rawState = intent?.getStringExtra(LiveGuardService.EXTRA_LIVE_STATE) ?: return
            val message = intent.getStringExtra(LiveGuardService.EXTRA_LIVE_MESSAGE).orEmpty()
            val transcript = intent.getStringExtra(LiveGuardService.EXTRA_LIVE_TRANSCRIPT).orEmpty()
            val state = try {
                LiveGuardState.valueOf(rawState)
            } catch (_: IllegalArgumentException) {
                LiveGuardState.IDLE
            }
            updateLiveGuardUi(state, message, transcript)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        CallGuardCrashHandler.init(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        forwardingState = loadForwardingState()
        val contentView = createContentView()
        setContentView(contentView)
        ViewCompat.requestApplyInsets(contentView)
        requestNotificationPermissionIfNeeded()
        updateLiveGuardUi(
            LiveGuardService.latestState,
            if (LiveGuardService.latestState == LiveGuardState.IDLE) {
                getString(R.string.live_state_idle)
            } else {
                getString(R.string.live_state_listening)
            },
            "",
        )
        updateForwardingUi()
        updateLatestAlertUi(null)
        updateConnectionState(
            CallBridgeService.latestState,
            CallBridgeService.latestState.name.lowercase(),
        )
    }

    override fun onStart() {
        super.onStart()
        val alertFilter = IntentFilter().apply {
            addAction(CallBridgeService.ACTION_ALERT_UI_UPDATED)
            addAction(AlertReceiver.ACTION_ALERT_EVENT)
        }
        registerCompatReceiver(alertBroadcastReceiver, alertFilter)
        registerCompatReceiver(
            stateBroadcastReceiver,
            IntentFilter(CallBridgeService.ACTION_STATE_CHANGED),
        )
        registerCompatReceiver(
            liveStateBroadcastReceiver,
            IntentFilter(LiveGuardService.ACTION_LIVE_STATE_CHANGED),
        )
    }

    override fun onStop() {
        unregisterCompatReceiver(alertBroadcastReceiver)
        unregisterCompatReceiver(stateBroadcastReceiver)
        unregisterCompatReceiver(liveStateBroadcastReceiver)
        super.onStop()
    }

    private fun createContentView(): View {
        val rootLayout = FrameLayout(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(100)) // Bottom padding for navbar
        }

        // 1. Ultra-Premium Top Header Card (Blue/White gradient aesthetic + Settings Gear)
        val headerCard = createGradientCard(intArrayOf(0xFF1E3A8A.toInt(), 0xFF1D4ED8.toInt(), 0xFF2563EB.toInt()))
        val headerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        val headerTextLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerTextLayout.addView(
            textView(getString(R.string.app_name), 26f, bold = true, color = Color.WHITE),
            stackedParams(),
        )
        headerTextLayout.addView(
            textView(getString(R.string.app_subtitle), 12f, color = 0xFF93C5FD.toInt()),
            stackedParams(topMarginDp = 4),
        )
        headerLayout.addView(headerTextLayout)

        // Right side: Online Badge + Settings Gear
        val rightHeaderLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val onlineBadge = textView("● Online", 12f, bold = true, color = 0xFF10B981.toInt()).apply {
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = roundedDrawable(0xFFD1FAE5.toInt(), dp(20))
        }
        rightHeaderLayout.addView(onlineBadge)

        val settingsButton = textView("⚙", 18f, bold = true, color = Color.WHITE).apply {
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener {
                Toast.makeText(this@MainActivity, "CallGuard AI v1.0 — System Secure", Toast.LENGTH_SHORT).show()
            }
        }
        rightHeaderLayout.addView(settingsButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(8)
        })

        headerLayout.addView(rightHeaderLayout, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_VERTICAL
        })
        headerCard.addView(headerLayout)
        root.addView(headerCard, stackedParams())

        // 2. Hero Banner Card (Instant Protection)
        val heroCard = createGradientCard(intArrayOf(0xFF0F172A.toInt(), 0xFF1E293B.toInt()))
        val heroLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        heroLayout.addView(
            textView("⚡ Instant Protection", 18f, bold = true, color = Color.WHITE),
            stackedParams(),
        )
        heroLayout.addView(
            textView("Block spam, prevent OTP fraud, and stop unwanted calls in real-time.", 13f, color = 0xFF94A3B8.toInt()),
            stackedParams(topMarginDp = 6),
        )
        heroCard.addView(heroLayout)
        root.addView(heroCard, stackedParams(topMarginDp = 14))

        // 2.5 Enterprise Threat Analytics Card
        val analyticsData = CallGuardAnalyticsStore.getAnalytics(this)
        val analyticsCard = createCardLayout().apply {
            background = roundedDrawable(0xFFEFF6FF.toInt(), dp(16))
        }
        analyticsCard.addView(
            textView("📊 Enterprise Threat Analytics", 16f, bold = true, color = 0xFF1E40AF.toInt()),
            stackedParams(),
        )
        analyticsCard.addView(
            textView("Estimated Money Saved: Rs. %,d".format(analyticsData.estimatedMoneySavedRs), 13f, bold = true, color = 0xFF047857.toInt()),
            stackedParams(topMarginDp = 4),
        )
        val statsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, 0) }
        statsRow.addView(statBadge("Scams Blocked", "${analyticsData.scamsBlocked}", 0xFFDC2626.toInt()), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) })
        statsRow.addView(statBadge("Cautions", "${analyticsData.cautionsFlagged}", 0xFFD97706.toInt()), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4); marginEnd = dp(4) })
        statsRow.addView(statBadge("Monitored", "${analyticsData.monitoredCalls}", 0xFF2563EB.toInt()), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        analyticsCard.addView(statsRow)

        val breakdownView = textView("Threat Breakdown: OTP Fraud (${analyticsData.otpFraudPercent}%), AnyDesk (${analyticsData.anyDeskPercent}%), Extortion (${analyticsData.extortionPercent}%)", 11f, color = 0xFF475569.toInt())
        analyticsCard.addView(breakdownView, stackedParams(topMarginDp = 8))
        root.addView(analyticsCard, stackedParams(topMarginDp = 14))

        // 3. Live Call Guard Card (Primary Feature)
        val liveCard = createCardLayout()
        val liveHeaderRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val liveTitleLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        liveTitleLayout.addView(
            textView("🛡️ Live Call Guard", 18f, bold = true, color = 0xFF0F172A.toInt()),
            stackedParams(),
        )
        liveTitleLayout.addView(
            textView("Tap Start Live Guard during a call to stay protected.", 13f, color = 0xFF64748B.toInt()),
            stackedParams(topMarginDp = 2),
        )
        liveHeaderRow.addView(liveTitleLayout)

        val activeBadge = textView("Active", 12f, bold = true, color = 0xFF047857.toInt()).apply {
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = roundedDrawable(0xFFD1FAE5.toInt(), dp(12))
        }
        liveHeaderRow.addView(activeBadge, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_VERTICAL
        })
        liveCard.addView(liveHeaderRow)

        liveGuardBadgeTextView = textView(getString(R.string.live_state_idle), 13f, bold = true).apply {
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = roundedDrawable(0xFFF1F5F9.toInt(), dp(10))
        }
        liveCard.addView(liveGuardBadgeTextView, stackedParams(topMarginDp = 12))
        liveTranscriptTextView = textView(getString(R.string.live_transcript_placeholder), 13f, color = 0xFF334155.toInt())
        liveCard.addView(liveTranscriptTextView, stackedParams(topMarginDp = 8))

        val langRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val langOptions = listOf(
            "" to getString(R.string.live_lang_auto),
            "ur-PK" to getString(R.string.live_lang_urdu),
            "en-PK" to getString(R.string.live_lang_english),
        )
        langOptions.forEachIndexed { index, (tag, label) ->
            val btn = styledButton(label, primary = false) { selectedLanguageTag = tag }
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (index > 0) marginStart = dp(6)
                if (index < langOptions.lastIndex) marginEnd = dp(6)
            }
            langRow.addView(btn, lp)
        }
        liveCard.addView(langRow, stackedParams(topMarginDp = 12))

        liveGuardToggleButton = styledButton("▶  " + getString(R.string.live_start), primary = true) {
            toggleLiveGuard()
        }
        liveCard.addView(liveGuardToggleButton, stackedParams(topMarginDp = 12))

        val testButton = styledButton("🔊  " + getString(R.string.live_test_alert), primary = false, danger = true) {
            runLocalTestAlert()
        }
        liveCard.addView(testButton, stackedParams(topMarginDp = 8))
        root.addView(liveCard, stackedParams(topMarginDp = 14))

        // 4. Latest Alert Card
        alertCardLayout = createCardLayout().apply {
            background = roundedDrawable(0xFFFEF2F2.toInt(), dp(16))
        }
        alertCardLayout.addView(
            textView("🚨 Latest Alert", 16f, bold = true, color = 0xFF991B1B.toInt()),
            stackedParams(),
        )
        alertLabelTextView = textView(getString(R.string.alert_none), 18f, bold = true, color = 0xFF7F1D1D.toInt())
        alertScoreTextView = textView(getString(R.string.alert_score_placeholder), 14f, color = 0xFF991B1B.toInt())
        alertReasonsTextView = textView(getString(R.string.alert_reasons_placeholder), 14f, color = 0xFF991B1B.toInt())
        alertSnippetTextView = textView(getString(R.string.alert_snippet_placeholder), 14f, color = 0xFF991B1B.toInt())
        alertLatencyTextView = textView(getString(R.string.alert_latency_placeholder), 14f, color = 0xFF991B1B.toInt())

        alertCardLayout.addView(alertLabelTextView, stackedParams(topMarginDp = 8))
        alertCardLayout.addView(alertScoreTextView, stackedParams(topMarginDp = 4))
        alertCardLayout.addView(alertReasonsTextView, stackedParams(topMarginDp = 4))
        alertCardLayout.addView(alertSnippetTextView, stackedParams(topMarginDp = 4))
        alertCardLayout.addView(alertLatencyTextView, stackedParams(topMarginDp = 4))
        alertCardLayout.addView(
            styledButton("📄 Export Incident Summary Log", primary = false) { exportIncidentSummary() },
            stackedParams(topMarginDp = 8),
        )
        root.addView(alertCardLayout, stackedParams(topMarginDp = 14))

        // 5. Trusted Contacts Whitelist Card
        val trustedCard = createCardLayout()
        trustedCard.addView(
            textView("👥 Trusted Contacts Whitelist", 18f, bold = true, color = 0xFF0F172A.toInt()),
            stackedParams(),
        )
        trustedCard.addView(
            textView("Add trusted family/friend numbers to prevent false alarms.", 13f, color = 0xFF64748B.toInt()),
            stackedParams(topMarginDp = 4),
        )
        trustedContactInput = inputField(
            hint = "Enter phone number (e.g. +923001234567)",
            value = "",
            inputType = InputType.TYPE_CLASS_PHONE,
        )
        trustedCard.addView(trustedContactInput, stackedParams(topMarginDp = 10))
        trustedCard.addView(
            styledButton("＋ Add Trusted Contact", primary = false) { addTrustedContact() },
            stackedParams(topMarginDp = 8),
        )
        trustedStatusTextView = textView("Trusted numbers: 0 saved", 13f, color = 0xFF334155.toInt())
        trustedCard.addView(trustedStatusTextView, stackedParams(topMarginDp = 8))
        updateTrustedStatus()
        root.addView(trustedCard, stackedParams(topMarginDp = 14))

        // 6. Forwarding & Notification Guard Card
        val forwardCard = createCardLayout()
        forwardCard.addView(
            textView("🚀 Forwarding & Notification Guard", 18f, bold = true, color = 0xFF0F172A.toInt()),
            stackedParams(),
        )
        forwardingBadgeTextView = textView(
            ForwardingStatusHelper.badgeText(forwardingState),
            15f,
            bold = true,
        ).apply {
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = roundedDrawable(0xFFF1F5F9.toInt(), dp(8))
        }
        forwardCard.addView(forwardingBadgeTextView, stackedParams(topMarginDp = 10))
        forwardingInstructionTextView = textView(
            ForwardingStatusHelper.descriptionFor(forwardingState),
            13f,
            color = 0xFF64748B.toInt(),
        )
        forwardCard.addView(forwardingInstructionTextView, stackedParams(topMarginDp = 8))
        toggleForwardingButton = styledButton("", primary = false) {
            setForwardingState(ForwardingStatusHelper.nextAfterToggle(forwardingState))
        }
        forwardCard.addView(toggleForwardingButton, stackedParams(topMarginDp = 10))
        forwardCard.addView(
            styledButton("📞 " + getString(R.string.forwarding_check_ussd), primary = false) {
                val dialIntent = Intent(
                    Intent.ACTION_DIAL,
                    ("tel:" + Uri.encode(ForwardingStatusHelper.CHECK_UNCONDITIONAL_USSD)).toUri(),
                )
                startActivity(dialIntent)
            },
            stackedParams(topMarginDp = 6),
        )
        forwardCard.addView(
            styledButton("🛡️ " + getString(R.string.notification_access_button), primary = false) {
                openNotificationAccessSettings()
            },
            stackedParams(topMarginDp = 6),
        )
        forwardCard.addView(
            styledButton("⚡ Disable Battery Optimization (Instant Alerts)", primary = false) {
                requestBatteryOptimizationExemption()
            },
            stackedParams(topMarginDp = 6),
        )
        root.addView(forwardCard, stackedParams(topMarginDp = 14))

        // 7. Backend Sync & Feedback Card
        val syncCard = createCardLayout()
        syncCard.addView(
            textView("☁️ Backend Sync (Optional)", 18f, bold = true, color = 0xFF0F172A.toInt()),
            stackedParams(),
        )
        backendUrlInput = inputField(
            hint = getString(R.string.backend_url_hint),
            value = DEFAULT_EMULATOR_URL,
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI,
        )
        syncCard.addView(backendUrlInput, stackedParams(topMarginDp = 10))

        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        presetRow.addView(
            styledButton(getString(R.string.preset_usb), primary = false) {
                backendUrlInput.setText(DEFAULT_USB_URL)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(4)
            },
        )
        presetRow.addView(
            styledButton(getString(R.string.preset_emulator), primary = false) {
                backendUrlInput.setText(DEFAULT_EMULATOR_URL)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(4)
            },
        )
        syncCard.addView(presetRow, stackedParams(topMarginDp = 6))

        apiKeyInput = inputField(
            hint = getString(R.string.api_key_hint),
            value = "",
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
        )
        syncCard.addView(apiKeyInput, stackedParams(topMarginDp = 8))

        callIdInput = inputField(
            hint = getString(R.string.call_id_hint),
            value = DEFAULT_CALL_ID,
            inputType = InputType.TYPE_CLASS_TEXT,
        )
        syncCard.addView(callIdInput, stackedParams(topMarginDp = 8))

        val connectRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val connectBtn = styledButton(getString(R.string.action_connect), primary = true) { connectBridge() }
        val disconnectBtn = styledButton(getString(R.string.action_disconnect), primary = false, danger = true) { disconnectBridge() }
        connectRow.addView(connectBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) })
        connectRow.addView(disconnectBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        syncCard.addView(connectRow, stackedParams(topMarginDp = 10))

        connectionStateTextView = textView(getString(R.string.state_disconnected), 13f, bold = true, color = 0xFF64748B.toInt())
        syncCard.addView(connectionStateTextView, stackedParams(topMarginDp = 8))
        root.addView(syncCard, stackedParams(topMarginDp = 14))

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(0xFFF1F5F9.toInt())
            clipToPadding = false
            addView(root)
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, windowInsets ->
                val insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout() or
                        WindowInsetsCompat.Type.ime(),
                )
                root.setPadding(
                    dp(16) + insets.left,
                    dp(16) + insets.top,
                    dp(16) + insets.right,
                    dp(100) + insets.bottom,
                )
                windowInsets
            }
        }
        rootLayout.addView(scrollView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // 8. Floating Glass-Style Bottom Navigation Bar (Interactive Smooth Scrolling)
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = roundedDrawable(Color.WHITE, dp(24))
            elevation = 16f
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val navButtons = mutableListOf<TextView>()
        val navItems = listOf(
            "🏠\nHome",
            "🛡️\nSecurity",
            "📊\nAnalytics",
            "⚙️\nSettings",
        )
        navItems.forEachIndexed { index, label ->
            val navBtn = TextView(this).apply {
                text = label
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(if (index == 0) 0xFF2563EB.toInt() else 0xFF94A3B8.toInt())
                setTypeface(null, if (index == 0) Typeface.BOLD else Typeface.NORMAL)
                setOnClickListener {
                    navButtons.forEachIndexed { btnIdx, btn ->
                        val isActive = btnIdx == index
                        btn.setTextColor(if (isActive) 0xFF2563EB.toInt() else 0xFF94A3B8.toInt())
                        btn.setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
                    }
                    when (index) {
                        0 -> scrollView.smoothScrollTo(0, 0)
                        1 -> scrollView.smoothScrollTo(0, liveCard.top)
                        2 -> scrollView.smoothScrollTo(0, analyticsCard.top)
                        3 -> scrollView.smoothScrollTo(0, syncCard.top)
                    }
                }
            }
            navButtons.add(navBtn)
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            bottomNav.addView(navBtn, lp)
        }

        val navParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            gravity = Gravity.BOTTOM
            setMargins(dp(20), 0, dp(20), dp(20))
        }
        rootLayout.addView(bottomNav, navParams)

        return rootLayout
    }

    private fun toggleLiveGuard() {
        if (liveGuardState == LiveGuardState.LISTENING || liveGuardState == LiveGuardState.ALERT) {
            stopService(Intent(this, LiveGuardService::class.java))
            updateLiveGuardUi(LiveGuardState.IDLE, getString(R.string.live_state_idle), "")
            return
        }
        val micGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!micGranted) {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        startLiveGuardService()
    }

    private fun startLiveGuardService() {
        val callId = callIdInput.text.toString().trim().ifBlank { DEFAULT_CALL_ID }
        val backendUrl = backendUrlInput.text.toString().trim()
        val apiKey = apiKeyInput.text.toString().trim()
        try {
            ContextCompat.startForegroundService(
                this,
                LiveGuardService.createStartIntent(
                    context = this,
                    callId = callId,
                    languageTag = selectedLanguageTag,
                    backendUrl = backendUrl,
                    apiKey = apiKey,
                ),
            )
            updateLiveGuardUi(
                LiveGuardState.LISTENING,
                getString(R.string.live_state_listening),
                "",
            )
        } catch (_: Exception) {
            updateLiveGuardUi(
                LiveGuardState.UNAVAILABLE,
                getString(R.string.error_start_service),
                "",
            )
        }
    }

    private fun runLocalTestAlert() {
        val sample = getString(R.string.live_test_snippet)
        val assessment = LocalRiskDetector.classify(sample, reasonPrefix = "self_test")
        val event = AlertEvent(
            callId = callIdInput.text.toString().trim().ifBlank { DEFAULT_CALL_ID },
            seq = ((System.currentTimeMillis() / 1000L) % Int.MAX_VALUE).toInt(),
            mode = "OPT_IN_GUARD",
            label = assessment.label,
            tier = assessment.tier,
            score = assessment.score,
            reasons = assessment.reasons,
            snippet = sample,
            cooldownBypass = false,
            vibrate = true,
            sttDegraded = false,
            latencyMs = 0,
        )
        AlertDispatcher.dispatch(applicationContext, event)
        latestAlert = event
        updateLatestAlertUi(event)
    }

    private fun openNotificationAccessSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            feedbackStatusTextView.text = getString(R.string.notification_access_error)
        }
    }

    private fun requestBatteryOptimizationExemption() {
        try {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (_: Exception) {
            feedbackStatusTextView.text = "Could not open battery settings"
        }
    }

    private fun updateLiveGuardUi(state: LiveGuardState, message: String, transcript: String) {
        liveGuardState = state
        if (
            !::liveGuardBadgeTextView.isInitialized ||
            !::liveGuardToggleButton.isInitialized ||
            !::liveTranscriptTextView.isInitialized
        ) {
            return
        }
        liveGuardBadgeTextView.text = message.ifBlank { state.name }
        liveGuardBadgeTextView.background = roundedDrawable(
            when (state) {
                LiveGuardState.LISTENING -> 0xFFD1FAE5.toInt()
                LiveGuardState.ALERT -> 0xFFFEE2E2.toInt()
                LiveGuardState.UNAVAILABLE -> 0xFFFEF3C7.toInt()
                LiveGuardState.IDLE -> 0xFFF1F5F9.toInt()
            },
            dp(8),
        )
        liveGuardToggleButton.text = if (
            state == LiveGuardState.LISTENING || state == LiveGuardState.ALERT
        ) {
            "⏹  " + getString(R.string.live_stop)
        } else {
            "▶  " + getString(R.string.live_start)
        }
        if (transcript.isNotBlank()) {
            liveTranscriptTextView.text = getString(R.string.live_transcript_format, transcript)
        } else if (state == LiveGuardState.IDLE) {
            liveTranscriptTextView.text = getString(R.string.live_transcript_placeholder)
        }
    }

    private fun textView(text: String, textSizeSp: Float, bold: Boolean = false, color: Int = 0xFF0F172A.toInt()): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = textSizeSp
            setTextColor(color)
            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }
        }
    }

    private fun View.addPressAnimation() {
        setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                }
            }
            false
        }
    }

    private fun styledButton(text: String, primary: Boolean, danger: Boolean = false, onClick: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            setOnClickListener { onClick() }
            addPressAnimation()
            val bgColor = when {
                danger -> 0xFFDC2626.toInt()
                primary -> 0xFF2563EB.toInt()
                else -> 0xFFE2E8F0.toInt()
            }
            val textColor = if (primary || danger) Color.WHITE else 0xFF0F172A.toInt()
            setTextColor(textColor)
            background = roundedDrawable(bgColor, dp(12))
            setPadding(dp(16), dp(14), dp(16), dp(14))
            elevation = if (primary) 4f else 0f
        }
    }

    private fun inputField(hint: String, value: String, inputType: Int): EditText {
        return EditText(this).apply {
            this.hint = hint
            setText(value)
            this.inputType = inputType
            isSingleLine = true
            setTextColor(0xFF0F172A.toInt())
            setHintTextColor(0xFF94A3B8.toInt())
            background = roundedDrawable(0xFFFFFFFF.toInt(), dp(12))
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
    }

    private fun createCardLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = roundedDrawable(Color.WHITE, dp(20))
            elevation = 3f
        }
    }

    private fun statBadge(title: String, value: String, color: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedDrawable(Color.WHITE, dp(10))
            setPadding(dp(10), dp(10), dp(10), dp(10))
            gravity = Gravity.CENTER
            addView(textView(value, 18f, bold = true, color = color))
            addView(textView(title, 11f, color = 0xFF64748B.toInt()).apply { gravity = Gravity.CENTER })
        }
    }

    private fun createGradientCard(colors: IntArray): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
                cornerRadius = dp(20).toFloat()
            }
            elevation = 4f
        }
    }

    private fun roundedDrawable(color: Int, radiusPx: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusPx.toFloat()
            setStroke(dp(1), 0xFFE2E8F0.toInt())
        }
    }

    private fun stackedParams(topMarginDp: Int = 0): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            setMargins(0, dp(topMarginDp), 0, 0)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun connectBridge() {
        val backendUrl = backendUrlInput.text.toString().trim()
        val callId = callIdInput.text.toString().trim()
        if (backendUrl.isBlank() || callId.isBlank()) {
            updateConnectionState(
                CallBridgeState.DISCONNECTED,
                getString(R.string.error_missing_backend_or_call_id),
            )
            return
        }
        try {
            ContextCompat.startForegroundService(
                this,
                CallBridgeService.createConnectIntent(this, backendUrl, callId),
            )
            updateConnectionState(
                CallBridgeState.RECONNECTING,
                getString(R.string.state_connecting),
            )
        } catch (_: Exception) {
            updateConnectionState(
                CallBridgeState.DISCONNECTED,
                getString(R.string.error_start_service),
            )
        }
    }

    private fun disconnectBridge() {
        stopService(Intent(this, CallBridgeService::class.java))
        updateConnectionState(
            CallBridgeState.DISCONNECTED,
            getString(R.string.state_disconnected_title),
        )
    }

    private fun updateConnectionState(state: CallBridgeState, message: String) {
        if (!::connectionStateTextView.isInitialized) {
            return
        }
        connectionStateTextView.text = message.ifBlank { state.name }
    }

    private fun loadForwardingState(): ForwardingState {
        val rawState = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getString(KEY_FORWARDING_STATE, ForwardingState.UNKNOWN.name)
            ?: ForwardingState.UNKNOWN.name
        return try {
            ForwardingState.valueOf(rawState)
        } catch (_: IllegalArgumentException) {
            ForwardingState.UNKNOWN
        }
    }

    private fun setForwardingState(state: ForwardingState) {
        forwardingState = state
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit {
            putString(KEY_FORWARDING_STATE, state.name)
        }
        updateForwardingUi()
    }

    private fun updateForwardingUi() {
        if (
            !::forwardingBadgeTextView.isInitialized ||
            !::forwardingInstructionTextView.isInitialized ||
            !::toggleForwardingButton.isInitialized
        ) {
            return
        }
        forwardingBadgeTextView.text = ForwardingStatusHelper.badgeText(forwardingState)
        forwardingBadgeTextView.background = roundedDrawable(
            when (forwardingState) {
                ForwardingState.ENABLED -> 0xFFD1FAE5.toInt()
                ForwardingState.DISABLED -> 0xFFFEE2E2.toInt()
                ForwardingState.UNKNOWN -> 0xFFF1F5F9.toInt()
            },
            dp(8),
        )
        forwardingInstructionTextView.text = ForwardingStatusHelper.descriptionFor(forwardingState)
        toggleForwardingButton.text = if (forwardingState == ForwardingState.ENABLED) {
            "✕  " + getString(R.string.forwarding_mark_off)
        } else {
            "✓  " + getString(R.string.forwarding_mark_on)
        }
        toggleForwardingButton.background = roundedDrawable(
            if (forwardingState == ForwardingState.ENABLED) 0xFFFEE2E2.toInt() else 0xFFD1FAE5.toInt(),
            dp(10),
        )
        toggleForwardingButton.setTextColor(
            if (forwardingState == ForwardingState.ENABLED) 0xFF991B1B.toInt() else 0xFF065F46.toInt(),
        )
    }

    private fun updateLatestAlertUi(event: AlertEvent?) {
        if (
            !::alertCardLayout.isInitialized ||
            !::alertLabelTextView.isInitialized ||
            !::alertScoreTextView.isInitialized ||
            !::alertReasonsTextView.isInitialized ||
            !::alertSnippetTextView.isInitialized ||
            !::alertLatencyTextView.isInitialized
        ) {
            return
        }
        if (event == null) {
            alertCardLayout.background = roundedDrawable(0xFFFEF2F2.toInt(), dp(16))
            alertLabelTextView.text = getString(R.string.alert_none)
            alertScoreTextView.text = getString(R.string.alert_score_placeholder)
            alertReasonsTextView.text = getString(R.string.alert_reasons_placeholder)
            alertSnippetTextView.text = getString(R.string.alert_snippet_placeholder)
            alertLatencyTextView.text = getString(R.string.alert_latency_placeholder)
            return
        }
        alertCardLayout.background = roundedDrawable(
            when (event.label) {
                "SCAM" -> 0xFFFEE2E2.toInt()
                "CAUTION" -> 0xFFFEF3C7.toInt()
                "PROMO" -> 0xFFDBEAFE.toInt()
                else -> 0xFFD1FAE5.toInt()
            },
            dp(16),
        )
        val reasonsText = event.reasons.joinToString(", ")
            .ifBlank { getString(R.string.alert_no_reasons) }
        val scoreText = String.format(Locale.US, "%.3f", event.score)
        val safeSnippet = SensitiveTextRedactor.redact(event.snippet)
            .ifBlank { getString(R.string.alert_empty_snippet) }
        alertLabelTextView.text = event.label
        alertScoreTextView.text = getString(R.string.alert_score_format, scoreText)
        alertReasonsTextView.text = getString(R.string.alert_reasons_format, reasonsText)
        alertSnippetTextView.text = getString(R.string.alert_snippet_format, safeSnippet)
        alertLatencyTextView.text = getString(R.string.alert_latency_format, event.latencyMs)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }
        val permissionState = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        )
        if (permissionState != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_POST_NOTIFICATIONS,
            )
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerCompatReceiver(receiver: BroadcastReceiver, filter: IntentFilter) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }

    private fun unregisterCompatReceiver(receiver: BroadcastReceiver) {
        try {
            unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            return
        }
    }

    private fun addTrustedContact() {
        val number = trustedContactInput.text.toString().trim()
        if (number.isBlank()) return
        TrustedContactsManager.addTrustedNumber(this, number)
        trustedContactInput.setText("")
        updateTrustedStatus()
    }

    private fun updateTrustedStatus() {
        if (!::trustedStatusTextView.isInitialized) return
        val count = TrustedContactsManager.getTrustedNumbers(this).size
        trustedStatusTextView.text = "Trusted numbers saved: $count"
    }

    private fun exportIncidentSummary() {
        val alert = latestAlert ?: return
        val path = ScamAuditExporter.exportReport(
            context = this,
            callId = alert.callId,
            riskLabel = alert.label,
            score = alert.score,
            reasons = alert.reasons,
            transcript = alert.snippet,
        )
        if (path.isNotBlank()) {
            Toast.makeText(this, "Exported summary to internal storage", Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        private const val PREFS_NAME = "callguard_client"
        private const val KEY_FORWARDING_STATE = "forwarding_state"
        private const val REQUEST_POST_NOTIFICATIONS = 4101
        private const val DEFAULT_EMULATOR_URL = "ws://10.0.2.2:8000"
        private const val DEFAULT_USB_URL = "ws://127.0.0.1:8000"
        private const val DEFAULT_CALL_ID = "demo-call"
    }
}
