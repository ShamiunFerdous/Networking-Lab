import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ATMServer_42_44 {
    private static final int PORT = 4480;
    private static final String ACCOUNTS_FILE = "accounts.txt";
    private static final String TRANSACTIONS_FILE = "transactions.txt";

    private static Map<String, Account> accounts = new ConcurrentHashMap<>();
    private static Set<String> processedTxns = Collections.synchronizedSet(new HashSet<>());

    public static void main(String[] args) {
        loadAccounts();
        loadTransactions();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("ATM Server started on port " + PORT);

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("New client connected: " + socket);
                new ClientHandler(socket).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void loadAccounts() {
        try (BufferedReader br = new BufferedReader(new FileReader(ACCOUNTS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length == 3) {
                    String cardNo = parts[0].trim();
                    String pin = parts[1].trim();
                    int balance = Integer.parseInt(parts[2].trim());
                    accounts.put(cardNo, new Account(cardNo, pin, balance));
                }
            }
            System.out.println("Accounts loaded: " + accounts.keySet());
        } catch (IOException e) {
            System.out.println("No accounts file found. Starting empty.");
        }
    }

    private static void loadTransactions() {
        try (BufferedReader br = new BufferedReader(new FileReader(TRANSACTIONS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                processedTxns.add(line.trim());
            }
            System.out.println("Loaded transactions: " + processedTxns.size());
        } catch (IOException e) {
            System.out.println("No transaction file found. Starting fresh.");
        }
    }

    private static synchronized void saveAccounts() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(ACCOUNTS_FILE))) {
            for (Account acc : accounts.values()) {
                bw.write(acc.cardNo + "," + acc.pin + "," + acc.balance);
                bw.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static synchronized void saveTransactionId(String txId) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(TRANSACTIONS_FILE, true))) {
            bw.write(txId);
            bw.newLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    static class Account {
        String cardNo;
        String pin;
        int balance;

        Account(String cardNo, String pin, int balance) {
            this.cardNo = cardNo;
            this.pin = pin;
            this.balance = balance;
        }
    }

    static class ClientHandler extends Thread {
        private Socket socket;
        private DataInputStream dis;
        private DataOutputStream dos;
        private boolean authenticated = false;
        private String currentCard = null;
        private boolean hasWithdrawn = false;

        ClientHandler(Socket socket) throws IOException {
            this.socket = socket;
            this.dis = new DataInputStream(socket.getInputStream());
            this.dos = new DataOutputStream(socket.getOutputStream());
        }

        @Override
        public void run() {
            try {
                while (true) {
                    String msg = dis.readUTF();
                    System.out.println("Received: " + msg);

                    if ("Exit".equalsIgnoreCase(msg)) {
                        System.out.println("Client disconnected: " + socket);
                        socket.close();
                        break;
                    }

                    String[] parts = msg.split(":");
                    String command = parts[0];

                    switch (command) {
                        case "AUTH":
                            handleAuth(parts);
                            break;
                        case "BALANCE_REQ":
                            handleBalance();
                            break;
                        case "WITHDRAW":
                            handleWithdraw(parts);
                            break;
                        default:
                            dos.writeUTF("UNKNOWN_COMMAND");
                    }
                }
            } catch (IOException e) {
                System.out.println("Connection closed: " + socket);
            }
        }

        private void handleAuth(String[] parts) throws IOException {
            if (parts.length != 3) {
                dos.writeUTF("AUTH_FAIL");
                return;
            }
            String cardNo = parts[1];
            String pin = parts[2];

            Account acc = accounts.get(cardNo);
            if (acc != null && acc.pin.equals(pin)) {
                authenticated = true;
                currentCard = cardNo;
                hasWithdrawn = false;
                dos.writeUTF("AUTH_OK");
            } else {
                dos.writeUTF("AUTH_FAIL");
            }
        }

        private void handleBalance() throws IOException {
            if (!authenticated) {
                dos.writeUTF("AUTH_REQUIRED");
                return;
            }
            Account acc = accounts.get(currentCard);
            dos.writeUTF("BALANCE_RES:" + acc.balance);
        }

        private void handleWithdraw(String[] parts) throws IOException {
            if (!authenticated) {
                dos.writeUTF("AUTH_REQUIRED");
                return;
            }
            if (hasWithdrawn) {
                dos.writeUTF("WITHDRAW_LIMIT_REACHED");
                return;
            }
            if (parts.length != 3) {
                dos.writeUTF("INVALID_COMMAND");
                return;
            }

            String txId = parts[1];
            int amount = Integer.parseInt(parts[2]);

            if (processedTxns.contains(txId)) {
                dos.writeUTF("DUPLICATE_REQUEST");
                return;
            }

            Account acc = accounts.get(currentCard);

            synchronized (acc) {
                if (acc.balance >= amount) {
                    acc.balance -= amount;
                    processedTxns.add(txId);
                    saveAccounts();
                    saveTransactionId(txId);
                    dos.writeUTF("WITHDRAW_OK New Balance: " + acc.balance);
                    hasWithdrawn = true;
                } else {
                    processedTxns.add(txId);
                    saveTransactionId(txId);
                    dos.writeUTF("INSUFFICIENT_FUNDS");
                    hasWithdrawn = true;
                }
            }
        }
    }

}
