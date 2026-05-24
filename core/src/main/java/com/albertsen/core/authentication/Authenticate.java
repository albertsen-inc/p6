package com.albertsen.core.authentication;

import static com.albertsen.core.utilFunctions.State.ACCEPT;
import static com.albertsen.core.utilFunctions.State.Pending;

import com.albertsen.core.utilFunctions.ConnectionStateHandler;
import com.albertsen.core.utilFunctions.Logging;

import javax.crypto.KeyAgreement;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

public class Authenticate {
    private KeyPair KeyPair;
    private final ConnectionStateHandler stateHandler;

    public interface FingerprintCallback {

        boolean onFingerprintReceived(String fingerprint);
    }

    private FingerprintCallback callback;

    public Authenticate(ConnectionStateHandler stateHandler) {
        this.stateHandler = stateHandler;
    }

    // Default constructor for cases where state handler isn't provided (e.g. old tests)
    // but we should aim to use the one with stateHandler
    public Authenticate() {
        this.stateHandler = null;
    }

    public byte[] generateKey() throws Exception {
        Logging.log("Authenticate.generateKey: generating EC key pair", Logging.LogLevel.info);
        KeyPairGenerator Kpg = KeyPairGenerator.getInstance("EC");

        ECGenParameterSpec ECSpec = new ECGenParameterSpec("secp256r1");

        Kpg.initialize(ECSpec);

        KeyPair = Kpg.generateKeyPair();


        byte[] PublicKeyEncoded = KeyPair.getPublic().getEncoded();

        MessageDigest sha = MessageDigest.getInstance("SHA-256");

        byte[] fingerprint = sha.digest(PublicKeyEncoded);

        StringBuilder sb = new StringBuilder();

        for (byte b : fingerprint) {
            sb.append(String.format("%02X", b));
        }

        Logging.log("Authenticate.generateKey: fingerprint: " + sb.toString(), Logging.LogLevel.info);

        return PublicKeyEncoded;
    }

    public String recivedKeysFingerprint(byte[] peerKey) throws NoSuchAlgorithmException {
        MessageDigest sha =
                MessageDigest.getInstance("SHA-256");

        byte[] hash = sha.digest(peerKey);

        StringBuilder sb = new StringBuilder();

        for (byte b : hash) {
            sb.append(String.format("%02X", b));
        }

        Logging.log("Authenticate.recivedKeysFingerprint: fingerprint from other: " + sb.toString(), Logging.LogLevel.info);

        return sb.toString();
    }


    public PublicKey reciveKey(byte[] PublicKeyEncoded) throws Exception{

        KeyFactory aliceKeyFactory = KeyFactory.getInstance("EC");

        X509EncodedKeySpec KeySpec =
                new X509EncodedKeySpec(PublicKeyEncoded);

        PublicKey publicKey =
                aliceKeyFactory.generatePublic(KeySpec);

        return publicKey;
    }


    public boolean checkFingerprint(byte[] peerPublicKeyEncoded) throws Exception {
        if (stateHandler == null) {
            Logging.log("Authenticate.checkFingerprint: No stateHandler provided, failing fingerprint check", Logging.LogLevel.error);
            return false;
        }

        MessageDigest sha = MessageDigest.getInstance("SHA-256");

        byte[] ownPublicKeyEncoded = KeyPair.getPublic().getEncoded();
        byte[] ownHash = sha.digest(ownPublicKeyEncoded);
        String ownFingerprint = formatFingerprint(ownHash);

        byte[] peerHash = sha.digest(peerPublicKeyEncoded);
        String peerFingerprint = formatFingerprint(peerHash);

        String displayString = "Mine: " + ownFingerprint + "\nPeer: " + peerFingerprint;
        stateHandler.setFingerprint(displayString);

        Logging.log("Authenticate.checkFingerprint: Waiting for user to verify fingerprints:\n" + displayString, Logging.LogLevel.info);

        stateHandler.notifyVerificationRequired(displayString);

        synchronized (stateHandler.popupLock) {
            stateHandler.setPopupState(Pending);
            while (stateHandler.getPopupState() == Pending) {
                try {
                    stateHandler.popupLock.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    Logging.log("Authenticate.checkFingerprint: Interrupted while waiting for user input", Logging.LogLevel.error);
                    return false;
                }
            }

            if (stateHandler.getPopupState() == ACCEPT) {
                Logging.log("Authenticate.checkFingerprint: User accepted connection", Logging.LogLevel.info);
                return true;
            } else {
                Logging.log("Authenticate.checkFingerprint: User denied connection", Logging.LogLevel.error);
                return false;
            }
        }
    }

    private String formatFingerprint(byte[] hash) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < hash.length; i++) {
            sb.append(String.format("%02X", hash[i]));
            if (i < hash.length - 1 && i % 2 == 1) sb.append(":");
        }
        return sb.toString();
    }


    public byte[] generateSharedSecret(PublicKey publicKey)throws Exception{
        Logging.log("Authenticate.generateSharedSecret: generating shared secret (ECDH)", Logging.LogLevel.info);
        KeyAgreement KeyAgree =
                KeyAgreement.getInstance("ECDH");

        KeyAgree.init(KeyPair.getPrivate());

        KeyAgree.doPhase(publicKey, true);

        byte[] SharedSecret = KeyAgree.generateSecret();

        return SharedSecret;
    }


    public SecretKey makeAESKey(byte[] Secret) throws Exception{
        MessageDigest sha256 =
                MessageDigest.getInstance("SHA-256");

        byte[] hashedSecret =
                sha256.digest(Secret);

        // AES-256
        byte[] aesKeyBytes =
                Arrays.copyOf(hashedSecret, 32);

        SecretKey aesKey =
                new SecretKeySpec(aesKeyBytes, "AES");


        Logging.log("Authenticate.makeAESKey: AES key generated successfully (256 bits)", Logging.LogLevel.info);

        return aesKey;

    }
}
