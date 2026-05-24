package com.albertsen.core.dataObjs;

import java.util.UUID;

public class Peer {
    private String Address;
    private String Name;
    private UUID ID;
    private int port = 10000;

    public Peer(String Address, String Name) {
        this.Address = Address;
        this.Name = Name;
        this.ID = UUID.randomUUID();
    }

    public Peer(String Address, String Name, int port) {
        this(Address, Name);
        this.port = port;
    }

    public String getAddress() {
        return Address;
    }

    public void setAddress(String Address) {
        this.Address = Address;
    }

    public String getName(){
        return Name;
    }

    public void setName(String Name) {
        this.Name = Name;
    }

    public UUID getID(){
        return ID;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }
}
