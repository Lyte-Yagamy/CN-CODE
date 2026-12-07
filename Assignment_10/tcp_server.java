import java.io.*;
import java.net.*;
import java.nio.file.*;

public class tcp_server {
    private static final int PORT = 5000;

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("TCP Server listening on port " + PORT);

            while (true) {   // serve clients one after another
                try (Socket socket = server.accept();
                     DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
                     DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()))) {

                    System.out.println("\nConnected: " + socket.getInetAddress());
                    handleClient(in, out);
                } catch (IOException e) {
                    System.err.println("Connection error: " + e.getMessage());
                }
                System.out.println("Client disconnected. Waiting for a new connection...");
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    static void reply(DataOutputStream out, String text) throws IOException {
        out.writeUTF(text);
        out.flush();
    }

    // Handles many requests on one connection until the client quits or disconnects
    static void handleClient(DataInputStream in, DataOutputStream out) throws IOException {
        while (true) {
            String mode;
            try {
                mode = in.readUTF();
            } catch (EOFException e) {
                return;   // client closed the connection
            }

            switch (mode.toUpperCase()) {
                case "Q":
                    System.out.println("Client requested to quit.");
                    return;

                case "H":
                    String message = in.readUTF();
                    System.out.println("Client: " + message);
                    reply(out, "Hello, client! I received: \"" + message + "\"");
                    break;

                case "F":
                    String name = Paths.get(in.readUTF()).getFileName().toString();  // strip any folders
                    long size = in.readLong();
                    if (size < 0)
                        throw new IOException("Invalid file size");

                    Path destination = Paths.get("received_" + name);
                    try (OutputStream file = Files.newOutputStream(destination)) {
                        byte[] buffer = new byte[8192];
                        for (long left = size; left > 0; ) {
                            int count = in.read(buffer, 0, (int) Math.min(buffer.length, left));
                            if (count == -1)
                                throw new EOFException("File transfer interrupted");
                            file.write(buffer, 0, count);
                            left -= count;
                        }
                    }
                    reply(out, "File received: " + destination + " (" + size + " bytes)");
                    System.out.println("Saved file: " + destination);
                    break;

                default:
                    reply(out, "Unknown mode");
            }
        }
    }
}
