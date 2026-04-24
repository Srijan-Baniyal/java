import java.util.*;

public class BotManager {
    private Map<String, ChatBot> bots; // HashMap for fast lookup
    private ChatBot active;

    public BotManager() {
        bots = new HashMap<>();
    }

    public void register(String key, ChatBot bot) {
        // All keys are stored in lowercase
        bots.put(key.toLowerCase(), bot);
        if (active == null) active = bot;
    }

    public ChatBot get(String key) {
        // Lookup is always done with a lowercase key
        return bots.get(key.toLowerCase());
    }

    public boolean switchTo(String key) {
        // Lookup is always done with a lowercase key
        ChatBot b = bots.get(key.toLowerCase());
        if (b != null) {
            active = b;
            return true;
        }
        return false;
    }

    public ChatBot active() {
        return active;
    }

    public Set<String> listBots() {
        return new TreeSet<>(bots.keySet());
    }

    // Required method to retrieve all bot objects for UI buttons
    public Collection<ChatBot> getAllBots() {
        return bots.values();
    }
}