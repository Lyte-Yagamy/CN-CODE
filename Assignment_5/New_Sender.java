import java.io.*;
import java.net.*;
import java.util.Scanner;

public class New_Sender {

    // Wait for a reply to the current frame.
    // Returns "ACK", "NACK", "TIMEOUT", or null if the receiver disconnected.
    static String waitForReply(BufferedReader in, int seq) throws IOException {
        while (true) {
            try {
                String r = in.readLine();
                if (r == null) return null;
                if (r.equals("ACK" + seq)) return "ACK";
                if (r.equals("NACK" + seq)) return "NACK";
                System.out.println("[RECV] Ignoring stale response: " + r);
            } catch (SocketTimeoutException e) {
                return "TIMEOUT";
            }
        }
    }

    public static void main(String[] args) {
        String host = (args.length >= 1) ? args[0] : "localhost";
        int port = (args.length >= 2) ? Integer.parseInt(args[1]) : 8080;

        System.out.println("[INFO] Attempting to connect to " + host + ":" + port + " ...");

        try (Socket socket = new Socket(host, port);
             Scanner scanner = new Scanner(System.in)) {

            socket.setSoTimeout(15000); // ACK timeout = 15 seconds
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            System.out.println("[INFO] Connected to Receiver.");
            System.out.println("[INFO] ACK timeout set to 15s.\n");

            int seq = 0;          // sequence number: 0, 1, 0, 1, ...
            int frame = 0;        // frame counter (just for display)
            String last = null;   // last bit sent

            while (true) {
                // 1. Read and check the data bit
                System.out.print("Enter data bit to send (0 or 1): ");
                String data = scanner.nextLine().trim();

                if (!data.equals("0") && !data.equals("1")) {
                    System.out.println("[ERROR] Invalid input: only \"0\" or \"1\" is allowed.");
                    continue;
                }
                if (last == null && !data.equals("0")) {
                    System.out.println("[ERROR] Protocol violation: the first bit sent must be 0.");
                    continue;
                }
                if (data.equals(last)) {
                    System.out.println("[ERROR] Duplicate: you entered the same bit (" + data +
                            ") twice in a row. Enter the opposite bit for a new frame.");
                    continue;
                }
                last = data;
                frame++;

                // 2. Send until we get an ACK
                while (true) {
                    out.println(seq + ":" + data);
                    System.out.println("[SEND] Frame #" + frame + "  [Seq=" + seq + "]  Data: " + data);

                    String reply = waitForReply(in, seq);

                    if (reply == null) {
                        System.out.println("[INFO] Receiver disconnected.");
                        return;
                    }
                    if (reply.equals("ACK")) {
                        System.out.println("[RECV] ACK" + seq + " received - frame delivered.\n");
                        seq = 1 - seq; // flip 0 <-> 1
                        break;
                    }
                    if (reply.equals("NACK"))
                        System.out.println("[RECV] NACK" + seq + " received - retransmitting automatically...\n");
                    else
                        System.out.println("[WARN] Timeout - retransmitting frame #" + frame +
                                " [Seq=" + seq + "] automatically...\n");
                }
            }

        } catch (ConnectException e) {
            System.out.println("[ERROR] Could not connect. Make sure the Receiver is running first.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
