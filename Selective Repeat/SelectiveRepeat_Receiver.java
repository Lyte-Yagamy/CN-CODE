import java.io.*;
import java.net.*;
import java.util.Scanner;

public class SelectiveRepeat_Receiver {
    static final int PORT = 5000;

    // Send an ACK, or pretend it was lost
    static void ack(PrintWriter out, boolean send, int seq, String note) {
        if (send) {
            out.println("ACK" + seq);
            System.out.println("[SEND] ACK" + seq + note);
        } else
            System.out.println("[LOST] ACK" + seq + " dropped. Not sent.");
    }

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(PORT);
             Scanner sc = new Scanner(System.in)) {

            System.out.println("=================================\n"
                    + "   Selective Repeat Receiver\n"
                    + "=================================");
            System.out.println("Waiting for sender...");
            Socket socket = server.accept();
            System.out.println("Sender connected!\n");

            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

            // Handshake: sender tells us the number of sequence bits
            String cfg = in.readLine();
            if (cfg == null || !cfg.startsWith("CONFIG:")) {
                System.out.println("Invalid handshake. Exiting.");
                return;
            }
            int m = Integer.parseInt(cfg.substring(7));
            int seqSpace = 1 << m;
            int maxSeq = seqSpace - 1;
            int window = seqSpace / 2;

            System.out.println("Sequence Bits = " + m);
            System.out.println("Sequence Numbers = 0 to " + maxSeq);
            System.out.println("Window Size = " + window + "\n");

            int base = 0;                         // first frame we still need to deliver
            String[] buffer = new String[seqSpace];  // frames received out of order

            while (true) {
                String msg = in.readLine();       // format "seq:data"
                if (msg == null || msg.equalsIgnoreCase("exit")) {
                    System.out.println("Sender disconnected.");
                    break;
                }

                int idx = msg.indexOf(':');
                int seq = Integer.parseInt(msg.substring(0, idx));
                String data = msg.substring(idx + 1);

                System.out.println("[RECV] Frame " + seq + " | Data: " + data);
                System.out.println("Receiver window: [" + base + " - " + ((base + window - 1) % seqSpace) + "]");
                System.out.print("Enter 1 = Accept, 0 = Reject, 2 = Frame lost (no reply), "
                        + "3 = Accept but ACK lost: ");
                String choice = sc.nextLine().trim();

                boolean inWindow = Math.floorMod(seq - base, seqSpace) < window;
                boolean inPrevWindow = Math.floorMod(base - 1 - seq, seqSpace) < window;
                boolean accept = choice.equals("1") || choice.equals("3");
                boolean sendAck = choice.equals("1");   // "3" = accepted but ACK lost

                if (choice.equals("2")) {
                    System.out.println("[LOST] Frame " + seq + " treated as lost. No reply sent.");

                } else if (accept && inWindow) {
                    buffer[seq] = data;
                    System.out.println("[ACCEPT] Frame " + seq);
                    ack(out, sendAck, seq, "");
                    while (buffer[base] != null) {      // deliver every frame that is now in order
                        System.out.println("[DELIVER] Frame " + base + " -> " + buffer[base]);
                        buffer[base] = null;
                        base = (base + 1) % seqSpace;
                    }

                } else if (accept && inPrevWindow) {
                    System.out.println("[DUPLICATE] Frame " + seq + " already delivered.");
                    ack(out, sendAck, seq, " (re-ACK)");

                } else if (accept) {
                    System.out.println("[IGNORE] Frame " + seq + " outside receiver window.");

                } else {
                    System.out.println("[REJECT] Frame " + seq);
                    out.println("NACK" + seq);
                    System.out.println("[SEND] NACK" + seq);
                }
                System.out.println();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
