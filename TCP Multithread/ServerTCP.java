import java.io.*;
import java.net.*;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;

public class ServerTCP {

    private static final Map<String, DataOutputStream> clients = new ConcurrentHashMap<>();

    public static void main(String[] args) throws Exception
    {
        try (ServerSocket server = new ServerSocket(3333)) {
            System.out.println("[Server] Waiting for clients...");

            Thread console = new Thread(() -> {
                Scanner sc = new Scanner(System.in);
                while (sc.hasNextLine()) {
                    String line = sc.nextLine().trim();
                    if (!line.isEmpty())
                        broadcast("", "Server: " + line);
                }
            });
            console.setDaemon(true);
            console.start();

            while (true) {
                Socket socket = server.accept();
                new Thread(() -> handle(socket)).start();
            }
        }
    }

    private static void handle(Socket socket)
    {
        String name = null;

        try (socket;
            DataInputStream in = new DataInputStream(socket.getInputStream());
            DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {

            String requested = in.readUTF().trim();

            if (requested.isEmpty() || requested.contains(" ") || requested.equalsIgnoreCase("Server")
                || clients.putIfAbsent(requested, out) != null) {
                out.writeUTF("ERROR Name is empty, contains spaces, reserved, or already in use");
                return;
            }
            name = requested;

            send(out, "Welcome, " + name + "!");
            broadcast(name, "* " + name + " joined the chat");

            while (true) {
                String msg = in.readUTF();
                if (msg.equalsIgnoreCase("/quit"))
                    break;

                System.out.println("[Server] " + name + ": " + msg);
                broadcast(name, name + ": " + msg);
            }
        } catch (IOException e) {
        } finally {
            if (name != null) {
                clients.remove(name);
                broadcast(name, "* " + name + " left the chat");
            }
        }
    }

    private static void broadcast(String from, String text)
    {
        for (Map.Entry<String, DataOutputStream> c : clients.entrySet()) {
            if (!c.getKey().equals(from))
                send(c.getValue(), text);
        }
    }

    private static void send(DataOutputStream out, String text)
    {
        synchronized (out) {
            try {
                out.writeUTF(text);
            } catch (IOException e) {
            }
        }
    }
}
