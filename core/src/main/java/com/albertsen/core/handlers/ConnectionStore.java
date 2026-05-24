package com.albertsen.core.handlers;

import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Peer;
import com.albertsen.core.utilFunctions.Logging;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionStore {
    private final Map<Peer,Connection> connectionToPeer =
            new ConcurrentHashMap<>();
    public ConnectionStore(){

    }
    public void addConnection(Connection connection){
        Peer peer = connection.getPeer();
        Logging.log("Adding connection for peer: " + peer.getName() + " (" + peer.getAddress() + ")", Logging.LogLevel.info);
        connectionToPeer.put(peer, connection);
    }
    public Connection getConnection(Peer peer){
        return connectionToPeer.get(peer);
    }

}
