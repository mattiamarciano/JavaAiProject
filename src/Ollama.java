/*
* AUTHOR: MARCIANO MATTIA FELICE
* DATE: 29/11/2026
* CLASS: 5Ei
*
* The assignment that professor Boccadoro gave to me consisted in creating a custom
* Java application using sockets to communicate between a client and a server after
* studying the different types of architectures an application can be made out of.
*
* Since I really enjoy using AI, I decided to make an application that simulates the way modern
* AI systems work.
*
* Of course, I don't have a whole datacenter to exactly replicate big companies, but after
* experimenting with Ollama (a service that allows you to execute and run different AI
* models directly on your machine, after downloading the model obviously),
* which makes me able to generate answers using Artificial Intelligence directly on
* my machine without being dependent on other software,
* I wanted to replicate what happens when a user sends a request to a cloud-running AI.
*
*
* TO ASK:
* CLIENT ---> SERVER ---> LOCAL AI (OLLAMA)
*
* The client and the server communicate using a TCP socket, while the server and the AI
* exchange information using the Ollama API running on port 11434 (of the host that is running the process)
* using the HTTP method POST.
* So in a graphic way:
*
* CLIENT --> TCP SOCKET --> SERVER --> HTTP METHOD POST --> OLLAMA API
*
* The POST method used to send information to the local model replies with a JSON with a lot of different data like:
* - model used
* - the actual response
* - initial timestamp
* - time taken to generate an answer
*
* So the response is structured in a way similar to this(in a key:value format):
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
* TO GET A RESPONSE:
* LOCAL AI ---> SERVER ---> CLIENT
*
* LOCAL AI --> RESPONDS WITH DATA IN THE POST HTTP REQUEST SENT BY THE SERVER ---> SERVER --> TCP SOCKET --> CLIENT
*
*
* I decided to make this project because, other than my curiosity in modern AI systems,
* I thought it would help me revise different topics studied in TPSIT with the professor, such as:
* - APIs
* - HTTP REQUESTS AND RESPONSES (and the different status codes)
* - SOCKETS (TCP in particular since i decided to use a connection-based communication in the project)
* - PORTS
* - URI AND URLS
* - DATA FORMATS LIKE JSON FOR MAKING DIFFERENT SYSTEMS COMMUNICATE
*
* */


/*
* The libraries below are needed to make the server interact with the AI running on Ollama.
*
* LIBRARIES BREAKDOWN:
* - IOException: to catch and throw exceptions based on input or output
* - ConnectException: needed to check if the AI service is reachable
* - URI: represents the address of the Ollama API
* - HttpClient: sends the HTTP requests to Ollama
* - HttpRequest: builds the HTTP request (address, headers, method and body)
* - HttpResponse: contains the response of Ollama (status code and body)
* - Duration: represents an amount of time, used for the timeouts
*
* */
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

// This class sends a prompt to Ollama (running on this computer, port 11434)
// and gets back the answer of the model.

public class Ollama {
    private static final int PORT = 11434;  // Port of the Ollama API.
    private final HttpClient client;  // Used to send HTTP requests.
    private String model;             // Model that answers.
    private final int timeoutInMinutes;

    public Ollama(String model) {
        this.timeoutInMinutes = 5;
        this.model = model;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))  // Gives up after 5 seconds if the connection to Ollama can't be opened (e.g. Ollama is off).
                .build();
    }

    public void setModel(String model) {  // Changes the model.
        this.model = model;
    }

    // Sends the prompt and returns the answer, or null if there is an error.
    public String generateAnswer(String prompt) {
        try {
            // JSON sent to Ollama. "stream": false means we get the whole answer at once.
            var json = """
                    {
                        "model": "%s",
                        "prompt": "%s",
                        "stream": false
                    }
                    """.formatted(this.model, prompt);

            var request = HttpRequest.newBuilder()
                    // Ollama address on the port 11434 using the API and the generate endpoint.
                    .uri(URI.create("http://localhost:" + PORT + "/api/generate"))
                    //in the header of the request we must specify which data format we are looking for
                    .header("Content-Type", "application/json")  // The body is JSON.
                    // Since some Ollama models can take some time to generate an
                    // answer, a timeout of 5 minutes can be helpful with complex prompts.
                    .timeout(Duration.ofMinutes(this.timeoutInMinutes))
                    //then build the POST request sending the json as a string
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            var response = client.send(request, HttpResponse.BodyHandlers.ofString());  // Waits for the answer.

            /*
            * If the status code of the response isn't part of the 2xx family(which means the request was successful),
            * the system prints the error and returns no value.
            *
            * The http status codes are divided into families based on the first digit:
            * 1xx - continue
            * 2xx - success
            * 3xx - redirect
            * 4xx - client error
            * 5xx - server error
            *
            * */
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                System.out.println("HTTP error: " + response.statusCode());
                System.out.println(response.body());
                return null;
            }

            /* The result of the POST is a JSON with different parameters like model, response, done, timestamp...
             The answer looks like: {"model":"...","response":"Hello!","done":true,...}
             We take the text between "response":" and ","done".
             In this application the extrapolation of values from the json given by the request happens in a
             fragile way, using string manipulation so we search for the string "'response':" in the json and
             return the value starting from that point,
             then end before "'done':", another parameter of the json

             This operation could be simplified using an external library like Jackson to help extrapolate
             data from the json format

             */

            var body = response.body();
            /*
            we set the response key, that contains the actual ai response
            to do string manipulation starting from that point on
            * */
            var key = "\"response\":\""; //
            /*
            * the system needs the index of the key so using the indexOf function, this
            * function returns the index
            * of the starting character of the string or -1 if not found
            * */
            var start = body.indexOf(key);

            /*
            * if the response field index search returns -1 (so the field wasn't found in the json)
            * the program sends an output message and returns no value as a response
            * */

            if (start == -1) {
                System.out.println("Response field not found.");
                return null;
            }


            /*
            * to skip the "response" string we need to sum the length of the
            * string to the starting point so that we only get the actual answer
            *
            * */
            start += key.length();  // Skips the key "response":" .

            /*
            * the end point is represented by the 'done' string, because it is the
            * parameter next to the answer
            *
            * */

            var end = body.indexOf("\",\"done\"", start);

            /*
            * if the string 'done' isn't found (the indexOf functions returns -1) the format is wrong or not allowed by the system
            * so then we need to return no value and print an error
            *
            *
            * */
            if (end == -1) {
                System.out.println("Unrecognized JSON format.");
                return null;
            }

            return body.substring(start, end);  // Only the answer text.

        } catch (ConnectException e) {  // Ollama not running.
            System.out.println("Ollama is not running or is not reachable.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Request interrupted.");
        } catch (IOException e) {  // Other network errors.
            System.out.println("Error during communication: " + e.getMessage());
        } catch (IllegalArgumentException e) {  // Wrong URL.
            System.out.println("Invalid URL: " + e.getMessage());
        }

        return null;
    }
}
