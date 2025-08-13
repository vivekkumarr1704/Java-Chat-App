import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;

/**
 * The Client class for the chat application.
 * It connects to the server and allows the user to send and receive messages.
 */
public class Client {

    // The server's IP address (localhost for running on the same machine).
    private static final String SERVER_ADDRESS = "127.0.0.1";
    // The server's port number.
    private static final int SERVER_PORT = 9090;

    public static void main(String[] args) {
        // Use a try-with-resources statement to ensure the socket is closed automatically.
        try (Socket socket = new Socket(SERVER_ADDRESS, SERVER_PORT)) {
            System.out.println("Connected to the chat server on port " + SERVER_PORT);

            // Set up a thread to listen for messages from the server.
            ServerListener serverListener = new ServerListener(socket);
            serverListener.start();

            // Set up streams for sending messages to the server.
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in));

            String userInput;
            // Main loop to read user input from the console and send it to the server.
            while ((userInput = consoleReader.readLine()) != null) {
                out.println(userInput);
                // If the user types 'exit', break the loop to disconnect.
                if ("exit".equalsIgnoreCase(userInput)) {
                    break;
                }
            }

        } catch (UnknownHostException e) {
            System.err.println("Server not found: " + e.getMessage());
        } catch (IOException e) {
            System.err.println("I/O Error: " + e.getMessage());
        } finally {
            System.out.println("Disconnected from the server.");
        }
    }
}

/**
 * This thread is responsible for reading messages from the server and printing them to the console.
 * It runs concurrently with the main client thread.
 */
class ServerListener extends Thread {
    private Socket socket;
    private BufferedReader in;

    public ServerListener(Socket socket) throws IOException {
        this.socket = socket;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
    }

    public void run() {
        try {
            String serverResponse;
            // Continuously listen for messages from the server.
            while ((serverResponse = in.readLine()) != null) {
                // Print the server's message to the console.
                System.out.println(serverResponse);
            }
        } catch (IOException e) {
            // This can happen if the server closes the connection.
            System.out.println("Connection to server lost.");
        } finally {
            try {
                // Clean up resources.
                in.close();
                if (!socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}
