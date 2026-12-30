package com.callguardai.client

enum class GuardState {
    DISARMED,
    ARMED_CALM,
    ARMED_DEGRADED,
    RINGING,
    ACTIVE_NOSPEAKER,
    ACTIVE_CAPTURING,
    ACTIVE_USER_SIDE,
    ENDED,
}

object CallGuardStateMachine {
    @Volatile
    var currentState: GuardState = GuardState.DISARMED

    fun transitionTo(newState: GuardState): GuardState {
        currentState = newState
        return currentState
    }
}
