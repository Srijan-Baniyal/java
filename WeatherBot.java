import java.io.IOException; 
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class WeatherBot extends ChatBot {
    
    // WeatherAPI.com details (using the provided key)
    private static final String WEATHER_API_ENDPOINT = "http://api.weatherapi.com/v1/current.json";
    private static final String YOUR_API_KEY = "48e1dab3e7f348c7b41142726251111"; // User's actual key

    public WeatherBot() {
        super("WeatherBot");
    }

    private String fetchWeather(String location) {
        
        // 1. URL Encode the location for the query parameter
        String encodedLocation = URLEncoder.encode(location, StandardCharsets.UTF_8);
        
        // 2. Construct the full API URL
        // WeatherAPI uses 'key' for the API key and 'q' for the location query
        String apiUrl = String.format("%s?key=%s&q=%s", 
                                      WEATHER_API_ENDPOINT, YOUR_API_KEY, encodedLocation);

        try {
            // 3. Build and send the HTTP GET Request (using modern Java 11+ HttpClient)
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                // 4. Parse the successful JSON response using minimal string manipulation
                return parseWeatherFromJSON(response.body(), location);
            } else if (response.statusCode() == 400) {
                 return "Error: Could not find the weather for **" + location + "**. Please try a valid city name.";
            } else {
                return "The weather service is currently unavailable. Please try again later.";
            }
            
        } catch (IOException | InterruptedException e) {
            // Handle network/connection errors
            return "I'm having trouble connecting to the weather service right now.";
        }
    }
    
    // Simplified JSON Parsing Method (to avoid external libraries)
    private String parseWeatherFromJSON(String jsonBody, String location) {
        
        // WeatherAPI JSON structure: {"location": {"name": "London"}, "current": {"temp_c": 15.0, "humidity": 70, "condition": {"text": "Partly cloudy"}}}
        
        try {
            // --- Extract Location Name (to handle case/spelling corrections) ---
            int nameStart = jsonBody.indexOf("\"name\":\"") + 8;
            int nameEnd = jsonBody.indexOf("\",", nameStart);
            String actualCity = (nameStart > 8 && nameEnd > nameStart) 
                               ? jsonBody.substring(nameStart, nameEnd) : location;

            // --- Extract Condition Description (e.g., "Partly cloudy") ---
            int descKey = jsonBody.indexOf("\"condition\":");
            int descStart = jsonBody.indexOf("\"text\":\"", descKey) + 8;
            int descEnd = jsonBody.indexOf("\",", descStart);
            String description = (descStart > 8 && descEnd > descStart) 
                               ? jsonBody.substring(descStart, descEnd) : "Unknown";
            
            // --- Extract Temperature in Celsius ('temp_c') ---
            int tempStart = jsonBody.indexOf("\"temp_c\":") + 9;
            int tempEnd = jsonBody.indexOf(",", tempStart);
            String tempStr = (tempStart > 9 && tempEnd > tempStart) 
                             ? jsonBody.substring(tempStart, tempEnd) : "N/A";
            
            // --- Extract Humidity ---
            int humStart = jsonBody.indexOf("\"humidity\":") + 11;
            int humEnd = jsonBody.indexOf(",", humStart);
            String humidity = (humStart > 11 && humEnd > humStart) 
                              ? jsonBody.substring(humStart, humEnd) : "N/A";
            
            // Format and return the result
            return String.format("Current weather in **%s**: %s. Temperature: **%s°C**. Humidity: %s%%.",
                actualCity, description, tempStr, humidity);

        } catch (Exception e) {
            // Catch parsing errors
            return "Error parsing weather data. Details: " + e.getMessage();
        }
    }
    
    // Helper to extract a location/city from the input
    private String extractLocation(String s) {
        // Look for common keywords and remove them to isolate the city
        String cleaned = s.replace("what is the", "").replace("what's the", "")
                          .replace("weather in", "").replace("forecast for", "")
                          .replace("today", "").replace("tomorrow", "")
                          .replace("temperature in", "").trim();
        
        if (cleaned.isEmpty() || cleaned.length() < 3) return "London"; // Default location
        return cleaned;
    }

    @Override
    public String getResponse(String input) {
        if (input == null) return defaultResponse();
        String s = input.toLowerCase();
        
        if (s.contains("weather") || s.contains("forecast") || s.contains("temperature")) {
            String location = extractLocation(s);
            // Call the new real API function
            return fetchWeather(location);
        }
        
        return defaultResponse();
    }
}