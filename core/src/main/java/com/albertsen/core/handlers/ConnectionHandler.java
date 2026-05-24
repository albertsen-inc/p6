package com.albertsen.core.handlers;

import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Peer;

import com.albertsen.core.utilFunctions.ConnectionStateHandler;
import com.albertsen.core.utilFunctions.Logging;

import java.io.IOException;

import java.util.ArrayList;

public class ConnectionHandler {

    private final PeerHandler peerHandler;
    private final ConnectionStore connectionStore;
    private final ConnectionStateHandler stateHandler;

    private boolean serverStarted = false;

    private final TCPHandler tcpHandler;
    private final int port;

    public ConnectionHandler(){
        this(10000);
    }

    public ConnectionHandler(int port) {
        this.port = port;
        Logging.log("ConnectionHandler initialized on port: " + port, Logging.LogLevel.info);
        peerHandler = new PeerHandler();
        connectionStore = new ConnectionStore();
        stateHandler = new ConnectionStateHandler();
        tcpHandler = new TCPHandler(peerHandler, connectionStore, stateHandler, port);
    }

    public void peerinit(String userName, PeerHandler.InitCallback callback){
        Logging.log("peerinit called for user: " + userName, Logging.LogLevel.info);
        peerHandler.init(userName, callback);
    }

    public void setAuthenticationListener(ConnectionStateHandler.AuthenticationListener listener) {
        Logging.log("ConnectionHandler: setting authentication listener", Logging.LogLevel.info);
        stateHandler.setAuthenticationListener(listener);
    }

    public ArrayList<Peer> getPeers(){
        return peerHandler.getPeers();
    }

    public void addPeer(Peer peer) {
        Logging.log("ConnectionHandler: adding peer manually: " + (peer != null ? peer.getName() : "null"), Logging.LogLevel.info);
        peerHandler.addPeer(peer);
    }

    public void broadCastMsg(){
        Logging.log("broadCastMsg called", Logging.LogLevel.info);
        try {
            peerHandler.broadcastMsg();
        } catch (IOException e) {
            Logging.log("broadcast msg failed in connectionhandler", Logging.LogLevel.error);
            throw new RuntimeException(e);
        }
    }

    public void startListnerForBroadcast(){
        Logging.log("startListnerForBroadcast called", Logging.LogLevel.info);
        try {
            peerHandler.startListner();
        } catch (IOException e) {
            Logging.log("startListnerForBroadcast failed in connectionhandler", Logging.LogLevel.error);
            throw new RuntimeException(e);
        }
    }

    public Connection getConnection(Peer peer){
        return connectionStore.getConnection(peer);
    }

    public synchronized void startTcpServer() {
        Logging.log("startTcpServer called on port " + port, Logging.LogLevel.info);
        if (serverStarted) {
            Logging.log("Server already running on port " + port + " - ignoring start", Logging.LogLevel.info);
            return;
        }

        serverStarted = true;

        tcpHandler.startTCPServer();
    }

    public synchronized void stopTcpServer() {
        Logging.log("stopTcpServer called on port " + port, Logging.LogLevel.info);
        tcpHandler.stopTCPServer();

        serverStarted = false;
    }

    public void joinTcpServer(Peer peer){
        Logging.log("joinTcpServer called for peer: " + (peer != null ? peer.getName() : "null"), Logging.LogLevel.info);
        try{
            tcpHandler.joinTCPServer(peer);
        } catch (Exception e) {
            Logging.log("Failed to join TCP server: " + e.getMessage(), Logging.LogLevel.error);
            throw new RuntimeException(e);
        }
    }

    public ConnectionStateHandler getStateHandler() {
        return stateHandler;
    }

}
