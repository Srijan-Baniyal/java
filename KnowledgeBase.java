import java.io.*;
import java.nio.file.*;
import java.util.*;

// Loads a simple key=value file into a TreeMap (sorted keys)
public class KnowledgeBase {
    public static java.util.NavigableMap<String, String> loadFromFile(String path) {
        java.util.NavigableMap<String, String> map = new java.util.TreeMap<>();
        try {
            List<String> lines = Files.readAllLines(Paths.get(path));
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq > 0) {
                    String k = line.substring(0, eq).trim().toLowerCase();
                    String v = line.substring(eq + 1).trim();
                    map.put(k, v);
                }
            }
        } catch (IOException e) {
            System.out.println("Warning: could not load knowledge base from " + path + " — " + e.getMessage());
        }
        return map;
    }
}