package Lab3;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class ChatClient {

    public static void main(String[] args) throws Exception {
        String host = (args.length >= 1) ? args[0] : "127.0.0.1";
        int port = (args.length >= 2) ? Integer.parseInt(args[1]) : 5000;
        String user = (args.length >= 3) ? args[2] : "alice";

        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);
        System.out.println("Connected to " + host + ":" + port);

        try (socket;
                BufferedReader serverIn = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter serverOut = new PrintWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {

            // Thread nhận tin nhắn từ server
            Thread reader = new Thread(() -> {
                try {
                    String line;
                    while ((line = serverIn.readLine()) != null) {
                        System.out.println(line);
                    }
                } catch (IOException ignored) {
                }
                System.out.println("Disconnected from server.");
                System.exit(0);
            });
            reader.setDaemon(true);
            reader.start();

            // Gửi username (dòng đầu)
            // Đọc prompt đầu từ server (optional)
            String prompt = serverIn.readLine();
            if (prompt != null && !prompt.isEmpty())
                System.out.println(prompt);
            serverOut.println(user);

            // Vòng lặp nhập từ bàn phím
            System.out.println("Commands: /quit to exit, /w <user> <message> for private message.");
            String input;
            while ((input = stdin.readLine()) != null) {
                serverOut.println(input);
                if (input.equalsIgnoreCase("/quit"))
                    break;
            }
        }
    }
}
