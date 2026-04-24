import java.util.Map;

public abstract class ChatBot {
    protected String name;
    protected java.util.NavigableMap<String, String> responses; // TreeMap used for sorted keys

    public ChatBot(String name) {
        this.name = name;
        this.responses = new java.util.TreeMap<>();
    }

    // Main entry: subclasses implement how to handle arbitrary input
    public abstract String getResponse(String input);

    protected String defaultResponse() {
        return "Sorry, I don't have an answer for that. Try asking something else or type 'help'.";
    }

    public String getName() {
        return name;
    }

    // Useful for bots that load a static KB
    public void loadResponses(Map<String, String> map) {
        if (map != null) {
            responses.putAll(map);
        }
    }
}