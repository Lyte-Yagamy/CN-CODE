import java.io.*;
import java.net.*;

public class CalculatorServer {
    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(5001)) {
            System.out.println("Calculator server listening on port 5001");
            Socket socket = server.accept();
            DataInputStream in = new DataInputStream(socket.getInputStream());
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());

            while (true) {
                String mode = in.readUTF();
                if (mode.equalsIgnoreCase("Q")) break;

                try {
                    double result;
                    if (mode.equalsIgnoreCase("A")) {
                        double a = in.readDouble();
                        double b = in.readDouble();
                        String op = in.readUTF();
                        switch (op) {
                            case "+": result = a + b; break;
                            case "-": result = a - b; break;
                            case "*": result = a * b; break;
                            case "/":
                                if (b == 0) throw new ArithmeticException("Division by zero");
                                result = a / b;
                                break;
                            default: throw new IllegalArgumentException("Invalid operator");
                        }
                    } else if (mode.equalsIgnoreCase("T")) {
                        String op = in.readUTF().toLowerCase();
                        double rad = Math.toRadians(in.readDouble());
                        switch (op) {
                            case "sin": result = Math.sin(rad); break;
                            case "cos": result = Math.cos(rad); break;
                            case "tan":
                                if (Math.abs(Math.cos(rad)) < 1e-12)
                                    throw new ArithmeticException("Tangent undefined at this angle");
                                result = Math.tan(rad);
                                break;
                            default: throw new IllegalArgumentException("Invalid trig function");
                        }
                    } else {
                        throw new IllegalArgumentException("Invalid calculator mode");
                    }
                    out.writeBoolean(true);
                    out.writeUTF(String.valueOf(result));
                    System.out.println("Result calculated on server: " + result);
                } catch (ArithmeticException | IllegalArgumentException e) {
                    out.writeBoolean(false);
                    out.writeUTF(e.getMessage());
                }
            }
        } catch (EOFException e) {
            System.out.println("Client disconnected.");
        } catch (Exception e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }
}
