import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

class TCPClient {

    public static void printMenu() {
        System.out.println("\n----- OLLAMA AI -----");
        System.out.println("1. Change model");
        System.out.println("2. Chat");
        System.out.println("3. Exit");
        System.out.print("Choose an option: ");
    }

    public static void main() throws Exception {
        String serverName = "localhost";
        int port = 1234;

        BufferedReader keyboardInput = new BufferedReader(new InputStreamReader(System.in));
        Socket clientSocket = new Socket(serverName, port);

        System.out.println("Remote port: " + clientSocket.getPort());
        System.out.println("Local port: " + clientSocket.getLocalPort());

        DataOutputStream outToServer = new DataOutputStream(clientSocket.getOutputStream());
        BufferedReader fromServer = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));

        String choice = "";

        while (!choice.equals("3")) {
            printMenu();
            choice = keyboardInput.readLine().trim();

            switch (choice) {
                case "1" -> {
                    System.out.print("Enter new model (gemma4, llama3.2, qwen3.5): ");
                    String model = keyboardInput.readLine().trim();
                    outToServer.write(("MODEL:" + model + "\n").getBytes(StandardCharsets.UTF_8));

                    String response = fromServer.readLine();
                    System.out.println("Server response: " + response);
                }

                case "2" -> {
                    System.out.print("Enter a phrase: ");
                    String prompt = keyboardInput.readLine();
                    outToServer.write(("CHAT:" + prompt + "\n").getBytes(StandardCharsets.UTF_8));

                    String response = fromServer.readLine();

                    if (response != null)
                        System.out.println("Server response:\n" + response.replace("\\n", "\n"));
                }

                case "3" -> {
                    outToServer.write("EXIT\n".getBytes(StandardCharsets.UTF_8));
                    System.out.println("Disconnecting...");
                }

                default -> System.out.println("Invalid option. Enter 1, 2, or 3.");
            }
        }

        clientSocket.close();
    }
}
