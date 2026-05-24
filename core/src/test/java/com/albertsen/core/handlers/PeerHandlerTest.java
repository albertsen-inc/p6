package com.albertsen.core.handlers;

import com.albertsen.core.dataObjs.Peer;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.ArrayList;

public class PeerHandlerTest {
    private PeerHandler peerHandler;

    @Before
    public void setUp() {
        peerHandler = new PeerHandler();
    }

    @Test
    public void testAddAndGetPeers() {
        Peer peer = new Peer("127.0.0.1", "TestUser");
        peerHandler.addPeer(peer);
        
        ArrayList<Peer> peers = peerHandler.getPeers();
        assertEquals(1, peers.size());
        assertEquals("TestUser", peers.get(0).getName());
    }

    @Test
    public void testRemovePeer() {
        Peer peer = new Peer("127.0.0.1", "TestUser");
        peerHandler.addPeer(peer);
        peerHandler.removePeer(peer);
        
        ArrayList<Peer> peers = peerHandler.getPeers();
        assertEquals(0, peers.size());
    }

    @Test
    public void testGetPeerByAddress() {
        Peer peer = new Peer("192.168.1.1", "User1");
        peerHandler.addPeer(peer);
        
        Peer found = peerHandler.getPeer("192.168.1.1");
        assertNotNull(found);
        assertEquals("User1", found.getName());
        
        Peer notFound = peerHandler.getPeer("10.0.0.1");
        assertNull(notFound);
    }
}
