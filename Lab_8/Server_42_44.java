import java.io.*;
import java.net.*;
import java.util.*;

public class Server_42_44 {
    public static void main(String[] args) {
        try {
            ServerSocket ss = new ServerSocket(1992);
            System.out.println("The server started on port 1992");
            Socket s = ss.accept();
            System.out.println("Client connected: " + s.getInetAddress());

            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            PrintWriter out = new PrintWriter(s.getOutputStream(), true);
            Random rand = new Random();

            int N = Integer.parseInt(in.readLine());
            System.out.println("\nServer ready for " + N + " rounds.");

            
            Set<String> receivedPackets = new HashSet<>();
            String lastInOrderPacket = ""; // Track last in-order packet for duplicate ACKs
            int expectedPacketNum = 1;

            String roundLine;
            while ((roundLine = in.readLine()) != null) {
                String packetsLine = in.readLine();
                if (packetsLine == null) break;

                int roundNum = Integer.parseInt(roundLine);
                String[] packets = packetsLine.split(",");
                System.out.println("\n===== Round " + roundNum + " =====");
                System.out.println("Received packets: " + Arrays.toString(packets));

                for (int i = 0; i < packets.length; i++) {
                    
                    int delay = rand.nextInt(3000);
                    Thread.sleep(delay);

                    String packet = packets[i];
                    
                    // Extract packet number
                    int packetNum = Integer.parseInt(packet.replace("pkt", ""));
                    
                    // Simulate packet loss: 10% chance to drop packet (no ACK sent)
                    if (rand.nextInt(100) < 10 && packetNum > 2) {
                        System.out.println("*** Simulated packet loss for " + packet + " (no ACK sent) ***");
                        continue; // Skip sending ACK - will trigger duplicate ACKs for subsequent packets
                    }
                    
                    if (receivedPackets.contains(packet)) {
                        // Duplicate packet received - send duplicate ACK
                        String ack = "ACK:" + packet;
                        out.println(ack);
                        System.out.println("Retransmit ACK: " + ack + " after " + delay + "ms delay");
                    } else if (packetNum == expectedPacketNum) {
                        // In-order packet - send ACK and update expected
                        receivedPackets.add(packet);
                        lastInOrderPacket = packet;
                        expectedPacketNum++;
                        String ack = "ACK:" + packet;
                        out.println(ack);
                        System.out.println("Sent " + ack + " after " + delay + "ms delay");
                    } else {
                        // Out-of-order packet - send duplicate ACK for last in-order packet
                        receivedPackets.add(packet);
                        if (!lastInOrderPacket.isEmpty()) {
                            String ack = "ACK:" + lastInOrderPacket;
                            out.println(ack);
                            System.out.println("Out-of-order pkt" + packetNum + " - Duplicate ACK: " + ack + " after " + delay + "ms delay");
                        } else {
                            // No previous packet yet, send ACK for current
                            String ack = "ACK:" + packet;
                            out.println(ack);
                            System.out.println("Sent " + ack + " after " + delay + "ms delay");
                        }
                    }
                }
            }

            s.close();
            ss.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}