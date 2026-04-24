import java.io.IOException; 
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class FAQBot extends ChatBot {

    // --- Gemini API Configuration ---
    // The key provided by the user
    private static final String YOUR_API_KEY = "AIzaSyDI9Z0eKphvIwEtD0IUw5I_wAxZDnIh5JY"; 
    
    // Using a fast, general-purpose model suitable for chat
    private static final String GEMINI_API_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + YOUR_API_KEY;

    public FAQBot() {
        super("FAQBot");
        
        // --- Core Greetings and Commands (Static Knowledge Base) ---
        // These static responses are checked first to handle core system commands fast
        responses.put("hi", "Hello! I'm FAQBot. Ask me about the project or anything else!");
        responses.put("hello", "Hi there! Try: 'what is this project', 'timeline', or 'help'.");
        responses.put("bye", "Bye! Good luck with the project.");
        responses.put("help", "I can answer project-related questions (like 'timeline' or 'modules') or use my AI capabilities for general questions. For system commands (SWITCH, HISTORY, EXIT), type 'help' in the main prompt.");
        
        // --- Project/System-related Responses ---
        responses.put("what is this project", "This is a modular chatbot application designed to demonstrate a framework for integrating multiple specialized bots (FAQ, Weather, News).");
        responses.put("timeline", "The project is expected to be completed by the end of the current development cycle.");
        responses.put("modules", "The current modules include **FAQBot**, **WeatherBot**, and **NewsBot**. The system also features a **HistoryManager** and a **BotManager**.");
        responses.put("features", "Key features are the ability to **switch** between bots, **save/load history**, and load a static **KnowledgeBase** for responses.");
        responses.put("author", "This project was created by the development team as a demonstration mini-project.");
        responses.put("switch bot", "To switch, use the `SWITCH` command followed by the bot's name (e.g., SWITCH WeatherBot). You can also use `LISTBOTS`.");

        // --- Conversational and Identity Responses (Static) ---
        responses.put("what is your name", "My name is **FAQBot**, but now I'm powered by the Gemini AI to answer almost anything!");
        responses.put("who designed you", "I was designed and implemented by the developers of this Java mini-project demonstration.");
        responses.put("thanks", "You're welcome! Feel free to ask another question.");
    }

    /**
     * Helper method to call the Gemini API via REST.
     * @param prompt The user's input to send to the AI.
     * @return The AI-generated response text.
     */
    private String fetchGeminiResponse(String prompt) {
        
        // Construct the JSON payload for the API request
        // Ensure prompt is properly JSON-escaped
        String escapedPrompt = prompt.replace("\\", "\\\\")
                                     .replace("\"", "\\\"")
                                     .replace("\n", "\\n")
                                     .trim();

        String jsonPayload = String.format(
            "{\"contents\": [{\"parts\": [{\"text\": \"%s\"}]}]}",
            escapedPrompt
        );

        try {
            // Build the HTTP POST Request
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder(URI.create(GEMINI_API_ENDPOINT))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                .build();
            
            // Send the request and get the response
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                // Parse the response to extract the text content
                return parseGeminiResponse(response.body());
            } else {
                return "I'm currently unable to connect to my AI network. Please try asking one of my standard project questions (like 'what is this project').";
            }
            
        } catch (IOException | InterruptedException e) {
            return "I'm having trouble connecting to the internet right now.";
        }
    }
    
    /**
     * RECTIFIED JSON Parsing for the Gemini response.
     * Extracts text from the "text" field, which is nested within the response JSON.
     * Handles API errors and safety blocks.
     * @param jsonBody The raw JSON string from the API.
     * @return The extracted text response.
     */
    private String parseGeminiResponse(String jsonBody) {
        try {
            // 1. Check for immediate API errors (e.g., Invalid Key, permission denied)
            if (jsonBody.contains("\"error\":")) {
                // Find and extract the error message
                int msgStart = jsonBody.indexOf("\"message\":\"") + 11;
                int msgEnd = jsonBody.indexOf("\"", msgStart);
                String errorMessage = (msgStart > 11 && msgEnd > msgStart) 
                                    ? jsonBody.substring(msgStart, msgEnd) 
                                    : "Unknown API Error. Check key validity.";
                return "AI API Error: " + errorMessage;
            }

            // 2. Check for safety block (Gemini often returns a block reason instead of text)
            if (jsonBody.contains("\"safetyRatings\"") && !jsonBody.contains("\"text\":")) {
                return "AI Blocked Response: The question may have violated safety policies or was empty.";
            }

            // 3. Extract the actual text content
            String searchKey = "\"text\":\"";
            int start = jsonBody.indexOf(searchKey);
            
            if (start == -1) {
                // If the text field is still not found, return a general parsing error
                return "AI Parsing Error: Could not find the text response in the API result.";
            }

            start += searchKey.length();
            
            // Find the end of the text value (first unescaped double quote)
            int end = start;
            while (true) {
                end = jsonBody.indexOf('"', end);
                if (end == -1) break; 
                
                // Check for escaped quote \"
                if (jsonBody.charAt(end - 1) != '\\') {
                    break; 
                }
                end++; // Move past the escaped quote and continue search
            }

            if (end > start) {
                String result = jsonBody.substring(start, end);
                // Simple unescape of common JSON characters for display
                return result.replace("\\n", "\n").replace("\\\"", "\"").replace("\\t", "\t");
            }
            
            return "AI Parsing Error: Could not extract text content (end quote not found).";

        } catch (Exception e) {
            return "AI Parsing Error: An unexpected error occurred during parsing: " + e.getMessage();
        }
    }

    @Override
    public String getResponse(String input) {
        if (input == null) return defaultResponse();
        
        // Normalize input for static/local matching
        String key = input.toLowerCase().trim();
        
        // 1. Check for Exact match in the local Knowledge Base first
        if (responses.containsKey(key)) return responses.get(key);

        // 2. Check for Fuzzy match (input CONTAINS a key)
        for (String k : responses.keySet()) {
            if (key.contains(k)) return responses.get(k);
        }
        
        // 3. Reverse Fuzzy match (short input matches part of a multi-word key)
        for (String k : responses.keySet()) {
            String[] words = key.split("\\s+");
            for (String w : words) {
                if (w.length() > 2 && k.contains(w)) { // Check words longer than 2 chars
                     return responses.get(k);
                }
            }
        }
        
        // 4. If no local match, send the input to the Gemini AI
        return fetchGeminiResponse(input.trim());
    }
}