import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.Scanner;

public class UDPFileSender {
    static final int PORT = 5003, CHUNK_SIZE = 1000, TIMEOUT_MS = 1000, MAX_RETRIES = 10;

    public static void main(String[] args) throws IOException {
        InetAddress address = InetAddress.getByName(args.length > 0 ? args[0] : "localhost");
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("\nEnter file path (or 'exit' to quit): ");
            String input = sc.nextLine().trim();
            if (input.isEmpty()) continue;
            if (input.equalsIgnoreCase("exit")) break;

            Path file = Paths.get(input.replace("\"", ""));   // strip quotes from drag-and-drop
            if (!Files.isRegularFile(file)) {
                System.out.println("File not found: " + file);
                continue;
            }
            try {
                sendFile(file, address);
            } catch (IOException e) {   // a failed transfer should not end the program
                System.err.println("Transfer failed: " + e.getMessage());
            }
        }
        System.out.println("Sender closed.");
    }

    static void sendFile(Path file, InetAddress address) throws IOException {
        // a fresh socket per file, so stale ACKs from an earlier transfer are never read
        try (DatagramSocket socket = new DatagramSocket();
             InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
            socket.setSoTimeout(TIMEOUT_MS);

            // metadata packet: type 0, file name, file size
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream meta = new DataOutputStream(bytes);
            meta.writeByte(0);
            meta.writeUTF(file.getFileName().toString());
            meta.writeLong(Files.size(file));
            sendAndWaitAck(socket, bytes.toByteArray(), address, -1);

            // data packets: type 1, sequence number, length, data
            byte[] chunk = new byte[CHUNK_SIZE];
            int seq = 0, n;
            long sent = 0;
            while ((n = in.read(chunk)) != -1) {
                byte[] packet = ByteBuffer.allocate(9 + n)
                        .put((byte) 1).putInt(seq).putInt(n).put(chunk, 0, n).array();
                sendAndWaitAck(socket, packet, address, seq++);
                sent += n;
            }
            System.out.println("Transfer completed: " + file.getFileName() + " (" + sent + " bytes)");
        }
    }

    static void sendAndWaitAck(DatagramSocket socket, byte[] data, InetAddress address, int seq)
            throws IOException {
        DatagramPacket packet = new DatagramPacket(data, data.length, address, PORT);
        byte[] ackBuf = new byte[32];
        for (int i = 0; i < MAX_RETRIES; i++) {
            socket.send(packet);
            try {
                socket.receive(new DatagramPacket(ackBuf, ackBuf.length));
                if (ByteBuffer.wrap(ackBuf).getInt() == seq) return;
            } catch (SocketTimeoutException e) {
                System.out.println("Timeout; retransmitting sequence " + seq);
            }
        }
        throw new SocketTimeoutException("No ACK for sequence " + seq);
    }
}
