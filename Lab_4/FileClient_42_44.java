import java.io.*;
import java.net.*;
import java.util.Scanner;

public class FileClient_42_44{
    private static final String SERVER_ADDRESS = "10.221.102.120";
    private static final int PORT = 5000;

    public static void main(String[] args) {
        try (
            Socket socket = new Socket(SERVER_ADDRESS, PORT);
            DataInputStream dis = new DataInputStream(socket.getInputStream());
            DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
            Scanner scanner = new Scanner(System.in)
        ) {
            while (true) {
                System.out.println("\n1. List files");
                System.out.println("2. Download file");
                System.out.println("3. Exit");
                System.out.print("Choose: ");
                String choice = scanner.nextLine();

                if (choice.equals("3")) {
                    dos.writeUTF("EXIT");
                    break;
                } else if (choice.equals("1")) {
                    dos.writeUTF("LIST");
                    int fileCount = dis.readInt();
                    System.out.println("\nAvailable files:");
                    for (int i = 0; i < fileCount; i++) {
                        String fileName = dis.readUTF();
                        long fileSize = dis.readLong();
                        System.out.println((i + 1) + ". " + fileName + " (" + fileSize + " bytes)");
                    }
                } else if (choice.equals("2")) {
                    System.out.print("Enter file name to download: ");
                    String fileName = scanner.nextLine();

                    dos.writeUTF("DOWNLOAD");
                    dos.writeUTF(fileName);

                    boolean exists = dis.readBoolean();
                    if (exists) {
                        long fileSize = dis.readLong();
                        FileOutputStream fos = new FileOutputStream("downloaded_" + fileName);

                        byte[] buffer = new byte[4096];
                        int bytesRead;
                        long totalRead = 0;
                        while (totalRead < fileSize && (bytesRead = dis.read(buffer)) != -1) {
                            fos.write(buffer, 0, bytesRead);
                            totalRead += bytesRead;
                        }
                        fos.close();

                        System.out.println("File downloaded successfully as downloaded_" + fileName);
                    } else {
                        System.out.println("File not found on server.");
                    }
                } else {
                    System.out.println("Invalid choice. Try again.");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
