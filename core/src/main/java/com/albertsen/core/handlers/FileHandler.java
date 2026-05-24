package com.albertsen.core.handlers;

import com.albertsen.core.dataObjs.Folder;
import com.albertsen.core.utilFunctions.Logging;

import java.util.ArrayList;
import java.util.UUID;

public class FileHandler {
    private ArrayList<Folder> folders;

    public FileHandler() {
        Logging.log("FileHandler initialized", Logging.LogLevel.info);
        folders = new ArrayList<>();

    }

    public void addFolder(Folder folder) {
        if (folder == null) return;
        Logging.log("Adding folder: " + folder.getName(), Logging.LogLevel.info);
        folders.add(folder);
    }

    public void removeFolder(Folder folder) {
        if (folder == null) return;
        Logging.log("Removing folder: " + folder.getName(), Logging.LogLevel.info);
        folders.remove(folder);
    }

    public void updateFolder(Folder folder) {
        if (folder == null) return;
        Logging.log("Updating folder: " + folder.getName(), Logging.LogLevel.info);
        folder.updateFiles();

    }

    public void updateAllFolder() {
        Logging.log("Updating all " + folders.size() + " folders", Logging.LogLevel.info);
        for(Folder f : folders){
            updateFolder(f);
        }
    }

    public ArrayList<Folder> getFolders() {
        return folders;
    }

    public Folder getFolder(){
        return folders.get(0);
    }
    public Folder getFolder(UUID id) {
        for (Folder folder : folders) {
            if(folder.getID() == id){
                return folder;
            }
        }
        Logging.log("Could not update folder " + id, Logging.LogLevel.error);
        return null;
    }

}
