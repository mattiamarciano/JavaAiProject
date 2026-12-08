import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

class TCPServer {
    public static void main() throws Exception {
        var port = 1234;
        var ollama = new Ollama();

        var listeningSocket = new ServerSocket(port);
        System.out.println("Server listening on port " + port);

        var connectionSocket = listeningSocket.accept();
        System.out.println("Client connected.");

        var fromClient = new BufferedReader(
                new InputStreamReader(connectionSocket.getInputStream(), StandardCharsets.UTF_8));
        var toClient = new DataOutputStream(
                connectionSocket.getOutputStream());

        String request;

        while ((request = fromClient.readLine()) != null) {
            if (request.equals("EXIT"))
                break;

            else if (request.startsWith("MODEL:")) {
                String newModel = request.substring(6).trim();

                try {
                    ollama.setModel(newModel);
                    toClient.write(("Model changed to: " + newModel + "\n").getBytes(StandardCharsets.UTF_8));
                } catch (ModelNotFoundException e) {
                    toClient.write(("Error: model '" + newModel + "' not supported.\n").getBytes(StandardCharsets.UTF_8));
                }

            } else if (request.startsWith("CHAT:")) {
                var prompt = request.substring(5);
                var response = ollama.generateAnswer(prompt);

                if (response == null)
                    response = "Error: unable to get an answer from Ollama.";

                toClient.write((response + "\n").getBytes(StandardCharsets.UTF_8));

            } else
                toClient.write("Unknown command.\n".getBytes(StandardCharsets.UTF_8));
        }

        connectionSocket.close();
        listeningSocket.close();
        System.out.println("Server closed.");
    }
}
