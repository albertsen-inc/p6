package com.albertsen.core.handlers;

import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Peer;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.net.Socket;

public class ConnectionStoreTest {
    private ConnectionStore connectionStore;
    private SecretKey secretKey;

    @Before
    public void setUp() throws Exception {
        connectionStore = new ConnectionStore();
        KeyGenerator keyGen = KeyGenerator.getInstance("AES");
        keyGen.init(128);
        secretKey = keyGen.generateKey();
    }

    @Test
    public void testAddAndGetConnection() {
        Peer peer = new Peer("127.0.0.1", "TestPeer");
        Socket socket = new Socket();
        Connection connection = new Connection(peer, secretKey, socket);
        
        connectionStore.addConnection(connection);
        
        Connection retrieved = connectionStore.getConnection(peer);
        assertNotNull(retrieved);
        assertEquals(secretKey, retrieved.getKey());
    }
}
