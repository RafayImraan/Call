package com.callguardai.client

import org.json.JSONArray
import org.json.JSONObject

enum class ForwardingState {
    ENABLED,
    DISABLED,
    UNKNOWN
}

data class AlertEvent(
    val callId: String,
    val seq: Int,
    val mode: String,
    val label: String,
    val tier: String,
    val score: Double,
    val reasons: List<String>,
    val snippet: String,
    val cooldownBypass: Boolean,
    val vibrate: Boolean,
    val sttDegraded: Boolean,
    val latencyMs: Int
) {
    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("call_id", callId)
        json.put("seq", seq)
        json.put("mode", mode)
        json.put("label", label)
        json.put("tier", tier)
        json.put("score", score)
        val reasonsArray = JSONArray()
        reasons.forEach { reason -> reasonsArray.put(reason) }
        json.put("reasons", reasonsArray)
        json.put("snippet", snippet)
        json.put("cooldown_bypass", cooldownBypass)
        json.put("vibrate", vibrate)
        json.put("stt_degraded", sttDegraded)
        json.put("latency_ms", latencyMs)
        return json
    }
}

object AlertParser {
    private val requiredFields = listOf(
        "call_id",
        "seq",
        "mode",
        "label",
        "tier",
        "score",
        "reasons",
        "snippet",
        "cooldown_bypass",
        "vibrate",
        "stt_degraded",
        "latency_ms"
    )

    fun fromJson(raw: String): AlertEvent? {
        return try {
            val json = JSONObject(raw)
            if (requiredFields.any { field -> !json.has(field) }) {
                return null
            }
            val reasonsArray = json.optJSONArray("reasons")
            val reasons = List(reasonsArray?.length() ?: 0) { index ->
                reasonsArray?.optString(index).orEmpty()
            }
            AlertEvent(
                callId = json.optString("call_id"),
                seq = json.optInt("seq"),
                mode = json.optString("mode"),
                label = json.optString("label"),
                tier = json.optString("tier"),
                score = json.optDouble("score", 0.0),
                reasons = reasons,
                snippet = json.optString("snippet"),
                cooldownBypass = json.optBoolean("cooldown_bypass", false),
                vibrate = json.optBoolean("vibrate", false),
                sttDegraded = json.optBoolean("stt_degraded", false),
                latencyMs = json.optInt("latency_ms")
            )
        } catch (exception: Exception) {
            null
        }
    }
}

object ForwardingStatusHelper {
    const val CHECK_UNCONDITIONAL_USSD = "*#21#"
    const val CHECK_NO_ANSWER_USSD = "*#61#"
    const val CHECK_UNREACHABLE_USSD = "*#62#"
    const val CHECK_BUSY_USSD = "*#67#"

    fun badgeText(state: ForwardingState): String {
        return when (state) {
            ForwardingState.ENABLED -> "ON"
            ForwardingState.DISABLED -> "OFF"
            ForwardingState.UNKNOWN -> "UNKNOWN"
        }
    }

    fun descriptionFor(state: ForwardingState): String {
        return when (state) {
            ForwardingState.ENABLED ->
                "Forwarding is marked ON. Keep unconditional forwarding to your CallGuard number active through your carrier."
            ForwardingState.DISABLED ->
                "Forwarding is marked OFF. Enable unconditional forwarding through your carrier or phone settings, then mark it ON."
            ForwardingState.UNKNOWN ->
                "Forwarding status is not confirmed. Manually dial *#21# to check unconditional forwarding, then mark the result."
        }
    }

    fun nextAfterToggle(state: ForwardingState): ForwardingState {
        return if (state == ForwardingState.ENABLED) {
            ForwardingState.DISABLED
        } else {
            ForwardingState.ENABLED
        }
    }

    fun manualCheckCodes(): List<String> {
        return listOf(
            CHECK_UNCONDITIONAL_USSD,
            CHECK_NO_ANSWER_USSD,
            CHECK_UNREACHABLE_USSD,
            CHECK_BUSY_USSD
        )
    }
}
