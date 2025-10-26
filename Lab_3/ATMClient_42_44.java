import java.io.*;
import java.net.*;
import java.util.Scanner;
import java.util.UUID;

public class ATMClient_42_44 {
    private static final String SERVER_IP = "10.33.26.225";
    private static final int SERVER_PORT = 4480;

    public static void main(String[] args) {
        try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                DataInputStream dis = new DataInputStream(socket.getInputStream());
                DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
                Scanner sc = new Scanner(System.in)) {

            System.out.println("Connected to ATM Server at " + SERVER_IP + ":" + SERVER_PORT);

            boolean authenticated = false;
            while (true) {
                if (!authenticated) {
                    System.out.print("Enter card number: ");
                    String cardNo = sc.nextLine();
                    System.out.print("Enter PIN: ");
                    String pin = sc.nextLine();

                    dos.writeUTF("AUTH:" + cardNo + ":" + pin);
                    String response = dis.readUTF();
                    System.out.println("Server: " + response);

                    if ("AUTH_OK".equals(response)) {
                        authenticated = true;
                    } else {
                        System.out.println("Authentication failed. Try again.");
                        continue;
                    }
                }

                System.out.println("\n==== ATM Menu ====");
                System.out.println("1. Check Balance");
                System.out.println("2. Withdraw");
                System.out.println("3. Exit");
                System.out.print("Choose an option: ");
                String choice = sc.nextLine();

                if ("1".equals(choice)) {
                    dos.writeUTF("BALANCE_REQ");
                    String response = dis.readUTF();
                    System.out.println("Server: " + response);
                } else if ("2".equals(choice)) {
                    System.out.print("Enter amount to withdraw: ");
                    String amount = sc.nextLine();
                    String txId = UUID.randomUUID().toString();
                    dos.writeUTF("WITHDRAW:" + txId + ":" + amount);
                    String response = dis.readUTF();
                    System.out.println("Server: " + response);
                } else if ("3".equals(choice)) {
                    dos.writeUTF("Exit");
                    System.out.println("Exiting...");
                    break;
                } else {
                    System.out.println("Invalid choice.");
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
