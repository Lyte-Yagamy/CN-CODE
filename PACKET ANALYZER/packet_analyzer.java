import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

public class packet_analyzer {

    static int u8(byte[] b, int o)   { return b[o] & 0xFF; }
    static int u16(byte[] b, int o)  { return (u8(b, o) << 8) | u8(b, o + 1); }
    static long u32(byte[] b, int o) { return ((long) u16(b, o) << 16) | u16(b, o + 2); }
    static String hex(int v, int w)  { return String.format("0x%0" + w + "x", v); }
    static String ip(byte[] b, int o) { return u8(b, o) + "." + u8(b, o + 1) + "." + u8(b, o + 2) + "." + u8(b, o + 3); }
    static void row(String label, Object value) { System.out.printf("  %-16s: %s%n", label, value); }

    static String mac(byte[] b, int o) {
        String s = "";
        for (int i = 0; i < 6; i++) s += String.format(i < 5 ? "%02x:" : "%02x", u8(b, o + i));
        return s;
    }

    static String tcpFlags(int f) {
        String[] n = {"FIN", "SYN", "RST", "PSH", "ACK", "URG"};
        String s = "";
        for (int i = 0; i < 6; i++) if ((f & (1 << i)) != 0) s += n[i] + " ";
        return s.trim();
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("\nEnter pcap file name (or 'exit' to quit): ");
            String file = sc.nextLine().trim().replace("\"", "");
            if (file.isEmpty()) continue;
            if (file.equalsIgnoreCase("exit")) break;

            if (!Files.isRegularFile(Paths.get(file))) {
                System.out.println("[ERROR] File not found: " + file);
                continue;
            }

            System.out.print("Number of packets to display in detail: ");
            int show;
            try {
                show = Integer.parseInt(sc.nextLine().trim());
                if (show < 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Please enter a non-negative whole number.");
                continue;
            }

            try {   // a bad file should not end the program
                analyze(file, show);
            } catch (IOException e) {
                System.out.println("[ERROR] Could not read file: " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("[ERROR] Malformed capture: " + e);
            }
        }
        System.out.println("Analyzer closed.");
    }

    // analyzes one pcap file; counters are local, so they reset for every file
    static void analyze(String file, int show) throws IOException {
        byte[] all = Files.readAllBytes(Paths.get(file));
        if (all.length < 24) {
            System.out.println("[ERROR] File too small.");
            return;
        }

        ByteBuffer bb = ByteBuffer.wrap(all);   // big endian by default
        int magic = bb.getInt(0);
        if (magic == 0xd4c3b2a1 || magic == 0x4d3cb2a1) {
            bb.order(ByteOrder.LITTLE_ENDIAN);
        } else if (magic != 0xa1b2c3d4 && magic != 0xa1b23c4d) {
            System.out.println("[ERROR] Not a pcap file. In Wireshark use File > Save As > Wireshark/tcpdump - pcap.");
            return;
        }
        if (bb.getInt(20) != 1) {
            System.out.println("[ERROR] Not an Ethernet capture.");
            return;
        }

        int pos = 24, total = 0, nIp = 0, nIp6 = 0, nArp = 0, nOther = 0, nTcp = 0, nUdp = 0, nIcmp = 0;

        while (pos + 16 <= all.length) {
            int capLen = bb.getInt(pos + 8);
            int start = pos + 16;
            if (capLen < 0 || start + capLen > all.length) break;
            byte[] p = Arrays.copyOfRange(all, start, start + capLen);
            pos = start + capLen;
            total++;
            boolean print = total <= show;

            if (print)
                System.out.println("\n========== Packet " + total + " (" + capLen + " bytes) ==========");
            if (capLen < 14) { nOther++; continue; }

            // ---------- 1. Ethernet ----------
            int type = u16(p, 12);
            String typeName = type == 0x0800 ? "IPv4" : type == 0x0806 ? "ARP" : type == 0x86DD ? "IPv6" : "Other";
            if (print) {
                System.out.println("[Ethernet II]");
                row("Destination MAC", mac(p, 0));
                row("Source MAC", mac(p, 6));
                row("EtherType", hex(type, 4) + " (" + typeName + ")");
            }
            if (type == 0x0806) { nArp++; continue; }

            // ---------- 2. IP (v4 or v6) ----------
            boolean v6 = type == 0x86DD;
            if (v6 ? (capLen < 54) : (type != 0x0800 || capLen < 34)) { nOther++; continue; }
            if (v6) nIp6++; else nIp++;

            int ihl = v6 ? 40 : (u8(p, 14) & 15) * 4;   // IPv6 header is always 40 bytes
            if (ihl < 20) continue;
            int l4 = 14 + ihl;
            int proto = u8(p, v6 ? 20 : 23);
            String protoName = proto == 6 ? "TCP" : proto == 17 ? "UDP"
                    : proto == (v6 ? 58 : 1) ? (v6 ? "ICMPv6" : "ICMP") : "Other";

            if (print && v6) {
                System.out.println("[IPv6]");
                row("Version", u8(p, 14) >> 4);
                row("Payload length", u16(p, 18));
                row("Next Header", proto + " (" + protoName + ")");
                row("Hop Limit", u8(p, 21));
            } else if (print) {
                int flags = u16(p, 20) >> 13;
                System.out.println("[IPv4]");
                row("Version", u8(p, 14) >> 4);
                row("Header length", ihl + " bytes");
                row("Type of service", hex(u8(p, 15), 2));
                row("Total length", u16(p, 16));
                row("Identification", hex(u16(p, 18), 4) + " (" + u16(p, 18) + ")");
                row("Flags", "DF=" + ((flags >> 1) & 1) + " MF=" + (flags & 1));
                row("Fragment offset", u16(p, 20) & 0x1FFF);
                row("TTL", u8(p, 22));
                row("Protocol", proto + " (" + protoName + ")");
                row("Header checksum", hex(u16(p, 24), 4));
                row("Source IP", ip(p, 26));
                row("Destination IP", ip(p, 30));
            }

            // ---------- 3. TCP / UDP / ICMP ----------
            if (proto == 6 && capLen >= l4 + 20) {
                nTcp++;
                int dataOff = (u8(p, l4 + 12) >> 4) * 4, fl = u8(p, l4 + 13);
                if (print) {
                    System.out.println("[TCP]");
                    row("Source port", u16(p, l4));
                    row("Destination port", u16(p, l4 + 2));
                    row("Sequence number", u32(p, l4 + 4));
                    row("Ack number", u32(p, l4 + 8));
                    row("Header length", dataOff + " bytes");
                    row("Flags", hex(fl, 3) + " (" + tcpFlags(fl) + ")");
                    row("Window size", u16(p, l4 + 14));
                    row("Checksum", hex(u16(p, l4 + 16), 4));
                    row("Urgent pointer", u16(p, l4 + 18));
                    row("Payload", (v6 ? Math.max(0, u16(p, 18) - dataOff) : u16(p, 16) - ihl - dataOff) + " bytes");
                }
            } else if (proto == 17 && capLen >= l4 + 8) {
                nUdp++;
                int len = u16(p, l4 + 4);
                if (print) {
                    System.out.println("[UDP]");
                    row("Source port", u16(p, l4));
                    row("Destination port", u16(p, l4 + 2));
                    row("Length", len + " bytes");
                    row("Checksum", hex(u16(p, l4 + 6), 4));
                    row("Payload", (len - 8) + " bytes");
                }
            } else if (!v6 && proto == 1 && capLen >= l4 + 2) {
                nIcmp++;
                if (print) {
                    System.out.println("[ICMP]");
                    row("Type", u8(p, l4) + "  Code: " + u8(p, l4 + 1));
                }
            }
        }

        System.out.printf("%n================ Summary ================%n"
                + "File            : %s%nTotal packets   : %d%nIPv4 packets    : %d%nIPv6 packets    : %d%n"
                + "  TCP (v4 + v6) : %d%n  UDP (v4 + v6) : %d%n  ICMP (v4)     : %d%n"
                + "ARP packets     : %d%nOther packets   : %d%n",
                file, total, nIp, nIp6, nTcp, nUdp, nIcmp, nArp, nOther);
    }
}
