package DAY6;

import java.io.*;
import java.net.*;
import java.util.*;

public class WhatsAppServer {
    private static final int PORT = 8080;
    private WhatsAppController controller;
    
    public WhatsAppServer() {
        this.controller = new WhatsAppController();
    }
    
    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("WhatsApp Server started on port " + PORT);
            
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new Thread(() -> handleClient(clientSocket)).start();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }
    
    private void handleClient(Socket clientSocket) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
             PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {
            
            String request = in.readLine();
            String response = processRequest(request);
            
            // Send HTTP response
            out.println("HTTP/1.1 200 OK");
            out.println("Content-Type: application/json");
            out.println("Access-Control-Allow-Origin: *");
            out.println("Access-Control-Allow-Methods: GET, POST, PUT, DELETE");
            out.println("Access-Control-Allow-Headers: Content-Type");
            out.println();
            out.println(response);
            
        } catch (IOException e) {
            System.err.println("Client handling error: " + e.getMessage());
        }
    }
    
    private String processRequest(String request) {
        if (request == null) return "{\"error\": \"Invalid request\"}";
        
        if (request.contains("GET /users")) {
            List<User> users = controller.getAllUsers();
            return convertUsersToJson(users);
        } else if (request.contains("GET /chats")) {
            List<Chat> chats = controller.getAllChats();
            return convertChatsToJson(chats);
        } else if (request.contains("GET /groups")) {
            List<Group> groups = controller.getAllGroups();
            return convertGroupsToJson(groups);
        } else if (request.contains("POST /chat")) {
            Chat chat = controller.createChat("alice", "bob");
            return convertChatToJson(chat);
        }
        
        return "{\"message\": \"WhatsApp API is running\"}";
    }
    
    private String convertUsersToJson(List<User> users) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < users.size(); i++) {
            User user = users.get(i);
            json.append("{\"userName\": \"").append(user.userName).append("\", ");
            json.append("\"userPhone\": \"").append(user.userPhone).append("\"}");

            if (i < users.size() - 1) json.append(",");
        }
        json.append("]");
        return json.toString();
    }
    
    private String convertChatsToJson(List<Chat> chats) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < chats.size(); i++) {
            Chat chat = chats.get(i);
            json.append("{\"ChatId\": \"").append(chat.ChatId).append("\", ");
            json.append("\"ChatName\": \"").append(chat.ChatName).append("\"}");

            if (i < chats.size() - 1) json.append(",");
        }
        json.append("]");
        return json.toString();
    }
    
    private String convertGroupsToJson(List<Group> groups) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < groups.size(); i++) {
            Group group = groups.get(i);
            json.append("{\"GroupId\": \"").append(group.GroupId).append("\", ");
            json.append("\"GroupName\": \"").append(group.GroupName).append("\"}");

            if (i < groups.size() - 1) json.append(",");
        }
        json.append("]");
        return json.toString();
    }
    
    private String convertChatToJson(Chat chat) {
        if (chat == null) return "{\"error\": \"Chat not found\"}";
        return "{\"ChatId\": \"" + chat.ChatId + "\", \"ChatName\": \"" + chat.ChatName + "\"}";
    }
    
    public static void main(String[] args) {
        new WhatsAppServer().start();
    }
}
