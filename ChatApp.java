import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import javax.swing.*;

public class ChatApp extends JFrame implements ActionListener {
    // Core Components
    private BotManager botManager;
    private HistoryManager historyManager;
    
    // UI Components
    private JTextArea chatArea;
    private JTextField inputField;
    private JLabel activeBotLabel;
    private JPanel botSelectionPanel;

    // Configuration
    private final String HISTORY_FILE = "chat_history.txt";
    private final String KNOWLEDGE_BASE_FILE = "faq_kb.txt";
    private final int MAX_HISTORY_SIZE = 10;

    public ChatApp(String initialBotKey) {
        super("Multi-Bot Chat Assistant");
        
        // 1. Initialize Backend
        initializeBackend();
        
        if (initialBotKey != null) {
            botManager.switchTo(initialBotKey);
        }

        // 2. Setup UI Layout
        setupUI();
        
        // 3. Initial state
        updateActiveBotDisplay();
        logMessage("System", "Welcome! Active bot is " + botManager.active().getName() + ".");
        
        // Load history and log status
        try {
            historyManager.loadFromFile(HISTORY_FILE);
            logMessage("System", "Loaded previous history from " + HISTORY_FILE + ".");
            // Display loaded history
            historyManager.getAll().forEach(entry -> chatArea.append(entry + "\n"));
        } catch (IOException e) {
            logMessage("System", "Starting with fresh history (Could not load " + HISTORY_FILE + ").");
        }
        
        // 4. Final Frame Setup
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600); // Standard chat window size
        setLocationRelativeTo(null); // Center the window
        setVisible(true);
    }
    
    // --- Initialization Methods ---
    
    private void initializeBackend() {
        botManager = new BotManager();
        historyManager = new HistoryManager(MAX_HISTORY_SIZE);
        
        // Register ChatBots
        FAQBot faqBot = new FAQBot();
        WeatherBot weatherBot = new WeatherBot();
        NewsBot newsBot = new NewsBot();
        
        // IMPORTANT: The keys used here ('faq', 'weather', 'news') must match 
        // the keys used in the 'SWITCH_' action command below.
        botManager.register("faq", faqBot); //when u write swithc faq it swtiches to faqbot
        botManager.register("weather", weatherBot);
        botManager.register("news", newsBot);
        
        // Load external knowledge base for FAQBot
        Map<String, String> kb = KnowledgeBase.loadFromFile(KNOWLEDGE_BASE_FILE);
        if (!kb.isEmpty()) {
            faqBot.loadResponses(kb);
            System.out.println("Loaded " + kb.size() + " FAQ entries.");
        }
    }

    private void setupUI() {
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(250, 250, 250));
        
        // 1. Chat Area (Center)
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        chatArea.setBackground(Color.WHITE);
        chatArea.setForeground(new Color(40, 40, 40));
        chatArea.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(15, 15, 15, 15),
            BorderFactory.createLineBorder(new Color(230, 230, 230), 1, true)
        ));
        scrollPane.setBackground(new Color(250, 250, 250));
        scrollPane.getViewport().setBackground(Color.WHITE);
        add(scrollPane, BorderLayout.CENTER);
        
        // 2. Input Panel (South)
        JPanel inputPanel = new JPanel(new BorderLayout(10, 0));
        inputPanel.setBackground(new Color(250, 250, 250));
        
        inputField = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // Draw placeholder only if the text field is completely empty
                if (getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(160, 160, 160));
                    g2.setFont(getFont().deriveFont(Font.ITALIC));
                    int x = getInsets().left;
                    int y = (getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent() - 1;
                    String placeholder = "WELCOME TO " + botManager.active().getName().toUpperCase() + " - Type your message here...";
                    g2.drawString(placeholder, x, y);
                    g2.dispose();
                }
            }
        };
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        inputField.setPreferredSize(new Dimension(0, 45));
        inputField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        inputField.addActionListener(this); // Listen for Enter key
        
        JButton sendButton = new JButton("Send");
        sendButton.setPreferredSize(new Dimension(90, 45));
        styleButton(sendButton, new Color(0, 120, 215), Color.WHITE, new Color(0, 90, 180));
        sendButton.addActionListener(this); // Listen for Send button click
        
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(0, 15, 20, 15)); // Padding
        add(inputPanel, BorderLayout.SOUTH);
        
        // 3. Bot Selection Panel (West)
        botSelectionPanel = new JPanel();
        botSelectionPanel.setBackground(new Color(245, 245, 250));
        botSelectionPanel.setLayout(new BoxLayout(botSelectionPanel, BoxLayout.Y_AXIS));
        botSelectionPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 5),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(220, 220, 225), 1, true),
                        BorderFactory.createEmptyBorder(15, 15, 15, 15)
                )
        ));
        
        // Active Bot Display (Top of West Panel)
        JLabel titleLabel = new JLabel("BOT SELECTION");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLabel.setForeground(new Color(150, 150, 150));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        botSelectionPanel.add(titleLabel);
        botSelectionPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        
        activeBotLabel = new JLabel("Active: FAQBot");
        activeBotLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        activeBotLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        botSelectionPanel.add(activeBotLabel);
        botSelectionPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        
        // Bot Buttons
        createBotButtons(botManager.getAllBots());
        
        // Menu Buttons (History, Save, Load)
        botSelectionPanel.add(Box.createVerticalGlue());
        botSelectionPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        createUtilityButtons();
        
        add(botSelectionPanel, BorderLayout.WEST);
    }
    
    // Helper for applying unified styling and hover effects to buttons
    private void styleButton(JButton button, Color bg, Color fg, Color hoverBg) {
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setBorderPainted(false); // Fixes Windows LookAndFeel merging issue
        button.setOpaque(true);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(hoverBg);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bg);
            }
        });
    }
    
    private void createBotButtons(Collection<ChatBot> bots) {
        for (ChatBot bot : bots) {
            JButton button = new JButton(bot.getName());
            String switchKey = bot.getName().toLowerCase().replace("bot", "");
            button.setActionCommand("SWITCH_" + switchKey);
            
            styleButton(button, new Color(230, 230, 235), new Color(40, 40, 40), new Color(210, 210, 215));
            button.addActionListener(this);
            button.setMaximumSize(new Dimension(200, 45)); // Taller for modern look
            button.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            botSelectionPanel.add(button);
            botSelectionPanel.add(Box.createRigidArea(new Dimension(0, 10))); // Increased gap
        }
    }
    
    private void createUtilityButtons() {
        Color utilBg = new Color(245, 245, 250);
        Color utilHover = new Color(230, 230, 235);
        Color utilFg = new Color(80, 80, 80);

        // Show History Button
        JButton historyButton = new JButton("Show History");
        historyButton.setActionCommand("HISTORY");
        styleButton(historyButton, utilBg, utilFg, utilHover);
        historyButton.addActionListener(this);
        historyButton.setMaximumSize(new Dimension(200, 40));
        historyButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        botSelectionPanel.add(historyButton);
        botSelectionPanel.add(Box.createRigidArea(new Dimension(0, 8)));

        // Save History Button
        JButton saveButton = new JButton("Save History");
        saveButton.setActionCommand("SAVE_HISTORY");
        styleButton(saveButton, utilBg, utilFg, utilHover);
        saveButton.addActionListener(this);
        saveButton.setMaximumSize(new Dimension(200, 40));
        saveButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        botSelectionPanel.add(saveButton);
        botSelectionPanel.add(Box.createRigidArea(new Dimension(0, 8)));

        // Load History Button
        JButton loadButton = new JButton("Load History");
        loadButton.setActionCommand("LOAD_HISTORY");
        styleButton(loadButton, utilBg, utilFg, utilHover);
        loadButton.addActionListener(this);
        loadButton.setMaximumSize(new Dimension(200, 40));
        loadButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        botSelectionPanel.add(loadButton);
        botSelectionPanel.add(Box.createRigidArea(new Dimension(0, 8)));
    }
    
    // --- Utility Methods ---

    private void logMessage(String user, String message) {
        // Simple helper to append text to the chat area
        chatArea.append("[" + user + "]: " + message + "\n");
        // Scroll to the bottom
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void updateActiveBotDisplay() {
        activeBotLabel.setText("Active: " + botManager.active().getName());
        activeBotLabel.setForeground(new Color(34, 139, 34)); // Forest Green
        if (inputField != null) {
            inputField.repaint();
        }
    }
    
    private void saveHistory() {
        try {
            // In a real app, we'd use a FileChooser here, but we default to the constant.
            historyManager.saveToFile(HISTORY_FILE);
            logMessage("System", "Successfully saved history to " + HISTORY_FILE);
        } catch (IOException e) {
            logMessage("ERROR", "Failed to save history: " + e.getMessage());
        }
    }
    
    private void loadHistory() {
        try {
            historyManager.loadFromFile(HISTORY_FILE);
            chatArea.setText(""); // Clear current display
            historyManager.getAll().forEach(entry -> chatArea.append(entry + "\n"));
            logMessage("System", "Successfully loaded history from " + HISTORY_FILE + ".");
        } catch (IOException e) {
            logMessage("ERROR", "Failed to load history: " + e.getMessage());
        }
    }
    
    private void displayHistory() {
        JTextArea historyDisplay = new JTextArea();
        historyDisplay.setEditable(false);
        historyDisplay.setFont(new Font("Monospaced", Font.PLAIN, 12));
        historyDisplay.setText("--- Chat History ---\n");
        historyManager.getAll().forEach(entry -> historyDisplay.append(entry + "\n"));
        historyDisplay.append("--------------------");

        JOptionPane.showMessageDialog(this, new JScrollPane(historyDisplay), 
                                      "Full Chat History", JOptionPane.PLAIN_MESSAGE);
    }

    // --- Action Handler ---
    
    @Override
    public void actionPerformed(ActionEvent e) {
        String command = e.getActionCommand();
        
        // 1. Input/Send Action
        if (e.getSource() == inputField || command.equals("Send")) {
            String input = inputField.getText().trim();
            if (input.isEmpty()) return;
            
            // Log user message and clear input field immediately
            logMessage("You", input);
            historyManager.add("You: " + input);
            inputField.setText("");

            if (input.equalsIgnoreCase("exit")) {
                saveHistory();
                System.exit(0);
            }
            
            final ChatBot activeBot = botManager.active();
            final String botName = activeBot.getName();

            SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() {
                    return activeBot.getResponse(input);
                }

                @Override
                protected void done() {
                    try {
                        String response = get();
                        logMessage(botName, response);
                        historyManager.add(botName + ": " + response);
                    } catch (Exception ex) {
                        String message = "I couldn't get a response right now. Please try again.";
                        logMessage("ERROR", message);
                        historyManager.add("ERROR: " + message);
                    }
                }
            };
            worker.execute();
            return;
        } 
        
        // 2. Utility Button Actions (History, Save, Load)
        if (command.equals("HISTORY")) {
            displayHistory();
        } else if (command.equals("SAVE_HISTORY")) {
            saveHistory();
        } else if (command.equals("LOAD_HISTORY")) {
            loadHistory();
        }
        
        // 3. Bot Switching Actions
        if (command.startsWith("SWITCH_")) {
            String botKey = command.substring(7);
            if (botManager.switchTo(botKey)) {
                updateActiveBotDisplay();
                logMessage("System", "Switched active bot to: " + botManager.active().getName());
            } else {
                // This error message will now only show if a key is genuinely missing
                logMessage("ERROR", "Could not switch to bot: " + botKey);
            }
        }
    }

    public static void main(String[] args) {
        // Set Look and Feel to system default for better appearance
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Ignore if it fails
        }

        String[] options = {"FAQBot", "NewsBot", "WeatherBot"};
        String selectedBot = (String) JOptionPane.showInputDialog(
                null,
                "Which bot would you like to start with?",
                "Select Startup Bot",
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                "NewsBot" // Make NewsBot the default
        );

        // If user cancels the dialog, default to NewsBot
        final String botKey = (selectedBot != null) ? selectedBot.toLowerCase().replace("bot", "") : "news";

        SwingUtilities.invokeLater(() -> new ChatApp(botKey));
    }
}