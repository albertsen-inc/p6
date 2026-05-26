package com.albertsen.core.handlers;

import com.albertsen.core.authentication.Authenticate;
import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Peer;
import com.albertsen.core.run.OurMain;
import com.albertsen.core.utilFunctions.ConnectionStateHandler;
import com.albertsen.core.utilFunctions.Logging;
import com.albertsen.core.utilFunctions.State;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import java.security.KeyPair;
import java.security.KeyPairGenerator;

public class AuthenticationTest {

    private ConnectionStateHandler stateHandler;

    @Before
    public void setUp() {
        stateHandler = new ConnectionStateHandler();
    }

    @Test
    public void testAuthenticationAccept() throws Exception {
        Logging.log("Starting testAuthenticationAccept", Logging.LogLevel.info);
        Authenticate authenticate = new Authenticate(stateHandler);
        authenticate.generateKey(); // Initialize KeyPair
        
        // Mock a peer public key
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("EC");
        keyGen.initialize(new java.security.spec.ECGenParameterSpec("secp256r1"));
        KeyPair peerKeyPair = keyGen.generateKeyPair();
        byte[] peerPublicKey = peerKeyPair.getPublic().getEncoded();

        // Simulate user accepting in a background thread
        new Thread(() -> {
            try {
                // Wait a bit to simulate user thinking
                Thread.sleep(500);
                stateHandler.resolvePopup(State.ACCEPT);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        boolean result = authenticate.checkFingerprint(peerPublicKey);
        
        assertTrue("Authentication should be accepted", result);
        Logging.log("testAuthenticationAccept passed", Logging.LogLevel.info);
    }

    @Test
    public void testAuthenticationDeny() throws Exception {
        Logging.log("Starting testAuthenticationDeny", Logging.LogLevel.info);
        Authenticate authenticate = new Authenticate(stateHandler);
        authenticate.generateKey(); // Initialize KeyPair
        
        // Mock a peer public key
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("EC");
        keyGen.initialize(new java.security.spec.ECGenParameterSpec("secp256r1"));
        KeyPair peerKeyPair = keyGen.generateKeyPair();
        byte[] peerPublicKey = peerKeyPair.getPublic().getEncoded();

        // Simulate user denying in a background thread
        new Thread(() -> {
            try {
                Thread.sleep(500);
                stateHandler.resolvePopup(State.DENIED);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        boolean result = authenticate.checkFingerprint(peerPublicKey);
        
        assertFalse("Authentication should be denied", result);
        Logging.log("testAuthenticationDeny passed", Logging.LogLevel.info);
    }

    @Test
    public void testFullConnectionAccept() throws Exception {
        Logging.log("Starting testFullConnectionAccept (Multi-Device Simulation)", Logging.LogLevel.info);
        
        // Setup Server Device (Device A)
        int serverPort = 11000;
        OurMain serverDevice = new OurMain(serverPort);
        serverDevice.peerInit("DeviceA", null);
        serverDevice.startConnectionServer();
        
        // Setup Client Device (Device B)
        int clientPort = 11001;
        OurMain clientDevice = new OurMain(clientPort);
        clientDevice.peerInit("DeviceB", null);
        
        // Simulating Discovery: Server knows about Client, Client knows about Server
        // findIP(socket) will likely return "127.0.0.1" for both in local testing
        Peer clientAsPeer = new Peer("127.0.0.1", "DeviceB", clientPort);
        Peer serverAsPeer = new Peer("127.0.0.1", "DeviceA", serverPort);
        
        serverDevice.addPeer(clientAsPeer);
        clientDevice.addPeer(serverAsPeer);

        // Setup Acceptance for both
        new Thread(() -> {
            try {
                Thread.sleep(1000); // Wait for handshake to reach fingerprint check
                Logging.log("Device A (Server) resolving popup with ACCEPT", Logging.LogLevel.info);
                serverDevice.getConnectionStateHandler().resolvePopup(State.ACCEPT);
            } catch (Exception e) { e.printStackTrace(); }
        }).start();

        new Thread(() -> {
            try {
                Thread.sleep(1000); // Wait for handshake to reach fingerprint check
                Logging.log("Device B (Client) resolving popup with ACCEPT", Logging.LogLevel.info);
                clientDevice.getConnectionStateHandler().resolvePopup(State.ACCEPT);
            } catch (Exception e) { e.printStackTrace(); }
        }).start();

        // Initiate connection from Client to Server
        clientDevice.joinConnection(serverAsPeer);

        // Wait for connection to be established and stored
        Thread.sleep(3000);

        Connection serverConn = serverDevice.getConnection(clientAsPeer);
        Connection clientConn = clientDevice.getConnection(serverAsPeer);

        assertNotNull("Server should have a connection to client", serverConn);
        assertNotNull("Client should have a connection to server", clientConn);
        
        assertTrue("Server socket should be connected", serverConn.getSocket().isConnected());
        assertTrue("Client socket should be connected", clientConn.getSocket().isConnected());

        serverDevice.stopConnectionServer();
        Logging.log("testFullConnectionAccept passed", Logging.LogLevel.info);
    }

    @Test
    public void testFullConnectionDenyByServer() throws Exception {
        Logging.log("Starting testFullConnectionDenyByServer", Logging.LogLevel.info);
        
        int serverPort = 11002;
        OurMain serverDevice = new OurMain(serverPort);
        serverDevice.peerInit("Server", null);
        serverDevice.startConnectionServer();
        
        OurMain clientDevice = new OurMain(11003);
        clientDevice.peerInit("Client", null);
        
        Peer clientAsPeer = new Peer("127.0.0.1", "Client", 11003);
        Peer serverAsPeer = new Peer("127.0.0.1", "Server", serverPort);
        
        serverDevice.addPeer(clientAsPeer);
        clientDevice.addPeer(serverAsPeer);

        // Server Denies
        new Thread(() -> {
            try {
                Thread.sleep(1000);
                Logging.log("Server resolving popup with DENIED", Logging.LogLevel.info);
                serverDevice.getConnectionStateHandler().resolvePopup(State.DENIED);
            } catch (Exception e) { e.printStackTrace(); }
        }).start();

        // Client Accepts (but server denies, so it should fail)
        new Thread(() -> {
            try {
                Thread.sleep(1000);
                Logging.log("Client resolving popup with ACCEPT", Logging.LogLevel.info);
                clientDevice.getConnectionStateHandler().resolvePopup(State.ACCEPT);
            } catch (Exception e) { e.printStackTrace(); }
        }).start();

        clientDevice.joinConnection(serverAsPeer);

        Thread.sleep(3000);

        assertNull("Server should NOT have a connection", serverDevice.getConnection(clientAsPeer));
        assertNull("Client should NOT have a connection", clientDevice.getConnection(serverAsPeer));

        serverDevice.stopConnectionServer();
        Logging.log("testFullConnectionDenyByServer passed", Logging.LogLevel.info);
    }

    @Test
    public void testFullConnectionDenyByClient() throws Exception {
        Logging.log("Starting testFullConnectionDenyByClient", Logging.LogLevel.info);
        
        int serverPort = 11004;
        OurMain serverDevice = new OurMain(serverPort);
        serverDevice.peerInit("Server", null);
        serverDevice.startConnectionServer();
        
        OurMain clientDevice = new OurMain(11005);
        clientDevice.peerInit("Client", null);
        
        Peer clientAsPeer = new Peer("127.0.0.1", "Client", 11005);
        Peer serverAsPeer = new Peer("127.0.0.1", "Server", serverPort);
        
        serverDevice.addPeer(clientAsPeer);
        clientDevice.addPeer(serverAsPeer);

        // Server Accepts
        new Thread(() -> {
            try {
                Thread.sleep(1000);
                Logging.log("Server resolving popup with ACCEPT", Logging.LogLevel.info);
                serverDevice.getConnectionStateHandler().resolvePopup(State.ACCEPT);
            } catch (Exception e) { e.printStackTrace(); }
        }).start();

        // Client Denies
        new Thread(() -> {
            try {
                Thread.sleep(1000);
                Logging.log("Client resolving popup with DENIED", Logging.LogLevel.info);
                clientDevice.getConnectionStateHandler().resolvePopup(State.DENIED);
            } catch (Exception e) { e.printStackTrace(); }
        }).start();

        clientDevice.joinConnection(serverAsPeer);

        Thread.sleep(3000);

        assertNull("Server should NOT have a connection", serverDevice.getConnection(clientAsPeer));
        assertNull("Client should NOT have a connection", clientDevice.getConnection(serverAsPeer));

        serverDevice.stopConnectionServer();
        Logging.log("testFullConnectionDenyByClient passed", Logging.LogLevel.info);
    }
}
