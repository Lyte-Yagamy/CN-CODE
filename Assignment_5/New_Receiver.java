import java.io.*;
import java.net.*;
import java.util.Scanner;

public class New_Receiver {

    static void printLocalAddresses(int port) {
        System.out.println("[INFO] Reachable at:");
        System.out.println("         localhost:" + port + "   (same machine)");
        try (DatagramSocket s = new DatagramSocket()) {
            s.connect(InetAddress.getByName("8.8.8.8"), 80);
            System.out.println("         " + s.getLocalAddress().getHostAddress() + ":" + port
                    + "   (other devices on this network)");
        } catch (Exception e) {
            // no network: just skip the LAN address
        }
        System.out.println();
    }

    public static void main(String[] args) {
        int port = (args.length >= 1) ? Integer.parseInt(args[0]) : 8080;

        try (ServerSocket serverSocket = new ServerSocket(port);
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("[INFO] Receiver started on port " + port + ". Waiting for sender...");
            printLocalAddresses(port);
            Socket socket = serverSocket.accept();
            System.out.println("[INFO] Sender connected.\n");

            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

            int expected = 0;  // sequence number we are waiting for
            int frame = 0;     // number of frames accepted so far

            while (true) {
                String msg = in.readLine();            // format "seq:data", e.g. "0:1"
                if (msg == null) {
                    System.out.println("[INFO] Sender disconnected.");
                    break;
                }
                int seq = msg.charAt(0) - '0';
                String data = msg.substring(2);

                if (seq == expected) {
                    // New frame (or a retransmission after our NACK): ask the user
                    System.out.println("[RECV] Frame #" + (frame + 1) + "  [Seq=" + seq + "]  Data: " + data);
                    System.out.print("[USER] Enter ACK (1 = Accept, 0 = Reject): ");

                    if (scanner.nextLine().equals("1")) {
                        out.println("ACK" + seq);
                        System.out.println("[SEND] ACK" + seq + " sent.\n");
                        expected = 1 - expected; // flip 0 <-> 1
                        frame++;
                    } else {
                        out.println("NACK" + seq);
                        System.out.println("[SEND] NACK" + seq + " sent.\n");
                    }
                } else {
                    // Old frame again: our ACK was lost, so just re-send it
                    System.out.println("[RECV] Duplicate of frame #" + frame + " [Seq=" + seq +
                            "] - sender timed out earlier.");
                    System.out.println("[SEND] Re-sending ACK" + seq + " automatically.\n");
                    out.println("ACK" + seq);
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
