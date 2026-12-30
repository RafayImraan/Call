package com.callguardai.client

data class LocalRiskAssessment(
    val label: String,
    val tier: String,
    val score: Double,
    val reasons: List<String>,
    val cooldownBypass: Boolean = false,
    val isUncertain: Boolean = false,
)

/**
 * On-device rule matcher shared by LiveGuardService and NotificationGuardService.
 * Features Multi-Signal Correlation & Anti-False Positive Coercion Verification
 * across English, Roman Urdu, and Urdu script.
 */
object LocalRiskDetector {
    private val tier1Categories: Map<String, List<String>> = mapOf(
        "otp" to listOf(
            "otp",
            "oh tee pee",
            "o t p",
            "one time password",
            "6 digit code",
            "4 digit code",
            "verification code",
            "code btao",
            "code batao",
            "code batain",
            "share the code",
            "tell me the code",
            "او ٹی پی",
            "کوڈ بتائیں",
            "کوڈ بتاؤ",
            "تصدیقی کوڈ",
        ),
        "credentials" to listOf(
            "cvv",
            "atm pin",
            "mpin",
            "secret code",
            "passcode",
            "password",
            "پاس ورڈ",
            "خفیہ کوڈ",
            "پن کوڈ",
        ),
        "remote_access" to listOf(
            "anydesk",
            "any desk",
            "teamviewer",
            "team viewer",
            "rustdesk",
            "screen share",
            "remote access",
            "اسکرین شیئر",
        ),
        "identity_banking" to listOf(
            "cnic",
            "shanakhti card",
            "iban",
            "account number",
            "card number",
            "شناختی کارڈ",
            "اکاؤنٹ نمبر",
            "کارڈ نمبر",
        ),
        "reversal_refund" to listOf(
            "refund link",
            "reverse transaction",
            "galti se paise",
            "wapas bhej",
            "paise wapas",
            "غلطی سے پیسے",
            "پیسے واپس",
        ),
        "extortion_threat" to listOf(
            "blackmail",
            "video leak",
            "photos leak",
            "photo leak",
            "pic leak",
            "pics leak",
            "gallery leak",
            "jaan se maar",
            "jaan se mar",
            "goli maar",
            "goli mar",
            "kidnap",
            "agwa",
            "aghwa",
            "ransom",
            "taawan",
            "fidiya",
            "dhamki",
            "mar dunga",
            "maar dunga",
            "qatal",
            "contacts ko bhej",
            "family ko call",
            "badnaam kar",
            "بلیک میل",
            "جان سے مار",
            "اغوا",
            "تاوان",
            "فدیہ",
            "دھمکی",
            "قتل",
            "ویڈیو لیک",
        ),
        "fake_legal_intimidation" to listOf(
            "arrest warrant",
            "warrant jaari",
            "warrant jari",
            "cyber crime",
            "court notice",
            "jail bhej",
            "giraftar",
            "fir darj",
            "parcel seized",
            "customs seized",
            "drugs parcel",
            "money laundering",
            "cnic misused",
            "گرفتار",
            "وارنٹ",
            "ایف آئی آر",
            "سائبر کرائم",
        ),
        "emergency_ransom" to listOf(
            "accident ho gaya",
            "hospital mein",
            "emergency paise",
            "turant paise bhejo",
            "paise abhi bhejo",
            "ابھی پیسے بھیجو",
            "ہسپتال میں",
            "حادثہ ہو گیا",
        ),
        "impersonation_fee" to listOf(
            "processing fee",
            "registration fee",
            "advance payment",
            "token money",
            "double your money",
            "paisa double",
            "guaranteed profit",
            "jeeto pakistan",
            "benazir income",
            "bisp",
            "ehsaas program",
            "پیسے ڈبل",
            "پروسیسنگ فیس",
        ),
    )

    private val authorityPhrases = listOf(
        "bank",
        "state bank",
        "sbp",
        "fia",
        "pta",
        "nadra",
        "easypaisa",
        "jazzcash",
        "hbl",
        "ubl",
        "meezan",
        "fbr",
        "police",
        "thana",
        "اسٹیٹ بینک",
        "پولیس",
        "بینک",
        "نادرا",
        "ایزی پیسہ",
        "جاز کیش",
    )

    private val urgencyPhrases = listOf(
        "account block",
        "account freeze",
        "sim block",
        "verify your account",
        "urgent",
        "immediately",
        "abhi",
        "foran",
        "fauran",
        "harass",
        "arrest",
        "legal action",
        "اکاؤنٹ بلاک",
        "سم بلاک",
        "فوراً",
        "ابھی",
    )

    private val promoPhrases = listOf(
        "offer",
        "discount",
        "package",
        "bundle",
        "loan",
        "credit card",
        "subscribe",
        "promotion",
        "lucky draw",
        "prize",
        "lottery",
    )

    private val defensivePhrases = listOf(
        "mat batao",
        "mat do",
        "nahi dena",
        "nahi batana",
        "kabhi mat",
        "share mat",
        "never share",
        "do not share",
        "mat share",
    )

    private val coercionVerbs = listOf(
        "krdo",
        "kar do",
        "kro",
        "batao",
        "bata dein",
        "bata do",
        "do",
        "de do",
        "bhejo",
        "bhej do",
        "parh do",
        "kholo",
        "download karo",
        "share karo",
        "tell",
        "give",
        "share",
        "send",
        "provide",
        "read",
        "open",
        "download",
        "click",
        "bata",
        "bhejiye",
        "دے",
        "بتاؤ",
        "بھیجو",
        "پڑھو",
    )

    fun classify(rawText: String, reasonPrefix: String = "local"): LocalRiskAssessment {
        val lowerText = rawText.lowercase()
        val isDefensive = defensivePhrases.any { phrase -> lowerText.contains(phrase) }
        val hasCoercion = coercionVerbs.any { verb -> containsPhrase(lowerText, verb) }

        val reasons = mutableListOf<String>()
        val matchedTier1 = mutableListOf<String>()
        for ((category, phrases) in tier1Categories) {
            if (phrases.any { phrase -> containsPhrase(lowerText, phrase) }) {
                matchedTier1.add(category)
                reasons.add("$reasonPrefix:$category")
            }
        }
        val hasAuthority = authorityPhrases.any { phrase -> containsPhrase(lowerText, phrase) }
        val hasUrgency = urgencyPhrases.any { phrase -> containsPhrase(lowerText, phrase) }
        val hasLinkHook = lowerText.contains("click") && lowerText.contains("link")
        val hasPromo = promoPhrases.any { phrase -> containsPhrase(lowerText, phrase) }
        if (hasAuthority) {
            reasons.add("$reasonPrefix:authority")
        }
        if (hasUrgency) {
            reasons.add("$reasonPrefix:urgency")
        }
        if (hasLinkHook) {
            reasons.add("$reasonPrefix:link_hook")
        }

        if (isDefensive) {
            return LocalRiskAssessment(
                label = "SAFE",
                tier = "DEFENSIVE",
                score = 0.05,
                reasons = listOf("$reasonPrefix:defensive_negation"),
                isUncertain = false,
            )
        }

        // Anti-False Positive Guard: If matched categories are credential/otp/banking
        // but there is NO coercion verb, NO authority pressure, and NO urgency,
        // down-grade from immediate SCAM to CAUTION to prevent false alarms on casual family mentions.
        val absoluteDangerCategories = setOf("extortion_threat", "remote_access", "fake_legal_intimidation")
        val isAbsoluteDanger = matchedTier1.any { it in absoluteDangerCategories }

        return when {
            matchedTier1.isNotEmpty() -> {
                if (!isAbsoluteDanger && !hasCoercion && !hasAuthority && !hasUrgency) {
                    LocalRiskAssessment("CAUTION", "TIER_2", 0.40, reasons.distinct(), isUncertain = true)
                } else {
                    val tier2Bonus = (if (hasAuthority) 0.02 else 0.0) +
                        (if (hasUrgency) 0.02 else 0.0) +
                        (if (hasLinkHook) 0.04 else 0.0)
                    val score = (0.85 + (0.04 * (matchedTier1.size - 1)) + tier2Bonus).coerceIn(
                        0.0,
                        0.99,
                    )
                    LocalRiskAssessment("SCAM", "TIER_1", score, reasons.distinct())
                }
            }
            hasAuthority && hasUrgency -> {
                LocalRiskAssessment("CAUTION", "TIER_2", 0.55, reasons.distinct())
            }
            hasLinkHook && (hasAuthority || hasUrgency) -> {
                LocalRiskAssessment("CAUTION", "TIER_2", 0.60, reasons.distinct())
            }
            hasAuthority || hasUrgency -> {
                LocalRiskAssessment("CAUTION", "TIER_2", 0.45, reasons.distinct())
            }
            hasPromo -> {
                LocalRiskAssessment("PROMO", "TIER_3", 0.40, listOf("$reasonPrefix:promo"))
            }
            else -> {
                LocalRiskAssessment("NORMAL", "NONE", 0.0, emptyList(), isUncertain = false)
            }
        }
    }

    private fun containsPhrase(lowerText: String, phrase: String): Boolean {
        val isAscii = phrase.all { ch -> ch.code < 128 }
        if (!isAscii) {
            return lowerText.contains(phrase)
        }
        val words = phrase.split(" ").filter { it.isNotBlank() }
        val pattern = "\\b" + words.joinToString("\\s+") { Regex.escape(it) } + "\\b"
        return Regex(pattern).containsMatchIn(lowerText)
    }
}

/**
 * Rolling utterance context + cooldown guard so live partial speech triggers
 * vibration instantly on danger without buzzing repeatedly on the same phrase.
 */
class RollingLiveGuardEvaluator(
    private val cooldownMs: Long = 9000L,
    private val maxWindowUtterances: Int = 3,
) {
    private val recentTexts = ArrayDeque<String>()
    private var lastAlertAtMs: Long = 0L
    private var lastAlertReasons: Set<String> = emptySet()

    @Synchronized
    fun reset() {
        recentTexts.clear()
        lastAlertAtMs = 0L
        lastAlertReasons = emptySet()
    }

    @Synchronized
    fun evaluate(
        utterance: String,
        isFinal: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<LocalRiskAssessment, Boolean> {
        val trimmed = utterance.trim()
        if (trimmed.isBlank()) {
            return LocalRiskAssessment("NORMAL", "NONE", 0.0, emptyList(), isUncertain = true) to false
        }
        val contextText = (recentTexts.toList() + trimmed).joinToString(" ")
        if (isFinal) {
            recentTexts.addLast(trimmed)
            while (recentTexts.size > maxWindowUtterances) {
                recentTexts.removeFirst()
            }
        }
        val assessment = LocalRiskDetector.classify(contextText, reasonPrefix = "live")
        if (assessment.label != "SCAM" && assessment.label != "CAUTION") {
            return assessment to false
        }
        val reasonSet = assessment.reasons.toSet()
        val hasNewThreat = assessment.label == "SCAM" && (reasonSet - lastAlertReasons).isNotEmpty()
        val inCooldown = lastAlertAtMs > 0L && (nowMs - lastAlertAtMs) < cooldownMs
        val shouldVbreviation = when {
            assessment.label == "SCAM" && (!inCooldown || hasNewThreat) -> true
            assessment.label == "CAUTION" && !inCooldown -> true
            else -> false
        }
        val bypass = shouldVbreviation && inCooldown
        if (shouldVbreviation) {
            lastAlertAtMs = nowMs
            lastAlertReasons = reasonSet
        }
        return assessment.copy(cooldownBypass = bypass) to shouldVbreviation
    }
}
