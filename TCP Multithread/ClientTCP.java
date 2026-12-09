import java.io.*;
import java.net.*;
import java.util.Scanner;

public class ClientTCP {

    public static void main(String[] args) throws Exception
    {
        Scanner sc = new Scanner(System.in);

        try (Socket socket = new Socket("localhost", 3333);
            DataInputStream in = new DataInputStream(socket.getInputStream());
            DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {

            System.out.print("Enter your name: ");
            out.writeUTF(sc.nextLine().trim());

            String reply = in.readUTF();
            if (reply.startsWith("ERROR")) {
                System.out.println("[Client] " + reply);
                return;
            }
            System.out.println(reply);

            Thread receiver = new Thread(() -> {
                try {
                    while (true) {
                        System.out.println(in.readUTF());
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
                out.writeUTF(line);
                if (line.equalsIgnoreCase("/quit"))
                    break;
            }
        }
    }
}