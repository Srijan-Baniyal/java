import java.io.*;
import java.nio.file.*;
import java.util.*;  

public class HistoryManager {
    private Deque<String> history = new LinkedList<>(); 
    private final int maxSize;

    public HistoryManager(int maxSize) {
        this.maxSize = maxSize;
    }

    public void add(String entry) {
        history.addFirst(entry);
        if (history.size() > maxSize) history.removeLast();
    }

    public List<String> getAll() {
        return new ArrayList<>(history);
    }

    public void saveToFile(String path) throws IOException {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(path))) {
            for (String s : history) w.write(s + System.lineSeparator());
        }
    }

    public void loadFromFile(String path) throws IOException {
        history.clear();
        List<String> lines = Files.readAllLines(Paths.get(path)); 
        for (String l : lines) history.addLast(l);
    }
}