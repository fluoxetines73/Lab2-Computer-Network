package Lab3;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class ChatServer {

    private final int port;
    private ServerSocket serverSocket;
    // Danh sách client đang kết nối
    private final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();

    public ChatServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        log("Server started on port " + port);

        // Thread chấp nhận kết nối liên tục
        while (!serverSocket.isClosed()) {
            Socket socket = serverSocket.accept();
            socket.setSoTimeout(0); // không timeout khi chat
            ClientHandler handler = new ClientHandler(socket);
            clients.add(handler);
            new Thread(handler, "client-" + socket.getPort()).start();
        }
    }

    public void stop() throws IOException {
        for (ClientHandler c : clients)
            c.close();
        if (serverSocket != null && !serverSocket.isClosed())
            serverSocket.close();
        log("Server stopped.");
    }

    // Gửi tin tới tất cả client
    private void broadcast(String msg, ClientHandler except) {
        for (ClientHandler c : clients) {
            if (c != except)
                c.send(msg);
        }
        log(msg);
    }

    private static void log(String s) {
        System.out.println("[Server] " + s);
    }

    // --- Lớp xử lý từng client ---
    private class ClientHandler implements Runnable {
        private final Socket socket;
        private volatile String username = "(unknown)";
        private BufferedReader in;
        private PrintWriter out;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

                // Quy ước: dòng đầu tiên client gửi là username
                out.println("Enter your username:");
                String name = in.readLine();
                if (name == null || name.isBlank())
                    name = "user-" + socket.getPort();
                this.username = name.trim();

                out.println("Welcome, " + username + "! Type /quit to exit.");
                broadcast("* " + username + " joined the chat.", this);

                // Vòng lặp nhận tin nhắn
                String line;
                while ((line = in.readLine()) != null) {
                    line = line.strip();
                    if (line.equalsIgnoreCase("/quit"))
                        break;
                    if (line.isEmpty())
                        continue;

                    // Private message: /w bob Hello
                    if (line.startsWith("/w ")) {
                        int sp = line.indexOf(' ', 3);
                        if (sp > 3) {
                            String target = line.substring(3, sp).trim();
                            String body = line.substring(sp + 1);
                            whisper(target, body);
                        } else {
                            out.println("Usage: /w <username> <message>");
                        }
                        continue;
                    }

                    broadcast(username + ": " + line, this);
                }
            } catch (IOException ignored) {
            } finally {
                // Rời phòng
                clients.remove(this);
                broadcast("* " + username + " left the chat.", this);
                close();
            }
        }

        private void whisper(String target, String body) {
            boolean sent = false;
            for (ClientHandler c : clients) {
                if (c.username.equalsIgnoreCase(target)) {
                    c.send("(whisper) " + username + ": " + body);
                    sent = true;
                    break;
                }
            }
            if (!sent)
                out.println("User not found: " + target);
        }

        void send(String msg) {
            if (out != null)
                out.println(msg);
        }

        void close() {
            try {
                if (in != null)
                    in.close();
            } catch (IOException ignored) {
            }
            if (out != null)
                out.close();
            try {
                if (socket != null && !socket.isClosed())
                    socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    // Main
    public static void main(String[] args) throws Exception {
        int port = (args.length >= 1) ? Integer.parseInt(args[0]) : 5000;
        ChatServer server = new ChatServer(port);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                server.stop();
            } catch (IOException ignored) {
            }
        }));
        server.start();
    }
}
