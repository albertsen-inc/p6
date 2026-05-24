package com.albertsen.core.handlers;

import com.albertsen.core.dataObjs.Folder;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.UUID;

public class FileHandlerTest {
    private FileHandler fileHandler;

    @Before
    public void setUp() {
        fileHandler = new FileHandler();
        // Create a temporary directory for testing
        java.io.File tempDir = new java.io.File(System.getProperty("java.io.tmpdir"), "p6test_" + UUID.randomUUID());
        tempDir.mkdirs();
        this.testPath = tempDir.getAbsolutePath();
    }

    private String testPath;

    @Test
    public void testAddAndGetFolders() {
        Folder folder = new Folder("TestFolder", testPath);
        fileHandler.addFolder(folder);
        
        ArrayList<Folder> folders = fileHandler.getFolders();
        assertEquals(1, folders.size());
        assertEquals("TestFolder", folders.get(0).getName());
    }

    @Test
    public void testGetFolderById() {
        Folder folder = new Folder("TestFolder", testPath);
        UUID id = folder.getID();
        fileHandler.addFolder(folder);
        
        Folder found = fileHandler.getFolder(id);
        assertNotNull(found);
        assertEquals("TestFolder", found.getName());
    }

    @Test
    public void testRemoveFolder() {
        Folder folder = new Folder("TestFolder", testPath);
        fileHandler.addFolder(folder);
        fileHandler.removeFolder(folder);
        
        ArrayList<Folder> folders = fileHandler.getFolders();
        assertEquals(0, folders.size());
    }
}
