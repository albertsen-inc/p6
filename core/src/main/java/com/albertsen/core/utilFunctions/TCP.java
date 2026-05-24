package com.albertsen.core.utilFunctions;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.UnknownHostException;

public class TCP {

	public static ServerSocket startServer(int port) {
		Logging.log("TCP.startServer called on port: " + port, Logging.LogLevel.info);
		try {

			ServerSocket serverSocket = new ServerSocket();

			serverSocket.setReuseAddress(true);

			serverSocket.bind(new InetSocketAddress(port));

			Logging.log("Server started on port: " + port, Logging.LogLevel.info);

			return serverSocket;

		} catch (IOException e) {

			e.printStackTrace();

		}

		return null;
	}

	public static void closeServer(ServerSocket serverSocket) {
		Logging.log("TCP.closeServer called", Logging.LogLevel.info);
		try {

			if (serverSocket != null && !serverSocket.isClosed()) {

				serverSocket.close();

			}

		} catch (IOException e) {

			e.printStackTrace();

		}
	}

	public static Socket acceptClient(ServerSocket serverSocket) {
		Logging.log("TCP.acceptClient called", Logging.LogLevel.info);
		try {

			Socket clientSocket = serverSocket.accept();

			Logging.log("Client connected from: "
					+ clientSocket.getInetAddress().getHostAddress(), Logging.LogLevel.info);

			return clientSocket;

		} catch (IOException e) {

			if (!serverSocket.isClosed()) {

				e.printStackTrace();

			}

		}

		return null;
	}

	public static void closeClient(Socket clientSocket) {
		Logging.log("TCP.closeClient called", Logging.LogLevel.info);
		try {

			if (clientSocket != null && !clientSocket.isClosed()) {

				clientSocket.close();

			}

		} catch (IOException e) {

			e.printStackTrace();

		}
	}

	public static Socket connectAsClient(String addr, int port) {
		Logging.log("TCP.connectAsClient called for: " + addr + ":" + port, Logging.LogLevel.info);
		try {

			Socket socket = new Socket(addr, port);

			Logging.log("Connected to server: " + addr, Logging.LogLevel.info);

			return socket;

		} catch (UnknownHostException e) {

			e.printStackTrace();

		} catch (IOException e) {

			e.printStackTrace();

		}

		return null;
	}

	public static String findIP(Socket socket) {
		Logging.log("TCP.findIP called", Logging.LogLevel.info);
		try {

			SocketAddress socketAddress =
					socket.getRemoteSocketAddress();

			if (socketAddress instanceof InetSocketAddress) {

				InetAddress inetAddress =
						((InetSocketAddress) socketAddress).getAddress();

				String ip = inetAddress.getHostAddress();

				if (inetAddress instanceof Inet4Address) {

					Logging.log("IPv4 found: " + ip, Logging.LogLevel.info);

				} else if (inetAddress instanceof Inet6Address) {

					Logging.log("IPv6 found: " + ip, Logging.LogLevel.info);

				}

				return ip;
			}

		} catch (Exception e) {

			e.printStackTrace();

		}

		return "invalid";
	}

	public static String receiveMessage(Socket socket) {
		Logging.log("TCP.receiveMessage called", Logging.LogLevel.info);
		try {

			BufferedReader in = new BufferedReader(
					new InputStreamReader(socket.getInputStream()));

			return in.readLine();

		} catch (IOException e) {

			e.printStackTrace();

		}

		return null;
	}

	public static void sendMessage(Socket socket, String message) {
		Logging.log("TCP.sendMessage called", Logging.LogLevel.info);
		try {

			PrintWriter out =
					new PrintWriter(socket.getOutputStream(), true);

			out.println(message);

		} catch (IOException e) {

			e.printStackTrace();

		}
	}

	public static byte[] receiveBytes(Socket socket) throws IOException {
		Logging.log("TCP.receiveBytes called", Logging.LogLevel.info);
		DataInputStream in =
				new DataInputStream(socket.getInputStream());

		int length = in.readInt();

		if (length <= 0) {

			throw new IOException("Invalid byte array length");

		}

		byte[] data = new byte[length];

		in.readFully(data);

		return data;
	}

	public static void sendBytes(Socket socket, byte[] data)
			throws IOException {
		Logging.log("TCP.sendBytes called, length: " + data.length, Logging.LogLevel.info);
		DataOutputStream out =
				new DataOutputStream(socket.getOutputStream());

		out.writeInt(data.length);

		out.write(data);

		out.flush();
	}
}