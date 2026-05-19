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

    public interface FingerprintCallback {

        boolean onFingerprintReceived(String fingerprint);
    }

    private FingerprintCallback callback;

    public Authenticate() {
        //this.callback = callback;
    }
    public byte[] generateKey() throws Exception {

        KeyPairGenerator Kpg = KeyPairGenerator.getInstance("EC");

        // Recommended secure curve
        ECGenParameterSpec ECSpec = new ECGenParameterSpec("secp256r1");

        Kpg.initialize(ECSpec);

        KeyPair = Kpg.generateKeyPair();


        byte[] PublicKeyEncoded =
                KeyPair.getPublic().getEncoded();

        MessageDigest sha =
                MessageDigest.getInstance("SHA-256");

        byte[] fingerprint =
                sha.digest(PublicKeyEncoded);

        StringBuilder sb = new StringBuilder();

        for (byte b : fingerprint) {
            sb.append(String.format("%02X", b));
        }

        System.out.println(
                "fingerprint: " + sb
        );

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

        System.out.println(
                "fingerprint from other: " + sb
        );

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


    public boolean checkFingerprint(byte[] publicKeyEncoded) throws Exception {

        MessageDigest sha =
                MessageDigest.getInstance("SHA-256");

        byte[] receivedFingerprint =
                sha.digest(publicKeyEncoded);

        // convert fingerprint to readable hex
        StringBuilder sb = new StringBuilder();

        for (byte b : receivedFingerprint) {
            sb.append(String.format("%02X:", b));
        }

        String fingerprint = sb.toString();

        // remove last :
        if (fingerprint.endsWith(":")) {
            fingerprint = fingerprint.substring(0, fingerprint.length() - 1);
        }

        Logging.log("we end it here", Logging.LogLevel.info);
        return false;
        // send to frontend callback
        //return callback.onFingerprintReceived(fingerprint);
    }


    public byte[] generateSharedSecret(PublicKey publicKey)throws Exception{
        KeyAgreement KeyAgree =
                KeyAgreement.getInstance("ECDH");

        KeyAgree.init(KeyPair.getPrivate());

        KeyAgree.doPhase(publicKey, true);

        byte[] SharedSecret =
                KeyAgree.generateSecret();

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


        System.out.println("AES key generated successfully!");
        System.out.println(
                "AES key length: " +
                        (aesKey.getEncoded().length * 8) +
                        " bits"
        );

        return aesKey;

    }
}