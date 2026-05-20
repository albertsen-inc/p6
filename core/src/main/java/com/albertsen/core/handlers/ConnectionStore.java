package com.albertsen.core.handlers;

import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Peer;
import com.albertsen.core.utilFunctions.Logging;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionStore {
    private static final Map<Peer,Connection> connectionToPeer =
            new ConcurrentHashMap<>();
    public ConnectionStore(){

    }
    public void addConnection(Connection connection){
        System.out.println(connection.getPeer().getName());
        System.out.println(connection.getPeer().getAddress());
        System.out.println(connection.getPeer().getID());
        System.out.println(connection.getKey());
        System.out.println(connection.getSocket().isConnected());
       connectionToPeer.put(connection.getPeer(),connection);
    }
    public Connection getConnection(Peer peer){
        return connectionToPeer.get(peer);
    }

}
