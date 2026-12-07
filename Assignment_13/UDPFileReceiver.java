import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.file.*;

public class UDPFileReceiver {
    static final int PORT = 5003, TRANSFER_TIMEOUT_MS = 30000;

    // last finished transfer, so a lost final ACK can be re-sent
    static InetAddress lastAddr;
    static int lastPort, lastSeq = -2;

    public static void main(String[] args) throws IOException {
        DatagramSocket socket = new DatagramSocket(PORT);
        byte[] buf = new byte[1400];
        System.out.println("UDP receiver listening on " + PORT);

        while (true) {
            socket.setSoTimeout(0);   // wait for the next file with no timeout
            DatagramPacket first = new DatagramPacket(buf, buf.length);
            socket.receive(first);

            // sender never got our ACK for the last chunk and is retrying it
            if (first.getAddress().equals(lastAddr) && first.getPort() == lastPort
                    && first.getLength() >= 9 && buf[0] == 1
                    && ByteBuffer.wrap(buf).getInt(1) == lastSeq) {
                ack(socket, lastAddr, lastPort, lastSeq);
                continue;
            }
            try {
                receiveFile(socket, first, buf);
            } catch (IOException e) {
                System.err.println("Transfer failed: " + e.getMessage());
            }
            System.out.println("Waiting for next file...\n");
        }
    }

    static void receiveFile(DatagramSocket socket, DatagramPacket first, byte[] buf) throws IOException {
        if (buf[0] != 0) return;   // not a metadata packet, ignore it

        DataInputStream meta = new DataInputStream(new ByteArrayInputStream(buf, 1, first.getLength() - 1));
        String name = Paths.get(meta.readUTF()).getFileName().toString();
        long size = meta.readLong();
        if (size < 0) throw new IOException("Invalid file size");

        InetAddress addr = first.getAddress();
        int port = first.getPort();
        ack(socket, addr, port, -1);
        System.out.println("Receiving " + name + " (" + size + " bytes) from " + addr.getHostAddress());

        socket.setSoTimeout(TRANSFER_TIMEOUT_MS);
        Path target = Paths.get("received_" + name);
        long total = 0;
        int expected = 0;
        boolean complete = false;

        try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(target))) {
            while (total < size) {
                DatagramPacket p = new DatagramPacket(buf, buf.length);
                socket.receive(p);

                // ignore packets from anyone other than the current sender
                if (!p.getAddress().equals(addr) || p.getPort() != port || p.getLength() < 1) continue;

                if (buf[0] == 0) {   // metadata repeated because our first ACK was lost
                    ack(socket, addr, port, -1);
                    continue;
                }
                if (buf[0] != 1 || p.getLength() < 9) continue;

                int seq = ByteBuffer.wrap(buf).getInt(1);
                int len = ByteBuffer.wrap(buf).getInt(5);
                if (len < 0 || len > p.getLength() - 9) continue;

                if (seq == expected) {   // new chunk: save it
                    out.write(buf, 9, len);
                    total += len;
                    expected++;
                }
                // ACK the new chunk, or re-ACK a duplicate whose ACK was lost
                if (seq == expected - 1) ack(socket, addr, port, seq);
            }
            complete = true;
        } catch (SocketTimeoutException e) {
            throw new IOException("Sender stopped responding for " + name);
        } finally {
            if (!complete) Files.deleteIfExists(target);   // remove the partial file
        }

        lastAddr = addr;
        lastPort = port;
        lastSeq = expected - 1;
        System.out.println("Saved " + target + " (" + total + " bytes)");
    }

    static void ack(DatagramSocket socket, InetAddress addr, int port, int seq) throws IOException {
        byte[] data = ByteBuffer.allocate(4).putInt(seq).array();
        socket.send(new DatagramPacket(data, data.length, addr, port));
    }
}