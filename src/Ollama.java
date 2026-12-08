/*
 * Author: Marciano Mattia Felice
 * Date: 29/11/2026
 * Class: 5Ei
 *
 * The assignment given to me by Professor Boccadoro was to create a custom Java
 * application that uses sockets to make a client and a server communicate, after
 * studying the different architectures an application can be built on.
 *
 * Since I really enjoy using AI, I decided to build an application that simulates
 * the way modern AI systems work.
 *
 * Of course, I don't have a whole datacenter to replicate what big companies do.
 * However, after experimenting with Ollama (a service that lets you download and run
 * different AI models directly on your own machine), I was able to generate answers
 * with Artificial Intelligence locally, without depending on external services.
 * So I wanted to replicate what happens when a user sends a request to a
 * cloud-hosted AI.
 *
 *
 * REQUEST FLOW:
 * CLIENT ---> SERVER ---> LOCAL AI (OLLAMA)
 *
 * The client and the server communicate through a TCP socket, while the server and
 * the AI exchange data through the Ollama API, which listens on port 11434 of the
 * machine running the process, using the HTTP POST method.
 * In a graphical way:
 *
 * CLIENT --> TCP SOCKET --> SERVER --> HTTP POST --> OLLAMA API
 *
 * Here is the data exchanged at every step of the communication:
 * CLIENT --> PROMPT --> SERVER --> PROMPT --> OLLAMA
 * CLIENT -> TCP SOCKET -> PROMPT -> TCP SOCKET -> SERVER -> PROMPT (HTTP POST on port 11434, JSON format) -> OLLAMA
 *
 * Ollama replies to the POST request with a JSON object containing several fields, such as:
 * - the model used
 * - the actual response
 * - the creation timestamp
 * - the time taken to generate the answer
 *
 * The response is structured like this (key: value format):
 * {
 *   "model": "llama3.2",
 *   "created_at": "2026-11-29T19:40:32.123456Z",
 *   "response": "lorem ipsum...",
 *   "done": true,
 *   "done_reason": "stop",
 *   "context": [128006, 9125, 128009],
 *   "total_duration": 2456789012,
 *   "load_duration": 345678000,
 *   "prompt_eval_count": 24,
 *   "prompt_eval_duration": 567890000,
 *   "eval_count": 42,
 *   "eval_duration": 1543210000
 * }
 *
 * RESPONSE FLOW:
 * LOCAL AI ---> SERVER ---> CLIENT
 *
 * LOCAL AI --> HTTP RESPONSE to the server's POST request --> SERVER --> TCP SOCKET --> CLIENT
 *
 *
 * Besides my curiosity about modern AI systems, I chose this project because it helps
 * me review several topics studied in TPSIT with the professor, such as:
 * - APIs
 * - HTTP requests and responses (and the different status codes)
 * - Sockets (TCP in particular, since I chose connection-oriented communication)
 * - Ports
 * - URIs and URLs
 * - Data formats such as JSON, used to make different systems communicate
 * - Client - server architecture and how to make different system communicate
 */

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/*
 * Sends a prompt to Ollama (running on this computer, port 11434)
 * and returns the model's answer.
 */
public class Ollama {
    private final int port;              // Port of the Ollama API.
    private HttpClient httpClient;       // Used to send the HTTP requests.
    private String model;                // Model that generates the answers.
    private int timeoutInMinutes;        // Maximum time to wait for an answer.
    private int connectTimeoutInSeconds;

    public Ollama() throws ModelNotFoundException {
        this("gemma4", 5, 5);
    }

    public Ollama(String model) throws ModelNotFoundException {
        this(model, 5, 5);
    }

    public Ollama(String model, int timeoutInMinutes, int connectTimeoutInSeconds) throws ModelNotFoundException {
        if (!this.checkModel(model))
            throw new ModelNotFoundException();
        this.model = model;
        this.port = 11434;
        this.timeoutInMinutes = timeoutInMinutes;
        this.connectTimeoutInSeconds = connectTimeoutInSeconds;
        this.httpClient = buildHttpClient();
    }

    private HttpClient buildHttpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(this.connectTimeoutInSeconds)) // Gives up if the connection can't be opened (e.g. Ollama is off).
                .build();
    }

    public void setModel(String model) throws ModelNotFoundException {
        if (!this.checkModel(model))
            throw new ModelNotFoundException();
        this.model = model;
    }

    private boolean checkModel(String model) {
        String[] available = new String[] {"gemma4", "llama3.2", "qwen3.5"};
        for (var s : available)
            if (s.equals(model))
                return true;
        return false;
    }

    public void setConnectTimeoutInSeconds(int seconds) {
        this.connectTimeoutInSeconds = seconds;
        this.httpClient = this.buildHttpClient();
    }

    public void setTimeoutInMinutes(int timeoutInMinutes) {
        this.timeoutInMinutes = timeoutInMinutes;
    }

    public void setHttpClient(HttpClient client) {
        this.httpClient = client;
    }

    /*
     * Sends the prompt to Ollama and returns the generated answer.
     * The returned text still contains JSON escape sequences (e.g. \n, \", è),
     * because the response is extracted with simple string manipulation.
     */
    public String generateAnswer(String prompt) {
        try {
            /*
             * JSON body sent to Ollama. "stream": false means the whole answer
             * is returned at once instead of word by word.
             *
             * The JSON is built with String.formatted(), inserting the model and the prompt.
             * This breaks the JSON if the prompt contains double quotes, line breaks or
             * backslashes, because they are not escaped. For a basic implementation of
             * the project this is acceptable.
             */
            var json = """
                    {
                        "model": "%s",
                        "prompt": "%s",
                        "stream": false
                    }
                    """.formatted(this.model, prompt);

            var request = HttpRequest.newBuilder()
                    // Address of the Ollama API "generate" endpoint on port 11434.
                    .uri(URI.create("http://localhost:" + this.port + "/api/generate"))
                    // The Content-Type header tells Ollama the format of the data we are sending (JSON).
                    .header("Content-Type", "application/json")
                    // Some models can take a long time to answer,
                    // so a 5-minute timeout helps with complex prompts.
                    .timeout(Duration.ofMinutes(this.timeoutInMinutes))
                    // Builds a POST request with the JSON string as its body.
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            var response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString()); // Blocks until the answer arrives.

            /*
             * If the status code is not in the 2xx family (success),
             * the error is printed and null is returned.
             *
             * HTTP status codes are grouped into families by their first digit:
             * 1xx - informational
             * 2xx - success
             * 3xx - redirection
             * 4xx - client error
             * 5xx - server error
             */
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                System.out.println("HTTP error: " + response.statusCode());
                System.out.println(response.headers());
                System.out.println(response.body());
                return null;
            }

            /*
             * The body of the response is a JSON object with fields such as model,
             * response, done, created_at...
             * It looks like: {"model":"...","response":"Hello!","done":true,...}
             *
             * The answer is the text between "response":" and ","done".
             * Here the value is extracted in a fragile way, using string manipulation:
             * we look for the key "response":" and read from that point until ","done".
             *
             * This could be done more reliably with an external JSON library such as Jackson.
             */
            var body = response.body();

            // Key of the field that contains the actual AI answer.
            var key = "\"response\":\"";

            /*
             * indexOf() returns the index of the first character of the key,
             * or -1 if the key is not found.
             */
            var start = body.indexOf(key);

            // If the "response" field is missing, an error is printed and null is returned.
            if (start == -1) {
                System.out.println("Response field not found.");
                return null;
            }

            // Adds the length of the key to the start index, so only the answer is read.
            start = start + key.length();

            // The answer ends where the next field, "done", begins.
            var end = body.indexOf("\",\"done\"", start);

            // If "done" is not found, the JSON format is not the expected one.
            if (end == -1) {
                System.out.println("Unrecognized JSON format.");
                return null;
            }

            return body.substring(start, end); // Only the answer text.

        /*
         * Exception handling for the errors that can occur while using the service:
         * Ollama not reachable, interrupted request, other network errors
         * and invalid URL. Each case prints an error message.
         */
        } catch (ConnectException e) { // Ollama is not running or is not reachable.
            System.out.println("Ollama is not running or is not reachable.");
        } catch (InterruptedException e) { // The thread was interrupted while waiting.
            Thread.currentThread().interrupt();
            System.out.println("Request interrupted.");
        } catch (IOException e) { // Other network errors.
            System.out.println("Error during communication: " + e.getMessage());
        } catch (IllegalArgumentException e) { // Invalid URL (only possible if the address is changed).
            System.out.println("Invalid URL: " + e.getMessage());
        }

        return null;
    }
}
