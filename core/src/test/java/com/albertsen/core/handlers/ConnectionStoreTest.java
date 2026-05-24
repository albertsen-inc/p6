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
        // Mock socket is hard without a library like Mockito, but we can pass null if it's not used in basic retrieval
        // Actually, addConnection calls getSocket().isConnected()
        // So we might need a real but unconnected socket
        Socket socket = new Socket();
        Connection connection = new Connection(peer, secretKey, socket);
        
        connectionStore.addConnection(connection);
        
        Connection retrieved = connectionStore.getConnection(peer);
        assertNotNull(retrieved);
        assertEquals(secretKey, retrieved.getKey());
    }
}
