package com.albertsen.core.utilFunctions;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Logging {

    private static String path = System.getProperty("user.dir");
    private static String fileName = "logs.log";
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    public static enum LogLevel {
        info, debug, warn, error
    }

    public static void log(String message, LogLevel level){
        String newMsg = format(message, level);
        System.out.println(newMsg);
        File logFile = new File(path, fileName);
        try(FileWriter fw = new FileWriter(logFile, true)){
            fw.write(newMsg + System.lineSeparator());
        }catch (IOException e){
            // Silent fail for logging errors
        }
    }


    private static String format(String message, LogLevel level){
        String now = LocalDateTime.now().format(formatter);
        String levelStr = String.format("%-7s", level.name().toUpperCase());
        return "[" + now + "] " + "[" + levelStr + "] " + message;
    }

}
