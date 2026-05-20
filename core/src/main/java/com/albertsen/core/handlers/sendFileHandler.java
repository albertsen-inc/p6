import com.albertsen.core.dataObjs.Connection;
import com.albertsen.core.dataObjs.Peer;
import com.albertsen.core.utilFunctions.Huffman;
import com.albertsen.core.utilFunctions.Encryption;
import javax.crypto.spec.GCMParameterSpec;
import java.net.Socket;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.io.FileInputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.lang.Exception;


public class sendFileHandler
{
    public void sendFile(Connection cont, File file, String relativePath)
    {
	if (relativePath.length() > 4096) throw new Exception();
	int numberOfBits;
	int[] freq;
	
	Socket socket = cont.getSocket();
	DataOutputStream out = new DataOutputStream(socket.getOutputStream());
	Huffman hf = new Huffman();
	Encryption en = new Encryption();
	int chunkSize = 1024 * 32; // 32kb
	byte[] buffer = new byte[chunkSize];
	try (InputStream inputStream = new FileInputStream(file)){
	    int bytesRead = 1;
	    while ((bytesRead = inputStream.read(buffer)) > 0){
		String compressed = hf.compress(buffer);
		numberOfBits = compressed.length();
		freq = hf.generateFreq(buffer);
		byte[] compressedBytes = hf.stringToBitSet(compressed).toByteArray();

		byte[] encrypted = en.encryptBytes(compressedBytes, cont.getKey());


		GCMParameterSpec gcm = en.getGCM();
		byte[] IV = gcm.getIV();
		int tlen= gcm.getTLen();

		out.writeShort(relativePath.length());
		out.writeChars(relativePath);
		out.writeLong(file.length());
		for (int i : freq){ out.write(i);}
		out.write(tlen);
		out.write(IV, 0, IV.length);
		out.write(numberOfBits);
		out.write(encrypted, 0, encrypted.length);
		out.flush();
		    

	    }
	}
    }
    

    public void recciveFile(Connection cont, String rootPath)
    {
	
	Socket socket = cont.getSocket();
	DataInputStream din = new DataInputStream(socket.getInputStream());
	int pathLenght = 1;
	while ((pathLenght = din.readShort()) != 0){
	    byte[] relativePath = new byte[pathLenght];
	    din.readFully(relativePath);
	    long fileSize = din.readLong();
	    byte[] byteArr = new byte[1024];
	    din.readFully(byteArr);
	    int[] freq = new int[byteArr.length / 4];
	    for (int i = 0; i < freq.length; i++) {
		freq[i] = ((byteArr[i * 4] & 0xFF) << 24) | ((byteArr[i * 4 + 1] & 0xFF) << 16) | ((byteArr[i * 4 + 2] & 0xFF) << 8) | (byteArr[i * 4 + 3] & 0xFF);
	    }
	    int tlen = din.readInt();
	    byte[] IV = new byte[tlen];
	    din.read(IV, 0, tlen);
	    int numberOfBits = din.readInt();
	    int numberOfBytes = ((numberOfBits % 8) != 0) ?  (numberOfBits + (8 - (numberOfBits % 8)))/8 : numberOfBits/8;
	    byte[] encrypted = new byte[numberOfBytes];
	    din.readFully(encrypted);
	    GCMParameterSpec gcm2 = new GCMParameterSpec(tlen, IV);
	    Encryption en = new Encryption(gcm2);
	    Huffman hf = new Huffman();
	    byte[] decrypted = en.decryptBytes(encrypted, cont.getKey());
	    byte[] decoded = hf.expand(decrypted, freq);
	    String relPath = new String(relativePath);
	    Files.write(Paths.get(rootPath, relPath), decoded, StandardOpenOption.APPEND);
	}
    }
}
