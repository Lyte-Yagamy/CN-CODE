import java.net.*;
import java.util.*;

public class DnsLookup {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("DNS Lookup (enter a domain name or an IP address, 'exit' to quit)\n");

        while (true) {
            System.out.print("Enter domain / IP: ");
            String input = sc.nextLine().trim();
            if (input.equalsIgnoreCase("exit")) break;
            if (input.isEmpty()) continue;

            boolean v4 = input.matches("\\d{1,3}(\\.\\d{1,3}){3}");
            boolean v6 = input.contains(":") && input.matches("[0-9a-fA-F:.]+");

            try {
                if (v4 || v6) {   // reverse lookup: IP -> hostname
                    if (v4 && Arrays.stream(input.split("\\.")).anyMatch(p -> Integer.parseInt(p) > 255)) {
                        System.out.println("[ERROR] Invalid IPv4 address.\n");
                        continue;
                    }
                    String host = InetAddress.getByName(input).getCanonicalHostName();
                    if (host.equals(input))
                        System.out.println("[RESULT] No hostname (PTR record) found for " + input + "\n");
                    else
                        System.out.println("[RESULT] IP Address : " + input + "\n         Hostname   : " + host + "\n");
                } else {   // forward lookup: hostname -> IP addresses
                    System.out.println("[RESULT] Domain : " + input);
                    for (InetAddress a : InetAddress.getAllByName(input))
                        System.out.println("         " + (a.getAddress().length == 4 ? "IPv4" : "IPv6")
                                + " address : " + a.getHostAddress());
                    System.out.println();
                }
            } catch (UnknownHostException e) {
                System.out.println("[ERROR] Could not resolve '" + input + "' (unknown host or no DNS record).\n");
            }
        }
        System.out.println("Program ended.");
    }
}
