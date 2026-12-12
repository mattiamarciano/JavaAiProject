package server;

/*
* AUTHOR: MATTIA FELICE MARCIANO
* DATE: 12/12/2026
* CLASS: 5Ei
*
* this class is responsable for the single request elaboration and sending of the responses,
*
*
*
*
*
*
* */

import ollama.ModelNotFoundException;
import ollama.Ollama;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class RequestHandler {
    public static void handle(Socket s) throws Exception {
        try (s) {
            var ollama = new Ollama();
            var fromClient = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            var toClient = new DataOutputStream(s.getOutputStream());

            String request;

            while ((request = fromClient.readLine()) != null) {
                if (request.equals("EXIT"))
                    break;

                else if (request.startsWith("MODEL:")) {
                    var newModel = request.substring(6).trim();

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
                        response = "Error: unable to get an answer from ollama.Ollama.";

                    toClient.write((response + "\n").getBytes(StandardCharsets.UTF_8));

                } else
                    toClient.write("Unknown command.\n".getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
