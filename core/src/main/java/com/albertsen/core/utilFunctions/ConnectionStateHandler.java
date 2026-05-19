package com.albertsen.core.utilFunctions;

import java.util.concurrent.atomic.AtomicBoolean;

public class ConnectionStateHandler {

    public interface AuthenticationListener {
        void onVerificationRequired(String fingerprints);
    }

    private static AuthenticationListener listener;
    private static State popupState = State.Pending;
    private static String fingerprint;

    public static AtomicBoolean connectionOnGoing = new AtomicBoolean(false);

    public static boolean closeListner = false;

    public static final Object popupLock = new Object();

    public static void setAuthenticationListener(AuthenticationListener authListener) {
        listener = authListener;
    }

    public static void notifyVerificationRequired(String fingerprints) {
        if (listener != null) {
            listener.onVerificationRequired(fingerprints);
        }
    }

    public static void resolvePopup(State state) {
        synchronized (popupLock) {
            popupState = state;
            popupLock.notifyAll();
        }
    }

    public static State getPopupState() {
        return popupState;
    }

    public static void setPopupState(State popupState) {
        ConnectionStateHandler.popupState = popupState;
    }


    public static String getFingerprint() {
        return fingerprint;
    }

    public static void setFingerprint(String fingerprint) {
        ConnectionStateHandler.fingerprint = fingerprint;
    }
}
