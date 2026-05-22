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
import java.util.BitSet;


public class SendFileHandler {
    public void sendFile(Connection cont, File file, String relativePath) throws Exception {
        if (relativePath.length() > 4096) throw new Exception();
        Logging.log(file.getPath() + " " + cont.toString() + " " + relativePath, Logging.LogLevel.info);

        int numberOfBits;
        int[] freq;
        Logging.log(file.getPath() + " " + cont.toString() + " " + relativePath, Logging.LogLevel.info);

        Socket socket = cont.getSocket();
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());
        Huffman hf = new Huffman();
        Encryption en = new Encryption();
        int chunkSize = 1024 * 32; // 32kb
        byte[] buffer = new byte[chunkSize];
        try (InputStream inputStream = new FileInputStream(file)) {
            Logging.log(file.getPath() + " " + cont.toString() + " " + relativePath, Logging.LogLevel.info);

            int bytesRead = 1;
            while ((bytesRead = inputStream.read(buffer)) > 0) {
                Logging.log(file.getPath() + " " + cont.toString() + " " + relativePath, Logging.LogLevel.info);

                String compressed = hf.compress(buffer);
                numberOfBits = compressed.length();
                freq = hf.generateFreq(buffer);
                byte[] compressedBytes = hf.stringToBitSet(compressed).toByteArray();

                byte[] encrypted = en.encryptBytes(compressedBytes, cont.getKey());


                GCMParameterSpec gcm = en.getGCM();
                byte[] IV = gcm.getIV();
                int tlen = gcm.getTLen();
                Logging.log(file.getPath() + " " + cont.toString() + " " + relativePath, Logging.LogLevel.info);
		out.writeChars("SFSP:1.0");
                out.writeShort(relativePath.length());
                out.writeChars(relativePath);
                out.writeLong(file.length());
                for (int i : freq) {out.writeInt(i);}
                out.writeInt(tlen);
		for (byte v : IV) {out.write(v);}
                out.writeInt(numberOfBits);
		for (byte e : encrypted) { out.write(e);}
                Logging.log(file.getPath() + " " + cont.toString() + " " + relativePath, Logging.LogLevel.info);

                out.flush();
                Logging.log("file send", Logging.LogLevel.info);


            }
        }
    }


    public void receiveFile(Connection cont, String rootPath) throws IOException {

        Socket socket = cont.getSocket();
        DataInputStream din = new DataInputStream(socket.getInputStream());
        int pathLength = 1;

	//SFSP:1.0
	boolean tagFound = false;
	StringBuilder sb = new StringBuilder();
	while(!tagFound){
	    sb.append(din.readChar());
	    if (sb.toString().contains("SFSP:1.0")) tagFound = true;
	}
        while ((pathLength = din.readShort()) != 0) {
            char[] relativePath = new char[pathLength];
	    for (int i = 0; i < pathLength; i++){relativePath[i] = din.readChar();}
            long fileSize = din.readLong();
            byte[] byteArr = new byte[256*4];
            din.readFully(byteArr);
            int[] freq = new int[byteArr.length / 4];
            for (int i = 0; i < freq.length; i++) {
                freq[i] = ((byteArr[i * 4] & 0xFF) << 24) | ((byteArr[i * 4 + 1] & 0xFF) << 16) | ((byteArr[i * 4 + 2] & 0xFF) << 8) | (byteArr[i * 4 + 3] & 0xFF);
            }
            int tlen = din.readInt();
            System.out.println(tlen);
            byte[] IV = new byte[tlen];
            din.readFully(IV);
            int numberOfBits = din.readInt();
            int numberOfBytes = ((numberOfBits % 8) != 0) ? (numberOfBits + (8 - (numberOfBits % 8))) / 8 : numberOfBits / 8;
            Logging.log("bits"+ numberOfBits, Logging.LogLevel.info);
            byte[] encrypted = new byte[numberOfBytes];
            din.readFully(encrypted);
            GCMParameterSpec gcm2 = new GCMParameterSpec(tlen, IV);
            Encryption en = new Encryption(gcm2);
            Huffman hf = new Huffman();
            byte[] decrypted = en.decryptBytes(encrypted, cont.getKey());
	        BitSet bits = BitSet.valueOf(decrypted);
	        String decryptedS = hf.BitSetToString(bits, numberOfBits);


	    
            byte[] decoded = hf.expand(decryptedS.getBytes(), freq);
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
        }
    }
}
