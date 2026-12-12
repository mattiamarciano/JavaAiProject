package client;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

class TCPClient {
    public static void printMenu() {
        System.out.println("----- OLLAMA AI -----");
        System.out.println("1. Change model");
        System.out.println("2. Chat");
        System.out.println("3. Exit");
        System.out.print("Choose an option: ");
    }

    public static void main(String[] args) throws Exception {
        var serverName = "localhost";
        var port = 1234;

        var keyboardInput = new BufferedReader(new InputStreamReader(System.in));
        var clientSocket = new Socket(serverName, port);

        System.out.println("Remote port: " + clientSocket.getPort());
        System.out.println("Local port: " + clientSocket.getLocalPort());

        var outToServer = new DataOutputStream(clientSocket.getOutputStream());
        var fromServer = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));
        var choice = "";

        do {
            TCPClient.printMenu();
            choice = keyboardInput.readLine();

            if (choice == null)
                break;

            choice = choice.trim();

            switch (choice) {
                case "1" -> {
                    System.out.println("Enter new model (gemma4, llama3.2, qwen3.5): ");
                    String model = keyboardInput.readLine().trim();
                    outToServer.write(("MODEL:" + model + "\n").getBytes(StandardCharsets.UTF_8));

                    String response = fromServer.readLine();
                    System.out.println("Server response: " + response);
                }

                case "2" -> {
                    System.out.print("Enter a phrase: ");
                    String prompt = keyboardInput.readLine();
                    outToServer.write(("CHAT:" + prompt + "\n").getBytes(StandardCharsets.UTF_8));

                    var response = fromServer.readLine();

                    if (response != null)
                        System.out.println("Server response:\n" + response.replace("\\n", "\n"));
                }

                case "3" -> {
                    outToServer.write("EXIT\n".getBytes(StandardCharsets.UTF_8));
                    System.out.println("Disconnecting...");
                }

                default ->
                        System.out.println("Invalid option. Enter 1, 2, or 3.");
            }

        } while (!choice.equals("3"));

        clientSocket.close();
    }
}
