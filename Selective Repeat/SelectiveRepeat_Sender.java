import java.io.*;
import java.net.*;
import java.util.Scanner;

public class SelectiveRepeat_Sender{
    static final int PORT = 5000;
    static final int TIMEOUT_MS = 15000;

    // Send one frame again
    static void resend(PrintWriter out, String[] frames, int seq) {
        System.out.println("[RETRANSMIT] Frame " + seq);
        out.println(seq + ":" + frames[seq]);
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
            int window = seqSpace / 2;

            out.println("CONFIG:" + m);
            System.out.println("=================================\n"
                    + "   Selective Repeat Sender\n"
                    + "=================================");
            System.out.println("Sequence Bits = " + m);
            System.out.println("Sequence Numbers = 0 to " + maxSeq);
            System.out.println("Window Size = " + window);
            System.out.println("Retransmission Timeout = " + (TIMEOUT_MS / 1000) + " seconds\n");

            String[] frames = new String[seqSpace];
            boolean[] acked = new boolean[seqSpace];  // which frames are individually ACKed
            int base = 0;      // oldest unacknowledged frame
            int nextSeq = 0;   // next frame to send (both are absolute counters)

            while (true) {
                if (nextSeq >= base + window)
                    System.out.println("\n[WAIT] Window full. Waiting for ACK/NACK (timeout "
                            + (TIMEOUT_MS / 1000) + "s)...");
                long timer = System.currentTimeMillis();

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
                        System.out.println("[SR] Retransmitting unacknowledged frames of the window.");
                        for (int i = base; i < nextSeq; i++)
                            if (!acked[i % seqSpace])
                                resend(out, frames, i % seqSpace);
                        timer = System.currentTimeMillis();
                        System.out.println("[WAIT] Waiting again for ACK/NACK...");
                        continue;
                    }

                    if (resp == null || resp.equalsIgnoreCase("exit"))
                        return;

                    if (resp.startsWith("ACK")) {
                        int ack = Integer.parseInt(resp.substring(3));
                        System.out.println("[RECV] ACK" + ack);
                        if (Math.floorMod(ack - base, seqSpace) < nextSeq - base) {  // inside window
                            acked[ack] = true;
                            timer = System.currentTimeMillis();
                            while (base < nextSeq && acked[base % seqSpace]) {       // slide over ACKed frames
                                acked[base % seqSpace] = false;
                                base++;
                            }
                            System.out.println("[WINDOW] Base = " + (base % seqSpace)
                                    + " (frames in flight: " + (nextSeq - base) + ")");
                        } else
                            System.out.println("[IGNORE] ACK outside current window.");

                    } else if (resp.startsWith("NACK")) {
                        int nack = Integer.parseInt(resp.substring(4));
                        System.out.println("[RECV] NACK" + nack);
                        if (Math.floorMod(nack - base, seqSpace) < nextSeq - base && !acked[nack]) {
                            resend(out, frames, nack);                               // only that one frame
                            timer = System.currentTimeMillis();
                        } else
                            System.out.println("[IGNORE] NACK for frame not pending.");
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
                acked[seq] = false;
                out.println(seq + ":" + data);
                System.out.println("[SEND] Frame " + seq);
                nextSeq++;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
