package com.albertsen.core.handlers;

import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.utilFunctions.Huffman;
import com.albertsen.core.utilFunctions.Encryption;
import com.albertsen.core.utilFunctions.Logging;

import javax.crypto.spec.GCMParameterSpec;

import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.FileInputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.lang.Exception;
import java.util.Arrays;
import java.util.BitSet;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public class SendFileHandler {
    public void sendFile(Connection cont, File file, String relativePath) throws Exception {
        if (relativePath.length() > 4096) throw new Exception();
        int numberOfBits;
        int[] freq;
        StringBuilder sb = new StringBuilder();
        Socket socket = cont.getSocket();
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());
        Huffman hf = new Huffman();
        Encryption en = new Encryption();
        int chunkSize = 1024 * 32; // 32kb

        try (InputStream inputStream = new FileInputStream(file)) {
            int bytesRead = 0;
            int bufferSize = chunkSize > file.length() - bytesRead ? (int) file.length() -bytesRead: chunkSize;
            byte[] buffer = new byte[bufferSize];
            bytesRead = inputStream.read(buffer);

            while (bufferSize >= 1) {
                Logging.log("buffer size " + bufferSize, Logging.LogLevel.info);

                String compressed = hf.compress(buffer);
                numberOfBits = compressed.length();
                freq = hf.generateFreq(buffer);
                byte[] compressedBytes = hf.stringToBitSet(compressed).toByteArray();

                byte[] encrypted = en.encryptBytes(compressedBytes, cont.getKey());


                GCMParameterSpec gcm = en.getGCM();
                byte[] IV = gcm.getIV();
                int tlen = gcm.getTLen();

                out.writeChars("SFSP:1.0");
                Logging.log("SFSP:1.0", Logging.LogLevel.info);
                out.writeShort(relativePath.length());
                Logging.log("relativePath length "+relativePath.length() +"", Logging.LogLevel.info);
                out.writeChars(relativePath);
                Logging.log("relative path " + relativePath, Logging.LogLevel.info);
                out.writeLong(file.length());
                Logging.log("file size " + file.length(), Logging.LogLevel.info);
                for (int i : freq) {out.writeInt(i);}
                Logging.log("freq " + Arrays.toString(freq), Logging.LogLevel.info);
                out.writeInt(tlen);
                Logging.log("tlen " + tlen, Logging.LogLevel.info);
                out.writeInt(IV.length);
                Logging.log("IV size " + IV.length, Logging.LogLevel.info);
                for (byte v : IV) {out.writeByte(v);}
                Logging.log("IV " + Arrays.toString(IV), Logging.LogLevel.info);
                out.writeInt(numberOfBits);
                Logging.log("bits " + numberOfBits,Logging.LogLevel.info);
                out.writeInt(encrypted.length);
                Logging.log("bytes "+ encrypted.length, Logging.LogLevel.info);
                for (byte e : encrypted) { out.writeByte(e);}
                Logging.log("Encrypted "+Arrays.toString(encrypted), Logging.LogLevel.info);
                Logging.log("Decrypted "+Arrays.toString(compressedBytes), Logging.LogLevel.info);
                Logging.log("DecryptedS "+compressed, Logging.LogLevel.info);
                Logging.log("Decoded "+Arrays.toString(buffer), Logging.LogLevel.info);
                out.flush();
                Logging.log("file send", Logging.LogLevel.info);
                bufferSize = chunkSize > file.length() - bytesRead ? (int) file.length() -bytesRead: chunkSize;
                buffer = new byte[bufferSize];
                bytesRead = inputStream.read(buffer);

            }
        }
    }


    public void receiveFile(Connection cont, String rootPath) throws IOException {

        Socket socket = cont.getSocket();
        DataInputStream din = new DataInputStream(socket.getInputStream());
        int pathLength = 1;
        boolean reading = true;
        Instant lastPacketRead = Instant.now();

        //SFSP:1.0
        boolean tagFound = false;
        StringBuilder sb = new StringBuilder();

        
        while (reading) {
            while(!tagFound){
                sb.append(din.readChar());
                if (sb.toString().contains("SFSP:1.0")) {
                    tagFound = true;
                    lastPacketRead = Instant.now();
                }
            }
            Logging.log("tag "+ sb.toString(), Logging.LogLevel.info);
        sb.setLength(0);
            pathLength = din.readShort();
            Logging.log("relativePathLenght "+ pathLength, Logging.LogLevel.info);
            char[] relativePath = new char[pathLength];
            for (int i = 0; i < pathLength; i++){relativePath[i] = din.readChar();}
            Logging.log("relativePath "+ new String(relativePath), Logging.LogLevel.info);
            long fileSize = din.readLong();
            Logging.log("file size "+fileSize, Logging.LogLevel.info);
            byte[] byteArr = new byte[256*4];
            din.readFully(byteArr);
            int[] freq = new int[byteArr.length / 4];
            for (int i = 0; i < freq.length; i++) {
                freq[i] = ((byteArr[i * 4] & 0xFF) << 24) | ((byteArr[i * 4 + 1] & 0xFF) << 16) | ((byteArr[i * 4 + 2] & 0xFF) << 8) | (byteArr[i * 4 + 3] & 0xFF);
            }
            Logging.log("freq "+ Arrays.toString(freq), Logging.LogLevel.info);
            int tlen = din.readInt();
            Logging.log("tlen "+ tlen, Logging.LogLevel.info);
            int IVLength = din.readInt();
            Logging.log("IVLength "+ IVLength, Logging.LogLevel.info);
            byte[] IV = new byte[IVLength];
            //for (int i = 0; i < IVLength; i++){IV[i] = din.readByte();}
            din.readFully(IV);
            Logging.log("IV "+ Arrays.toString(IV), Logging.LogLevel.info);
            int numberOfBits = din.readInt();
            int numberOfBytes = din.readInt();
            Logging.log("bits "+ numberOfBits, Logging.LogLevel.info);
            byte[] encrypted = new byte[numberOfBytes];
            Logging.log("bytes "+ numberOfBytes, Logging.LogLevel.info);
            din.readFully(encrypted);
            Logging.log("encrypted "+ Arrays.toString(encrypted), Logging.LogLevel.info);
            GCMParameterSpec gcm2 = new GCMParameterSpec(tlen, IV);
            Encryption en = new Encryption(gcm2);
            Huffman hf = new Huffman();
            byte[] decrypted = en.decryptBytes(encrypted, cont.getKey());
            Logging.log("decrypted "+ Arrays.toString(decrypted), Logging.LogLevel.info);
            
            BitSet bits = BitSet.valueOf(decrypted);          
            String decryptedS = hf.BitSetToString(bits, numberOfBits);
            Logging.log("decryptedS "+ decryptedS, Logging.LogLevel.info);

            byte[] decoded = hf.expand(decryptedS.getBytes(), freq);
            Logging.log("Decoded "+Arrays.toString(decoded), Logging.LogLevel.info);
             String relPath = new String(relativePath);
             File newFile = new File(Paths.get(rootPath,relPath).toUri());
             if(!newFile.exists()){
                 newFile.getParentFile().mkdirs();
                 newFile.createNewFile();
                 Logging.log(newFile.getPath(), Logging.LogLevel.info);
             }
             OutputStream os = new FileOutputStream(newFile);

             os.write(decoded);
             os.close();
            
            tagFound = false;
            if (Instant.now().isAfter(lastPacketRead.plus(5, ChronoUnit.MINUTES))) reading=false;
        }
    }
}
