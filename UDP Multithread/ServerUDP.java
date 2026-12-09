import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;

public class ServerUDP {

    private static final Map<String, SocketAddress> byName = new ConcurrentHashMap<>();
    private static final Map<SocketAddress, String> byAddr = new ConcurrentHashMap<>();
    private static DatagramSocket socket;

    public static void main(String[] args) throws Exception
    {
        socket = new DatagramSocket(5000);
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
            byte[] buf = new byte[2048];
            DatagramPacket p = new DatagramPacket(buf, buf.length);
            socket.receive(p);
            String text = new String(p.getData(), 0, p.getLength(), StandardCharsets.UTF_8).trim();
            handle(p.getSocketAddress(), text);
        }
    }

    private static void handle(SocketAddress from, String text)
    {
        if (text.startsWith("JOIN ")) {
            join(from, text.substring(5).trim());
            return;
        }

        String name = byAddr.get(from);
        if (name == null) {
            send(from, "ERROR You have not joined. Restart the client.");
            return;
        }

        if (text.startsWith("MSG ")) {
            String msg = text.substring(4);
            System.out.println("[Server] " + name + ": " + msg);
            broadcast(name, name + ": " + msg);
        } else if (text.equals("QUIT")) {
            byAddr.remove(from);
            byName.remove(name);
            broadcast(name, "* " + name + " left the chat");
        }
    }

    private static void join(SocketAddress from, String name)
    {
        SocketAddress existing = byName.get(name);

        if (from.equals(existing)) {
            send(from, "Welcome, " + name + "!");
            return;
        }
        if (name.isEmpty() || name.contains(" ") || name.equalsIgnoreCase("Server")
            || existing != null || byAddr.containsKey(from)) {
            send(from, "ERROR Name is empty, contains spaces, reserved, or already in use");
            return;
        }

        byName.put(name, from);
        byAddr.put(from, name);
        send(from, "Welcome, " + name + "!");
        broadcast(name, "* " + name + " joined the chat");
    }

    private static void broadcast(String from, String text)
    {
        for (Map.Entry<String, SocketAddress> e : byName.entrySet()) {
            if (!e.getKey().equals(from))
                send(e.getValue(), text);
        }
    }

    private static void send(SocketAddress to, String text)
    {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        try {
            socket.send(new DatagramPacket(data, data.length, to));
        } catch (IOException e) {
        }
    }
}
