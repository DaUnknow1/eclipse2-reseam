package io.github.somilkhan.instaeclipse2.mods.alerts;

/** Pure logic of the call settings (unit tested). */
public final class CallRules {
    private CallRules() {}

    /** Instagram 457 incoming-call notification channel and RtcCallActivity incoming action. */
    public static final String CALL_CHANNEL = "ig_direct_video_chat";
    public static final String INCOMING_ACTION = "rtc_call_activity_intent_action_incoming_call";

    /**
     * An incoming-call (ringing) notification: Instagram's call channel or the "call" category, and
     * a full-screen intent or an answer intent. Ongoing-call notifications have neither and are kept.
     */
    public static boolean isIncomingCall(String channelId, String category, boolean hasFullScreen, boolean hasAnswer) {
        boolean callish = CALL_CHANNEL.equals(channelId) || "call".equals(category);
        return callish && (hasFullScreen || hasAnswer);
    }

    /** An activity start that opens the incoming-call screen. */
    public static boolean isIncomingCallScreen(String className, String action) {
        return INCOMING_ACTION.equals(action) && className != null && className.endsWith("RtcCallActivity");
    }
}
