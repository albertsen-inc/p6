package com.albertsen.core.run;

import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Folder;
import com.albertsen.core.dataObjs.Peer;
import com.albertsen.core.handlers.ConnectionHandler;
import com.albertsen.core.handlers.FileHandler;
import com.albertsen.core.handlers.PeerHandler;
import com.albertsen.core.handlers.SendFileHandler;
import com.albertsen.core.utilFunctions.ConnectionStateHandler;
import com.albertsen.core.utilFunctions.Logging;

import java.io.File;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OurMain {

    private final ConnectionHandler connectionHandler;
    private final FileHandler fileHandler;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public OurMain() {
        this(10000);
    }

    public OurMain(int port) {
        Logging.log("OurMain initialized on port: " + port, Logging.LogLevel.info);
        connectionHandler = new ConnectionHandler(port);
        fileHandler = new FileHandler();
    }


    public interface SimpleCallback {
        void onComplete();

        void onError(Exception e);
    }


    public ArrayList<Peer> getPeers() {
        ArrayList<Peer> peers = connectionHandler.getPeers();
        return peers;
    }

    public void addPeer(Peer peer) {
        Logging.log("addPeer called for peer: " + (peer != null ? peer.getName() : "null"), Logging.LogLevel.info);
        connectionHandler.addPeer(peer);
    }

    public Folder getFolder(UUID id) {
        Logging.log("getFolder(UUID) called for id: " + id, Logging.LogLevel.info);
        return fileHandler.getFolder(id);
    }
    public Folder getFolder(){
        Logging.log("getFolder() called", Logging.LogLevel.info);
        return fileHandler.getFolder();
    }

    public ArrayList<Folder> getFolders() {
        ArrayList<Folder> folders = fileHandler.getFolders();
        Logging.log("getFolders called, returning " + folders.size() + " folders", Logging.LogLevel.info);
        return folders;
    }


    public void startConnectionServer() {
        Logging.log("startConnectionServer called", Logging.LogLevel.info);
        executor.execute(() -> {

            try {

                connectionHandler.startTcpServer();


            } catch (Exception e) {
                Logging.log("failed to start tcpserver", Logging.LogLevel.error);
            }
        });
    }

    public Connection getConnection(Peer peer) {
        return connectionHandler.getConnection(peer);
    }

    public void stopConnectionServer() {
        Logging.log("stopConnectionServer called", Logging.LogLevel.info);
        executor.execute(() -> {

            try {

                connectionHandler.stopTcpServer();


            } catch (Exception e) {

                Logging.log("failed to stop tcpserver", Logging.LogLevel.error);
            }
        });
    }

    public void peerInit(String userName,
                         PeerHandler.InitCallback callback) {
        Logging.log("peerInit called for user: " + userName, Logging.LogLevel.info);
        executor.execute(() ->
                connectionHandler.peerinit(userName, callback)
        );
    }

    public void setAuthenticationListener(ConnectionStateHandler.AuthenticationListener listener) {
        Logging.log("setAuthenticationListener called", Logging.LogLevel.info);
        connectionHandler.setAuthenticationListener(listener);
    }


    public void joinConnection(Peer peer) {
        Logging.log("joinConnection called for peer: " + (peer != null ? peer.getName() : "null"), Logging.LogLevel.info);
        executor.execute(() -> {

            try {

                connectionHandler
                        .joinTcpServer(peer);


            } catch (Exception e) {

                Logging.log("failed to start server", Logging.LogLevel.error);
            }
        });
    }

    public void startListningForBroadCast(
    ) {
        Logging.log("startListningForBroadCast called", Logging.LogLevel.info);
        executor.execute(() -> {
            try {
                connectionHandler.startListnerForBroadcast();
            } catch (Exception e) {
                Logging.log("failed to start broadcastListner", Logging.LogLevel.error);
            }
        });
    }

    public void sendBroadcast() {
        Logging.log("sendBroadcast called", Logging.LogLevel.info);
        executor.execute(() -> {

            try {

                connectionHandler.broadCastMsg();


            } catch (Exception e) {

                Logging.log("failed to send Broadcast", Logging.LogLevel.error);
            }
        });
    }

    public void addFolder(Folder folder) {
        Logging.log("addFolder called for folder: " + (folder != null ? folder.getName() : "null"), Logging.LogLevel.info);
        executor.execute(() -> {

            try {

                fileHandler.addFolder(folder);


            } catch (Exception e) {

                Logging.log("failed to add folder", Logging.LogLevel.error);
            }
        });
    }

    public void sendFiles(Folder folder, Connection connection, String root) {
        Logging.log("sendFiles called for folder: " + (folder != null ? folder.getName() : "null"), Logging.LogLevel.info);
        executor.execute(() -> {

            SendFileHandler sendFileHandler = new SendFileHandler();
            for (File f : folder.getFiles()) {
                try {
                    String path = f.getPath();
                    path = path.replace(root,"");
                    Logging.log("this is the path: " + path, Logging.LogLevel.info);
                    sendFileHandler.sendFile(connection, f, path);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        });

    }

    public void recciveFile(Connection connection, String rootPath) {
        Logging.log("recciveFile called for rootPath: " + rootPath, Logging.LogLevel.info);
        executor.execute(() -> {

            SendFileHandler sendFileHandler = new SendFileHandler();
            Logging.log("receive file", Logging.LogLevel.info);
            try {
                sendFileHandler.receiveFile(connection, rootPath);
            } catch (Exception e) {
                Logging.log("Background file listener stopped: " + e.getMessage(), Logging.LogLevel.info);
            }

        });
    }

    public ConnectionStateHandler getConnectionStateHandler() {
        return connectionHandler.getStateHandler();
    }

}
