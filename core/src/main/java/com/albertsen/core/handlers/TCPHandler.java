package com.albertsen.core.handlers;

import static com.albertsen.core.utilFunctions.TCP.acceptClient;
import static com.albertsen.core.utilFunctions.TCP.closeClient;
import static com.albertsen.core.utilFunctions.TCP.closeServer;
import static com.albertsen.core.utilFunctions.TCP.connectAsClient;
import static com.albertsen.core.utilFunctions.TCP.findIP;
import static com.albertsen.core.utilFunctions.TCP.receiveBytes;
import static com.albertsen.core.utilFunctions.TCP.sendBytes;
import static com.albertsen.core.utilFunctions.TCP.startServer;

import com.albertsen.core.authentication.Authenticate;
import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Peer;
import com.albertsen.core.utilFunctions.ConnectionStateHandler;
import com.albertsen.core.utilFunctions.Logging;

import java.net.ServerSocket;
import java.net.Socket;
import java.security.PublicKey;
import java.util.Arrays;

import javax.crypto.SecretKey;

public class TCPHandler {

    private final int port;

    private ServerSocket server;
    private boolean running = false;

    private final PeerHandler peerHandler;
    private final ConnectionStore connectionStore;
    private final ConnectionStateHandler stateHandler;

    public TCPHandler(PeerHandler peerHandler, ConnectionStore connectionStore, ConnectionStateHandler stateHandler, int port) {
        this.connectionStore = connectionStore;
        this.peerHandler = peerHandler;
        this.stateHandler = stateHandler;
        this.port = port;
        Logging.log("TCPHandler initialized on port: " + port, Logging.LogLevel.info);
    }

    public synchronized void startTCPServer() {
        Logging.log("TCPHandler.startTCPServer called on port: " + port, Logging.LogLevel.info);
        try {
            server = startServer(port);
            if (server == null) {
                Logging.log("Failed to start TCP server on port: " + port, Logging.LogLevel.error);
                return;
            }
            server.setReceiveBufferSize(131072);
            running = true;
            Thread listenerThread = new Thread(this::listener);
            listenerThread.start();
            Logging.log("TCP Server listening on port " + port, Logging.LogLevel.info);
        } catch (Exception e) {
            Logging.log("Exception in startTCPServer: " + e.getMessage(), Logging.LogLevel.error);
            e.printStackTrace();
        }
    }

    public synchronized void stopTCPServer() {
        Logging.log("TCPHandler.stopTCPServer called for port: " + port, Logging.LogLevel.info);
        running = false;

        try {

            if (server != null) {

                server.close();
                server = null;

            }

            Logging.log("TCP Server on port " + port + " stopped", Logging.LogLevel.info);

        } catch (Exception e) {
            Logging.log("Exception in stopTCPServer: " + e.getMessage(), Logging.LogLevel.error);
            e.printStackTrace();

        }
    }

    private void listener() {
        Logging.log("TCP listener thread started for port: " + port, Logging.LogLevel.info);
        while (running) {
            try {
                int bufferSize = 131072;
                Socket client = server.accept();
                client.setSendBufferSize(bufferSize);
                Logging.log("TCP listener on port " + port + " accepted connection from " + findIP(client), Logging.LogLevel.info);
                Thread clientThread = new Thread(() -> authenticationProtocolFromServer(client));
                clientThread.setDaemon(true);
                clientThread.start();
            } catch (Exception e) {
                if (running) {
                    Logging.log("Exception in TCP listener on port " + port + ": " + e.getMessage(), Logging.LogLevel.error);
                    e.printStackTrace();
                }
            }
        }
        Logging.log("TCP listener thread on port " + port + " stopped", Logging.LogLevel.info);
    }

    public void joinTCPServer(Peer peer) {
        Logging.log("TCPHandler.joinTCPServer called for peer: " + (peer != null ? peer.getName() : "null") + " at " + (peer != null ? peer.getAddress() : "null") + ":" + (peer != null ? peer.getPort() : "null"), Logging.LogLevel.info);
        Thread joinThread = new Thread(() -> {

            try {

                Socket socket =
                        connectAsClient(peer.getAddress(), peer.getPort());

                if (socket == null) {

                    Logging.log("Connection to " + peer.getAddress() + ":" + peer.getPort() + " failed", Logging.LogLevel.error);

                    return;
                }

                authenticationProtocolFromClient(socket);

            } catch (Exception e) {
                Logging.log("Exception in joinTCPServer thread: " + e.getMessage(), Logging.LogLevel.error);
                e.printStackTrace();

            }

        });

        joinThread.start();
    }


    public void authenticationProtocolFromServer(Socket socket) {
        String remoteIP = findIP(socket);
        Logging.log("Starting authentication protocol (server-side) on port " + port + " for " + remoteIP, Logging.LogLevel.info);
        try {

            Authenticate authenticate = new Authenticate(stateHandler);

            byte[] generatedKey = authenticate.generateKey();

            sendBytes(socket, generatedKey);

            byte[] peerKey =
                    receiveBytes(socket);

            authenticate.recivedKeysFingerprint(peerKey);

            if (!authenticate.checkFingerprint(peerKey)) {

                Logging.log("Fingerprint check failed (Server side) on port " + port + " for " + remoteIP, Logging.LogLevel.error);
                sendBytes(socket, new byte[]{0}); // Send failure
                closeClient(socket);
                return;
            }
            
            Logging.log("Fingerprint check passed (Server side), sending success byte", Logging.LogLevel.info);
            sendBytes(socket, new byte[]{1}); // Send success

            Logging.log("Waiting for client confirmation byte", Logging.LogLevel.info);
            byte[] clientResponse = receiveBytes(socket);
            if (clientResponse[0] != 1) {
                Logging.log("Client denied connection or error occurred", Logging.LogLevel.error);
                closeClient(socket);
                return;
            }

            PublicKey publicKey = authenticate.reciveKey(peerKey);

            byte[] secret = authenticate.generateSharedSecret(publicKey);

            SecretKey aesKey = authenticate.makeAESKey(secret);


            connectionStore.addConnection(
                    new Connection(
                            peerHandler.getPeer(remoteIP),
                            aesKey,
                            socket
                    )
            );

            Logging.log("Authenticated client: " + remoteIP + " on server port " + port, Logging.LogLevel.info);
        } catch (Exception e) {

            Logging.log("failed in authenticationProtocolFromServer on port " + port + ": " + e.getMessage(), Logging.LogLevel.error);
            e.printStackTrace();

            closeClient(socket);
        }
    }


    public void authenticationProtocolFromClient(Socket socket) {
        String remoteIP = findIP(socket);
        Logging.log("Starting authentication protocol (client-side) from port " + port + " to " + remoteIP, Logging.LogLevel.info);
        try {

            Authenticate authenticate = new Authenticate(stateHandler);


            byte[] generatedKey = authenticate.generateKey();


            byte[] peerKey = receiveBytes(socket);

            sendBytes(socket, generatedKey);


            authenticate.recivedKeysFingerprint(peerKey);

            if (!authenticate.checkFingerprint(peerKey)) {

                Logging.log("Fingerprint check failed (Client side) at " + remoteIP + " (client port " + port + ")", Logging.LogLevel.error);
                sendBytes(socket, new byte[]{0}); // Send failure
                closeClient(socket);
                return;
            }
            
            Logging.log("Fingerprint check passed (Client side), waiting for server status byte", Logging.LogLevel.info);
            byte[] serverResponse = receiveBytes(socket);
            if (serverResponse[0] != 1) {
                Logging.log("Server denied connection or error occurred", Logging.LogLevel.error);
                closeClient(socket);
                return;
            }

            Logging.log("Server status OK, sending client confirmation byte", Logging.LogLevel.info);
            sendBytes(socket, new byte[]{1}); // Send success

            PublicKey publicKey = authenticate.reciveKey(peerKey);


            byte[] secret =
                    authenticate.generateSharedSecret(publicKey);

            SecretKey aesKey =
                    authenticate.makeAESKey(secret);


            connectionStore.addConnection(
                    new Connection(
                            peerHandler.getPeer(remoteIP),
                            aesKey,
                            socket
                    )
            );

            Logging.log("Connected and authenticated with server at " + remoteIP + " (client port " + port + ")", Logging.LogLevel.info);

        } catch (Exception e) {
            Logging.log("Exception in authenticationProtocolFromClient on port " + port + ": " + e.getMessage(), Logging.LogLevel.error);
            e.printStackTrace();

            closeClient(socket);
        }
    }
}
