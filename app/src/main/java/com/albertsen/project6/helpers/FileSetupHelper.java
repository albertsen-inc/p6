package com.albertsen.project6.helpers;

import android.os.Environment;

import com.albertsen.core.utilFunctions.Logging;

import java.io.File;
import java.io.FileWriter;

public class FileSetupHelper {
    private static File folder;
    private static File slutfolder;

    public static File createStartFolder() {
        File baseDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS);
        if (baseDir == null) {
            System.out.println("External storage unavailable");
            return null;
        }
        folder = new File(baseDir, "StartFolder");

        if (!folder.exists()) {
            boolean created = folder.mkdir();
            Logging.log("folder Created: " + created, Logging.LogLevel.info);

            if (!created) {
                System.out.println("Could not create StartFolder");
            }
        }
        Logging.log("folder exist: " + folder.getAbsolutePath(), Logging.LogLevel.info);
        return folder;
    }

    public static File createSlutFolder() {
        File baseDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS);
        if (baseDir == null) {
            System.out.println("External storage unavailable");
            return null;
        }
        slutfolder = new File(baseDir, "SlutFolder");

        if (!slutfolder.exists()) {
            boolean created = slutfolder.mkdir();
            Logging.log("SlutFolder Created: " + created, Logging.LogLevel.info);

            if (!created) {
                System.out.println("Could not create StartFolder");
            }
        }
        Logging.log("folder exist: " + slutfolder.getAbsolutePath(), Logging.LogLevel.info);
        return slutfolder;
    }

    public static void createTestFiles(File folder) {
        try {
            createFileIfMissing(folder, "file1.txt");
            createFileIfMissing(folder, "file2.txt");
            createFileIfMissing(folder, "notes.txt");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getPath(){
        return folder.getPath();
    }
    public static String getSlutPath(){
        return slutfolder.getPath();
    }

    private static void createFileIfMissing(File folder, String fileName) throws Exception {
        File file = new File(folder, fileName);


        if (!file.exists()) {

            boolean created = file.createNewFile();

            if (!created) {
                System.out.println("Could not create file: " + fileName);
            }
        }
        FileWriter fileWriter = new FileWriter(file);
        fileWriter.append("yo yo yo im the goat");
        fileWriter.flush();
        fileWriter.close();
    }
}