import java.io.*;
import java.net.*;
import java.util.Scanner;

public class gbn_sender {
    static final int PORT = 5000;
    static final int TIMEOUT_MS = 15000;

    // Send frames from..to-1 again (absolute frame numbers, seq = number % seqSpace)
    static void retransmit(PrintWriter out, String[] frames, int from, int to) {
        for (int i = from; i < to; i++) {
            int seq = i % frames.length;
            System.out.println("[RETRANSMIT] Frame " + seq);
            out.println(seq + ":" + frames[seq]);
        }
    }

    public static void main(String[] args) {
        try (Socket socket = new Socket("localhost", PORT);
             Scanner sc = new Scanner(System.in)) {

            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

            int m;
            while (true) {
                System.out.print("Enter number of sequence bits (1-16): ");
                try {
                    m = Integer.parseInt(sc.nextLine().trim());
                    if (m >= 1 && m <= 16)
                        break;
                } catch (NumberFormatException e) {
                }
                System.out.println("Invalid input. Try again.");
            }
            int seqSpace = 1 << m;
            int maxSeq = seqSpace - 1;
            int window = seqSpace - 1;

            out.println("CONFIG:" + m);
            System.out.println("=================================\n"
                    + "      Go-Back-N Sender\n"
                    + "=================================");
            System.out.println("Sequence Bits = " + m);
            System.out.println("Sequence Numbers = 0 to " + maxSeq);
            System.out.println("Window Size = " + window);
            System.out.println("Retransmission Timeout = " + (TIMEOUT_MS / 1000) + " seconds\n");

            String[] frames = new String[seqSpace];
            int base = 0;      // oldest unacknowledged frame
            int nextSeq = 0;   // next frame to send (both are absolute counters)

            while (true) {
                long timer = System.currentTimeMillis();
                if (nextSeq >= base + window)
                    System.out.println("\n[WAIT] Window full. Waiting for ACK/NACK (timeout "
                            + (TIMEOUT_MS / 1000) + "s)...");

                // Window full: wait for ACK / NACK / timeout
                while (nextSeq >= base + window) {
                    String resp;
                    try {
                        long left = TIMEOUT_MS - (System.currentTimeMillis() - timer);
                        if (left <= 0)
                            throw new SocketTimeoutException();
                        socket.setSoTimeout((int) left);
                        resp = in.readLine();
                    } catch (SocketTimeoutException e) {
                        System.out.println("\n[TIMEOUT] No ACK received in " + (TIMEOUT_MS / 1000) + " seconds.");
                        System.out.println("[GBN] Retransmitting entire window.");
                        retransmit(out, frames, base, nextSeq);
                        timer = System.currentTimeMillis();
                        System.out.println("[WAIT] Waiting again for ACK/NACK...");
                        continue;
                    }

                    if (resp == null || resp.equalsIgnoreCase("exit"))
                        return;

                    if (resp.startsWith("ACK")) {
                        int ack = Integer.parseInt(resp.substring(3));
                        System.out.println("[RECV] ACK" + ack);
                        int off = Math.floorMod(ack - base, seqSpace);
                        if (off < nextSeq - base) {          // ACK is inside the window
                            base += off + 1;                 // slide window past it
                            timer = System.currentTimeMillis();
                            System.out.println("[WINDOW] Window moved. Base = " + (base % seqSpace));
                        }
                    } else if (resp.startsWith("NACK")) {
                        int nack = Integer.parseInt(resp.substring(4));
                        System.out.println("[RECV] NACK" + nack);
                        System.out.println("[GBN] Going back to Frame " + nack);
                        int off = Math.floorMod(nack - base, seqSpace);
                        if (off < nextSeq - base) {          // go back to that frame
                            retransmit(out, frames, base + off, nextSeq);
                            timer = System.currentTimeMillis();
                        } else
                            System.out.println("[IGNORE] NACK outside current window.");
                    }
                    System.out.println();
                }

                // Window has room: send a new frame
                int seq = nextSeq % seqSpace;
                System.out.print("Enter data for Frame " + seq + " (or exit): ");
                String data = sc.nextLine();
                if (data.equalsIgnoreCase("exit")) {
                    out.println("exit");
                    return;
                }
                frames[seq] = data;
                out.println(seq + ":" + data);
                System.out.println("[SEND] Frame " + seq + " sent.");
                nextSeq++;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
