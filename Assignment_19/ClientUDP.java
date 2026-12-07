import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class ClientUDP {

    public static void main(String[] args) throws Exception
    {
        InetAddress server = InetAddress.getByName("localhost");
        Scanner sc = new Scanner(System.in);

        try (DatagramSocket socket = new DatagramSocket()) {
            System.out.print("Enter your name: ");
            String name = sc.nextLine().trim();

            String reply = null;
            socket.setSoTimeout(2000);
            for (int attempt = 1; attempt <= 5 && reply == null; attempt++) {
                send(socket, server, "JOIN " + name);
                try {
                    byte[] buf = new byte[2048];
                    DatagramPacket p = new DatagramPacket(buf, buf.length);
                    socket.receive(p);
                    reply = new String(p.getData(), 0, p.getLength(), StandardCharsets.UTF_8);
                } catch (SocketTimeoutException e) {
                }
            }
            if (reply == null) {
                System.out.println("[Client] Server not responding. Make sure the Server is running first.");
                return;
            }
            if (reply.startsWith("ERROR")) {
                System.out.println("[Client] " + reply);
                return;
            }
            System.out.println(reply);

            socket.setSoTimeout(0);
            Thread receiver = new Thread(() -> {
                byte[] buf = new byte[2048];
                try {
                    while (true) {
                        DatagramPacket p = new DatagramPacket(buf, buf.length);
                        socket.receive(p);
                        System.out.println(new String(p.getData(), 0, p.getLength(), StandardCharsets.UTF_8));
                    }
                } catch (IOException e) {
                }
            });
            receiver.setDaemon(true);
            receiver.start();

            while (sc.hasNextLine()) {
                String line = sc.nextLine().trim();
                if (line.isEmpty())
                    continue;

                if (line.equalsIgnoreCase("/quit")) {
                    send(socket, server, "QUIT");
                    break;
                } else if (line.getBytes(StandardCharsets.UTF_8).length > 1396) {
                    System.out.println("[Client] Message too long (maximum 1396 bytes).");
                } else {
                    send(socket, server, "MSG " + line);
                }
            }
        }
    }

    private static void send(DatagramSocket socket, InetAddress server, String text) throws IOException
    {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        socket.send(new DatagramPacket(data, data.length, server, 5000));
    }
}