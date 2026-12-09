import java.io.*;
import java.net.*;
import java.util.Scanner;

public class gbn_receiver {
    static final int PORT = 5000;

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(PORT);
             Scanner sc = new Scanner(System.in)) {

            System.out.println("=================================\n"
                    + "      Go-Back-N Receiver\n"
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
            int window = seqSpace - 1;

            System.out.println("Sequence Bits = " + m);
            System.out.println("Sequence Numbers = 0 to " + maxSeq);
            System.out.println("Window Size = " + window + "\n");

            int expected = 0;  // the only frame number we will accept

            while (true) {
                String line = in.readLine();               // format "seq:data"
                if (line == null || line.equalsIgnoreCase("exit")) {
                    System.out.println("Sender disconnected.");
                    break;
                }

                int idx = line.indexOf(':');
                int seq = Integer.parseInt(line.substring(0, idx));
                String data = line.substring(idx + 1);

                System.out.println("[RECV] Frame " + seq + " | Data: " + data);
                System.out.println("Expected Frame = " + expected);
                System.out.print("Enter 1 = Accept, 0 = Reject, 2 = Frame lost (no reply), "
                        + "3 = Accept but ACK lost: ");
                String choice = sc.nextLine().trim();

                if (choice.equals("2")) {
                    System.out.println("[LOST] Frame " + seq + " treated as lost. No reply sent.");
                } else if ((choice.equals("1") || choice.equals("3")) && seq == expected) {
                    System.out.println("[ACCEPT] Frame " + seq);
                    expected = (expected + 1) % seqSpace;
                    if (choice.equals("1")) {
                        out.println("ACK" + seq);
                        System.out.println("[SEND] ACK" + seq);
                    } else {
                        System.out.println("[LOST] ACK" + seq + " dropped. Not sent.");
                    }
                } else {
                    System.out.println("[REJECT] Frame " + seq);
                    out.println("NACK" + expected);
                    System.out.println("[SEND] NACK" + expected);
                }
                System.out.println();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
