package com.albertsen.core.utilFunctions;

import java.util.concurrent.atomic.AtomicBoolean;

public class ConnectionStateHandler {

    public interface AuthenticationListener {
        void onVerificationRequired(String fingerprints);
    }

    private AuthenticationListener listener;
    private State popupState = State.Pending;
    private String fingerprint;

    public final AtomicBoolean connectionOnGoing = new AtomicBoolean(false);

    public boolean closeListner = false;

    public final Object popupLock = new Object();

    public void setAuthenticationListener(AuthenticationListener authListener) {
        Logging.log("ConnectionStateHandler: setting authentication listener", Logging.LogLevel.info);
        this.listener = authListener;
    }

    public void notifyVerificationRequired(String fingerprints) {
        Logging.log("ConnectionStateHandler: notifying verification required: " + fingerprints, Logging.LogLevel.info);
        if (listener != null) {
            listener.onVerificationRequired(fingerprints);
        } else {
            Logging.log("ConnectionStateHandler: No listener set, cannot notify verification", Logging.LogLevel.warn);
        }
    }

    public void resolvePopup(State state) {
        Logging.log("ConnectionStateHandler: resolving popup with state: " + state, Logging.LogLevel.info);
        synchronized (popupLock) {
            popupState = state;
            popupLock.notifyAll();
        }
    }

    public State getPopupState() {
        return popupState;
    }

    public void setPopupState(State popupState) {
        Logging.log("ConnectionStateHandler: setting popup state to: " + popupState, Logging.LogLevel.info);
        this.popupState = popupState;
    }


    public String getFingerprint() {
        return fingerprint;
    }

    public void setFingerprint(String fingerprint) {
        this.fingerprint = fingerprint;
    }
}
