import java.io.*;
import java.net.*;
import java.util.Scanner;

public class CalculatorClient {
    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        Scanner sc = new Scanner(System.in);

        try (Socket socket = new Socket(host, 5001);
             DataInputStream in = new DataInputStream(socket.getInputStream());
             DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {

            while (true) {
                System.out.print("Choose A (arithmetic), T (trigonometry), or Q (quit): ");
                String mode = sc.nextLine().trim().toUpperCase();

                if (mode.equals("Q")) {
                    out.writeUTF(mode);
                    break;
                } else if (mode.equals("A")) {
                    System.out.print("Enter first number: ");
                    double a = Double.parseDouble(sc.nextLine());
                    System.out.print("Enter operator (+, -, *, /): ");
                    String op = sc.nextLine().trim();
                    System.out.print("Enter second number: ");
                    double b = Double.parseDouble(sc.nextLine());
                    out.writeUTF(mode);
                    out.writeDouble(a);
                    out.writeDouble(b);
                    out.writeUTF(op);
                } else if (mode.equals("T")) {
                    System.out.print("Enter function (sin, cos, tan): ");
                    String op = sc.nextLine().trim();
                    System.out.print("Enter angle in degrees: ");
                    double degrees = Double.parseDouble(sc.nextLine());
                    out.writeUTF(mode);
                    out.writeUTF(op);
                    out.writeDouble(degrees);
                } else {
                    System.out.println("Choose A, T, or Q.");
                    continue;
                }

                boolean success = in.readBoolean();
                String response = in.readUTF();
                System.out.println((success ? "Result from server: " : "Server error: ") + response);
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("Client error: " + e.getMessage());
        }
    }
}