import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.Scanner;

public class tcp_client {
    private static final int PORT = 5000;

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";

        try (Scanner sc = new Scanner(System.in);
             Socket socket = new Socket(host, PORT);
             DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()))) {

            System.out.println("Connected to " + host + ":" + PORT);

            while (true) {
                System.out.print("\nChoose H for Hello, F for file transfer, Q to quit: ");

                switch (sc.nextLine().trim().toUpperCase()) {
                    case "Q":
                        out.writeUTF("Q");
                        out.flush();
                        System.out.println("Client closed.");
                        return;

                    case "H":
                        System.out.print("Enter your message: ");
                        String message = sc.nextLine();
                        out.writeUTF("H");
                        out.writeUTF(message);
                        out.flush();
                        System.out.println("Server: " + in.readUTF());
                        break;

                    case "F":
                        System.out.print("Enter file path: ");
                        Path file = Paths.get(sc.nextLine().trim());

                        // check BEFORE sending anything, so client and server stay in sync
                        if (!Files.isRegularFile(file)) {
                            System.out.println("File not found: " + file);
                            break;
                        }
                        out.writeUTF("F");
                        out.writeUTF(file.getFileName().toString());
                        out.writeLong(Files.size(file));
                        Files.copy(file, out);   // sends the file bytes
                        out.flush();
                        System.out.println("Server: " + in.readUTF());
                        break;

                    default:
                        System.out.println("Invalid choice. Please enter H, F or Q.");
                }
            }
        } catch (IOException e) {
            System.err.println("Client error: " + e.getMessage());
        }
    }
}
