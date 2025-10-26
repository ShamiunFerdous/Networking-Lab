import java.io.*;
import java.net.*;
import java.util.*;

public class Fileserver_42_44 {
    private static final int PORT = 5000;
    private static final String FILE_DIR = "server_files";

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server started on port " + PORT);

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("Client connected: " + socket.getInetAddress());

                new Thread(new ClientHandler(socket)).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    static class ClientHandler implements Runnable {
        private Socket socket;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (
                DataInputStream dis = new DataInputStream(socket.getInputStream());
                DataOutputStream dos = new DataOutputStream(socket.getOutputStream())
            ) {
                while (true) {
                    String command = dis.readUTF();

                    if (command.equalsIgnoreCase("EXIT")) {
                        System.out.println("Client disconnected.");
                        break;
                    } else if (command.equalsIgnoreCase("LIST")) {
                        sendFileList(dos);
                    } else if (command.equalsIgnoreCase("DOWNLOAD")) {
                        String fileName = dis.readUTF();
                        sendFile(dos, fileName);
                    } else {
                        dos.writeUTF("UNKNOWN_COMMAND");
                    }
                }
            } catch (IOException e) {
                System.out.println("Client disconnected abruptly.");
            }
        }

        private void sendFileList(DataOutputStream dos) throws IOException {
            File folder = new File(FILE_DIR);
            File[] files = folder.listFiles();
            if (files == null) files = new File[0];

            dos.writeInt(files.length);
            for (File file : files) {
                dos.writeUTF(file.getName());
                dos.writeLong(file.length());
            }
        }

        private void sendFile(DataOutputStream dos, String fileName) throws IOException {
            File file = new File(FILE_DIR, fileName);
            if (file.exists() && file.isFile()) {
                dos.writeBoolean(true);
                dos.writeLong(file.length());

                FileInputStream fis = new FileInputStream(file);
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    dos.write(buffer, 0, bytesRead);
                }
                fis.close();
            } else {
                dos.writeBoolean(false);
            }
        }
    }
}
