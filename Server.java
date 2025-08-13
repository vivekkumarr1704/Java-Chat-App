import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Server class for the chat application.
 * It listens for incoming client connections and creates a new thread for each client.
 * It also broadcasts messages from any client to all other connected clients.
 */
public class Server {

    // The port the server will listen on.
    private static final int PORT = 9090;

    // A synchronized list to hold all the client handler threads.
    // This allows for safe multi-threaded access.
    private static List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) {
        System.out.println("[SERVER] Starting server...");
        // Use a try-with-resources statement to ensure the ServerSocket is closed automatically.
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("[SERVER] Server started on port: " + PORT);
            System.out.println("[SERVER] Waiting for client connections...");

            // The main server loop. It continuously listens for new client connections.
            while (true) {
                // Accept a new client connection. This is a blocking call.
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] New client connected: " + clientSocket.getInetAddress().getHostAddress());

                // Create a new handler for the client.
                ClientHandler clientThread = new ClientHandler(clientSocket);
                // Add the new client handler to our list of clients.
                clients.add(clientThread);
                // Start the client handler thread.
                clientThread.start();
            }
        } catch (IOException e) {
            System.err.println("[SERVER-ERROR] Could not listen on port: " + PORT);
            e.printStackTrace();
        }
    }

    /**
     * Broadcasts a message to all connected clients.
     * @param message The message to be broadcasted.
     * @param sender The client who sent the message.
     */
    public static void broadcastMessage(String message, ClientHandler sender) {
        // Synchronize on the clients list to prevent modification while iterating.
        synchronized (clients) {
            for (ClientHandler client : clients) {
                // Send the message to every client except the one who sent it.
                if (client != sender) {
                    client.sendMessage(message);
                }
            }
        }
    }

    /**
     * Removes a client from the list of active clients.
     * This is typically called when a client disconnects.
     * @param client The client handler to remove.
     */
    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        System.out.println("[SERVER] Client disconnected. Total clients: " + clients.size());
    }
}

/**
 * The ClientHandler class handles communication with a single client.
 * It runs in a separate thread for each connected client.
 */
class ClientHandler extends Thread {
    private Socket clientSocket;
    private PrintWriter out;
    private BufferedReader in;
    private String clientName;

    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
    }

    public void run() {
        try {
            // Initialize input and output streams for the client socket.
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            // Ask the client for their name.
            out.println("Welcome to the Chat! Please enter your name:");
            clientName = in.readLine();
            if (clientName == null || clientName.trim().isEmpty()) {
                clientName = "Anonymous-" + this.getId();
            }
            System.out.println("[SERVER] Client " + clientSocket.getInetAddress().getHostAddress() + " set name to: " + clientName);
            Server.broadcastMessage("[" + clientName + " has joined the chat]", this);


            String inputLine;
            // Read messages from the client and broadcast them.
            while ((inputLine = in.readLine()) != null) {
                if ("exit".equalsIgnoreCase(inputLine)) {
                    break;
                }
                String message = "[" + clientName + "]: " + inputLine;
                System.out.println("[SERVER] Broadcasting: " + message);
                Server.broadcastMessage(message, this);
            }
        } catch (IOException e) {
            System.err.println("[HANDLER-ERROR] An error occurred with client " + clientName + ": " + e.getMessage());
        } finally {
            // Cleanup resources when the client disconnects or an error occurs.
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            // Announce that the client has left.
            Server.broadcastMessage("[" + clientName + " has left the chat]", this);
            // Remove the client from the server's list.
            Server.removeClient(this);
        }
    }

    /**
     * Sends a message to this specific client.
     * @param message The message to send.
     */
    public void sendMessage(String message) {
        out.println(message);
    }
}
