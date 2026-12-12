package server;

/*
* AUTHOR: MATTIA FELICE MARCIANO
* DATE: 12/12/2026
* CLASS: 5Ei
*
* the class TCPServer is used to communicate with the clients and send them a response
* the server is always listening on port 1234 and accepts every socket that receives,
* to handle multiple requests, the server contains the logic to elaborate requests
* (using new threads for every single request) in the RequestHandler class
* */

import java.net.*;

class TCPServer {
    public static void main(String[] args) throws Exception {
        var port = 1234;

        try (var listeningSocket = new ServerSocket(port)) {
            System.out.println("Server listening on port " + port);

            while (true) {
                var connectionSocket = listeningSocket.accept();
                System.out.println("Client connected.");
                new Thread(() -> {
                    try {
                        RequestHandler.handle(connectionSocket);
                    } catch (Exception e) {
                        System.out.println("Error while handling client: " + e.getMessage());
                    }
                }).start();
            }
        }
    }
}
