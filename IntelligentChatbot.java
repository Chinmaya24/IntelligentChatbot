import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * IntelligentChatbot.java
 * Single-file Java Swing chatbot with simple NLP, training, persistence, and styled chat.
 *
 * Compile: javac IntelligentChatbot.java
 * Run:     java IntelligentChatbot
 */
public class IntelligentChatbot extends JFrame {
    private JTextPane chatPane;
    private JTextField inputField;
    private JButton sendButton;
    private JButton clearButton;
    private JButton trainButton;
    private JButton saveButton;
    private JButton loadButton;
    private JLabel statusLabel;

    private ChatbotEngine chatbot;
    private SimpleDateFormat timeFormat;
    private boolean isProcessing = false;

    public IntelligentChatbot() {
        chatbot = new ChatbotEngine();
        timeFormat = new SimpleDateFormat("HH:mm:ss");

        setupGUI();
        setupEventHandlers();
        chatbot.loadTrainingData(); // attempts to load existing training file safely

        // Welcome message (sent with small delay so UI is ready)
        SwingUtilities.invokeLater(() -> {
            displayBotMessage("Hello! I'm your intelligent chatbot assistant. How can I help you today?");
            displayBotMessage("Type 'help' to see what I can do, or just start chatting!");
        });
    }

    private void setupGUI() {
        setTitle("Intelligent Chatbot - AI Assistant");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(850, 620);
        setLocationRelativeTo(null);

        // Chat pane (supports styled text)
        chatPane = new JTextPane();
        chatPane.setEditable(false);
        chatPane.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        JScrollPane scrollPane = new JScrollPane(chatPane);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        // Input area
        inputField = new JTextField();
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        sendButton = new JButton("Send");
        sendButton.setPreferredSize(new Dimension(90, 34));

        JPanel inputPanel = new JPanel(new BorderLayout(8, 8));
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // Control buttons
        clearButton = new JButton("Clear Chat");
        trainButton = new JButton("Train Bot");
        saveButton = new JButton("Save Data");
        loadButton = new JButton("Load Data");

        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        controlPanel.add(clearButton);
        controlPanel.add(trainButton);
        controlPanel.add(saveButton);
        controlPanel.add(loadButton);

        // Status label (typing indicator or other messages)
        statusLabel = new JLabel("Ready");
        statusLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.add(statusLabel, BorderLayout.WEST);
        statusBar.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));

        // Layout
        setLayout(new BorderLayout());
        add(controlPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);
        add(statusBar, BorderLayout.PAGE_END);

        // Cosmetic
        getRootPane().setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    }

    private void setupEventHandlers() {
        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());

        clearButton.addActionListener(e -> {
            clearChat();
        });

        trainButton.addActionListener(e -> openTrainingDialog());

        saveButton.addActionListener(e -> {
            chatbot.saveTrainingData();
            displayBotMessage("Training data saved successfully.");
        });

        loadButton.addActionListener(e -> {
            chatbot.loadTrainingData();
            displayBotMessage("Training data loaded successfully.");
        });

        // Window close: ensure data saved optionally (we won't force-save)
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                // optional: ask to save
                // For now, do nothing and allow normal exit
            }
        });
    }

    private void sendMessage() {
        String userInput = inputField.getText().trim();
        if (userInput.isEmpty() || isProcessing) return;

        displayUserMessage(userInput);
        inputField.setText("");
        inputField.requestFocusInWindow();

        // Process response in background to keep UI responsive
        isProcessing = true;
        statusLabel.setText("Bot is typing...");
        sendButton.setEnabled(false);
        inputField.setEnabled(false);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() {
                // let chatbot process
                return chatbot.getResponse(userInput);
            }

            @Override
            protected void done() {
                try {
                    String response = get();
                    displayBotMessage(response);
                } catch (Exception ex) {
                    displayBotMessage("Oops! Something went wrong while generating a response.");
                    ex.printStackTrace();
                } finally {
                    statusLabel.setText("Ready");
                    isProcessing = false;
                    sendButton.setEnabled(true);
                    inputField.setEnabled(true);
                    inputField.requestFocusInWindow();
                }
            }
        };
        worker.execute();
    }

    private void clearChat() {
        chatPane.setText("");
        displayBotMessage("Chat cleared. How can I help you?");
    }

    private void openTrainingDialog() {
        JDialog dialog = new JDialog(this, "Train Chatbot", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(520, 360);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;

        form.add(new JLabel("Question (exact/phrase):"), gbc);
        gbc.gridy++;
        JTextField questionField = new JTextField();
        questionField.setColumns(36);
        form.add(questionField, gbc);

        gbc.gridy++;
        form.add(new JLabel("Answer (what bot should reply):"), gbc);
        gbc.gridy++;
        JTextArea answerArea = new JTextArea(6, 36);
        answerArea.setLineWrap(true);
        answerArea.setWrapStyleWord(true);
        JScrollPane answerScroll = new JScrollPane(answerArea,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        form.add(answerScroll, gbc);

        gbc.gridy++;
        JButton addButton = new JButton("Add Training Data");
        form.add(addButton, gbc);

        addButton.addActionListener(e -> {
            String q = questionField.getText().trim();
            String a = answerArea.getText().trim();
            if (q.isEmpty() || a.isEmpty()) {
                JOptionPane.showMessageDialog(dialog,
                        "Please provide both a question (or phrase) and an answer.",
                        "Missing data",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            chatbot.addTrainingData(q, a);
            questionField.setText("");
            answerArea.setText("");
            JOptionPane.showMessageDialog(dialog, "Training data added successfully!");
        });

        dialog.add(form, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    // Styled message append (user or bot)
    private void appendToChatPane(String prefix, String message, Color color) {
        StyledDocument doc = chatPane.getStyledDocument();
        Style style = chatPane.addStyle("Style_" + color.getRGB(), null);
        StyleConstants.setForeground(style, color);
        StyleConstants.setFontFamily(style, "Segoe UI");
        StyleConstants.setFontSize(style, 14);

        String timestamp = timeFormat.format(new Date());
        String full = "[" + timestamp + "] " + prefix + ": " + message + "\n";

        try {
            doc.insertString(doc.getLength(), full, style);
            chatPane.setCaretPosition(doc.getLength());
        } catch (BadLocationException ex) {
            ex.printStackTrace();
        }
    }

    private void displayUserMessage(String message) {
        appendToChatPane("You", message, new Color(0, 102, 204)); // blue
        chatbot.incrementQuestionFrequency(message);
    }

    private void displayBotMessage(String message) {
        appendToChatPane("Bot", message, new Color(0, 153, 0)); // green
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            IntelligentChatbot window = new IntelligentChatbot();
            window.setVisible(true);
        });
    }
}

/* ----------------------------
   Supporting classes below
   ---------------------------- */

class ChatbotEngine {
    private Map<String, String> knowledgeBase;
    private Map<String, Integer> questionFrequency;
    private List<TrainingExample> trainingData;
    private NLPProcessor nlpProcessor;
    private LearningEngine learningEngine;
    private final File trainingFile = new File("chatbot_training.txt");

    public ChatbotEngine() {
        knowledgeBase = new HashMap<>();
        questionFrequency = new HashMap<>();
        trainingData = new ArrayList<>();
        nlpProcessor = new NLPProcessor();
        learningEngine = new LearningEngine();

        initializeDefaultKnowledge();
    }

    private void initializeDefaultKnowledge() {
        knowledgeBase.clear();

        // Greetings
        knowledgeBase.put("hello", "Hello! How can I help you today?");
        knowledgeBase.put("hi", "Hi there! Nice to meet you!");
        knowledgeBase.put("hey", "Hey! What's on your mind?");
        knowledgeBase.put("good morning", "Good morning! Hope you're having a great day!");
        knowledgeBase.put("good afternoon", "Good afternoon! How can I assist you?");
        knowledgeBase.put("good evening", "Good evening! What can I help you with?");

        // Farewells
        knowledgeBase.put("bye", "Goodbye! Have a great day!");
        knowledgeBase.put("goodbye", "See you later! Take care!");
        knowledgeBase.put("see you", "See you! Come back anytime!");

        // Help & capabilities
        knowledgeBase.put("help", "I can help you with:\n" +
                "• Answering questions\n" +
                "• Providing information\n" +
                "• Learning from our conversations\n" +
                "• Basic calculations (try: 5 + 3)\n" +
                "• Time and date\n" +
                "• General knowledge\n" +
                "Try asking anything, or use the Train Bot button to teach me new pairs.");

        // Fun
        knowledgeBase.put("tell me a joke", "Why don't scientists trust atoms? Because they make up everything! 😄");
        knowledgeBase.put("joke", "Here's a programming joke: Why do programmers prefer dark mode? Because light attracts bugs! 🐛");
        knowledgeBase.put("fun fact", "Fun fact: The first computer bug was a real bug trapped in a computer in 1947!");

        // Note: For time/date and math we will compute dynamically in getResponse()
    }

    public void incrementQuestionFrequency(String question) {
        String key = question.toLowerCase();
        questionFrequency.put(key, questionFrequency.getOrDefault(key, 0) + 1);
    }

    public String getResponse(String userInputRaw) {
        String userInput = userInputRaw == null ? "" : userInputRaw.trim();
        if (userInput.isEmpty()) return "Please say something so I can help!";

        String processed = nlpProcessor.preprocess(userInput);

        // 1) Exact knowledge base match
        String direct = findExactKnowledgeMatch(processed);
        if (direct != null) {
            learningEngine.recordInteraction(userInput, direct, true);
            return direct;
        }

        // 2) Pattern match (word boundary)
        String patternResp = findPatternMatch(processed);
        if (patternResp != null) {
            learningEngine.recordInteraction(userInput, patternResp, true);
            return patternResp;
        }

        // 3) Time / Date queries (dynamic)
        if (processed.matches(".*\\btime\\b.*")) {
            String t = new SimpleDateFormat("HH:mm:ss").format(new Date());
            String resp = "The current time is " + t;
            learningEngine.recordInteraction(userInput, resp, true);
            return resp;
        }
        if (processed.matches(".*\\bdate\\b.*") || processed.matches(".*\\btoday\\b.*")) {
            String d = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
            String resp = "Today's date is " + d;
            learningEngine.recordInteraction(userInput, resp, true);
            return resp;
        }

        // 4) Math expression
        if (isMathExpression(processed)) {
            String math = calculateMath(processed);
            learningEngine.recordInteraction(userInput, math, true);
            return math;
        }

        // 5) Contextual responses (general small set)
        String ctx = getContextualResponse(processed);
        if (ctx != null) {
            learningEngine.recordInteraction(userInput, ctx, true);
            return ctx;
        }

        // 6) Learned responses / ML lightweight
        String learned = learningEngine.generateResponse(processed);
        if (learned != null) {
            learningEngine.recordInteraction(userInput, learned, true);
            return learned;
        }

        // 7) Fallback
        String fallback = getFallbackResponse(processed);
        learningEngine.recordInteraction(userInput, fallback, false);
        return fallback;
    }

    private String findExactKnowledgeMatch(String processed) {
        // direct exact key lookup
        if (knowledgeBase.containsKey(processed)) {
            return knowledgeBase.get(processed);
        }
        return null;
    }

    private String findPatternMatch(String processed) {
        // attempt to find any key that matches as a whole word inside input
        for (Map.Entry<String, String> entry : knowledgeBase.entrySet()) {
            String key = entry.getKey();
            // use word-boundary regex so "time" doesn't match "timer" etc.
            Pattern p = Pattern.compile("\\b" + Pattern.quote(key) + "\\b");
            Matcher m = p.matcher(processed);
            if (m.find()) return entry.getValue();
        }
        return null;
    }

    private boolean isMathExpression(String processed) {
        // detect expressions with two numbers and one operator (+ - * /)
        // supports floats as well
        Pattern mathPattern = Pattern.compile(".*\\b\\d+(?:\\.\\d+)?\\s*[+\\-*/]\\s*\\d+(?:\\.\\d+)?\\b.*");
        return mathPattern.matcher(processed).matches() || processed.contains("calculate") || processed.startsWith("what is");
    }

    private String calculateMath(String processed) {
        try {
            // find first occurrence of "<num> <op> <num>"
            Pattern p = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(\\d+(?:\\.\\d+)?)");
            Matcher m = p.matcher(processed);
            if (m.find()) {
                double a = Double.parseDouble(m.group(1));
                String op = m.group(2);
                double b = Double.parseDouble(m.group(3));
                double res;
                switch (op) {
                    case "+": res = a + b; break;
                    case "-": res = a - b; break;
                    case "*": res = a * b; break;
                    case "/":
                        if (b == 0) return "Error: Division by zero is not allowed!";
                        res = a / b;
                        break;
                    default:
                        return "I can only handle basic arithmetic (+, -, *, /).";
                }
                // format: avoid trailing .00 if integer
                if (res == (long) res) {
                    return String.format("The result of %.0f %s %.0f = %.0f", a, op, b, res);
                } else {
                    return String.format("The result of %.4f %s %.4f = %.4f", a, op, b, res);
                }
            } else {
                return "Please provide a simple expression like '5 + 3' or '10 / 2'.";
            }
        } catch (Exception e) {
            return "Sorry, I couldn't calculate that. Try a simpler expression like '5 + 3'.";
        }
    }

    private String getContextualResponse(String processed) {
        if (processed.contains("how are you")) {
            return "I'm doing great, thanks for asking! How about you?";
        }
        if (processed.contains("what is your name") || processed.contains("what's your name")) {
            return "I'm ChatBot — your friendly Java assistant. What's your name?";
        }
        if (processed.contains("how old are you") || processed.contains("what's your age")) {
            return "I don't age like humans. I'm continuously learning!";
        }
        if (processed.contains("where are you") || processed.contains("where do you live")) {
            return "I live inside this application on your computer.";
        }
        if (processed.contains("thank")) {
            return "You're welcome! Happy to help.";
        }
        return null;
    }

    private String getFallbackResponse(String processed) {
        if (processed.endsWith("?")) {
            return "That's an interesting question — I'm still learning and don't have a precise answer yet. Could you rephrase or teach me using 'Train Bot'?";
        }
        if (processed.length() < 6) {
            return "Hmm, I didn't understand that. Could you provide more details?";
        }
        return "I'm still learning and don't have a response for that yet. Use 'Train Bot' to teach me new Q&A pairs!";
    }

    // training data management
    public void addTrainingData(String question, String answer) {
        if (question == null || answer == null) return;
        String qKey = nlpProcessor.preprocess(question);
        // avoid duplicates in trainingData and knowledgeBase
        boolean exists = trainingData.stream().anyMatch(te -> te.question.equalsIgnoreCase(question.trim()));
        if (!exists) {
            TrainingExample ex = new TrainingExample(question.trim(), answer.trim());
            trainingData.add(ex);
            knowledgeBase.put(qKey, answer.trim());
            learningEngine.addTrainingExample(qKey, answer.trim());
        } else {
            // update answer if changed
            knowledgeBase.put(qKey, answer.trim());
        }
    }

    public void saveTrainingData() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(trainingFile))) {
            for (TrainingExample ex : trainingData) {
                // escape separator '|' by replacing with space to keep format simple
                String q = ex.question.replace("|", " ");
                String a = ex.answer.replace("|", " ");
                writer.println(q + "|" + a);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadTrainingData() {
        trainingData.clear();
        // reload defaults first
        initializeDefaultKnowledge();
        if (!trainingFile.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(trainingFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|", 2);
                if (parts.length == 2) {
                    String q = parts[0].trim();
                    String a = parts[1].trim();
                    if (!q.isEmpty() && !a.isEmpty()) {
                        addTrainingData(q, a);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Map<String, Integer> getQuestionFrequency() {
        return questionFrequency;
    }

    public List<TrainingExample> getTrainingData() {
        return trainingData;
    }
}

class NLPProcessor {
    private Set<String> stopWords;
    private Map<String, String> synonyms;

    public NLPProcessor() {
        initializeStopWords();
        initializeSynonyms();
    }

    private void initializeStopWords() {
        stopWords = new HashSet<>(Arrays.asList(
                "a","an","and","are","as","at","be","by","for","from","has","he","in","is","it","its",
                "of","on","that","the","to","was","will","with","i","you","your","me","my","this","but",
                "they","have","had","what","when","where","who","why","how","can","could","would","should",
                "may","might","do","does","did","am","were","been","being","isn't","aren't","don't","can't"
        ));
    }

    private void initializeSynonyms() {
        synonyms = new HashMap<>();
        synonyms.put("hello", "hi");
        synonyms.put("hey", "hi");
        synonyms.put("goodbye", "bye");
        synonyms.put("see you", "bye");
        synonyms.put("thanks", "thank you");
        synonyms.put("thx", "thank you");
        synonyms.put("what's", "what is");
        synonyms.put("how's", "how is");
        synonyms.put("where's", "where is");
        synonyms.put("who's", "who is");
        synonyms.put("it's", "it is");
        synonyms.put("that's", "that is");
    }

    public String preprocess(String input) {
        if (input == null) return "";
        String processed = input.toLowerCase().trim();

        // Replace common contractions/synonyms first
        for (Map.Entry<String, String> e : synonyms.entrySet()) {
            processed = processed.replace(e.getKey(), " " + e.getValue() + " ");
        }

        // Remove punctuation except math operators and keep whitespace
        processed = processed.replaceAll("[^a-z0-9\\s+\\-*/?.]", " ");

        // Normalize whitespace
        processed = processed.replaceAll("\\s+", " ").trim();

        return processed;
    }

    public String extractKeywords(String input) {
        String processed = preprocess(input);
        String[] words = processed.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!stopWords.contains(w) && w.length() > 2) {
                sb.append(w).append(" ");
            }
        }
        return sb.toString().trim();
    }

    public double calculateSimilarity(String text1, String text2) {
        if (text1 == null || text2 == null) return 0.0;
        Set<String> words1 = new HashSet<>(Arrays.asList(preprocess(text1).split("\\s+")));
        Set<String> words2 = new HashSet<>(Arrays.asList(preprocess(text2).split("\\s+")));
        words1.removeIf(String::isEmpty);
        words2.removeIf(String::isEmpty);

        Set<String> intersection = new HashSet<>(words1);
        intersection.retainAll(words2);

        Set<String> union = new HashSet<>(words1);
        union.addAll(words2);

        if (union.isEmpty()) return 0.0;
        return (double) intersection.size() / union.size();
    }
}

class LearningEngine {
    private Map<String, List<String>> responsePatterns;
    private Map<String, Integer> responseSuccess;
    private List<TrainingExample> trainingExamples;

    public LearningEngine() {
        responsePatterns = new HashMap<>();
        responseSuccess = new HashMap<>();
        trainingExamples = new ArrayList<>();
    }

    public void recordInteraction(String userInput, String botResponse, boolean wasSuccessful) {
        if (userInput == null || botResponse == null) return;
        String key = userInput.toLowerCase().trim();

        responsePatterns.computeIfAbsent(key, k -> new ArrayList<>()).add(botResponse);

        String responseKey = key + " -> " + botResponse;
        responseSuccess.put(responseKey, responseSuccess.getOrDefault(responseKey, 0) + (wasSuccessful ? 1 : -1));
    }

    public String generateResponse(String userInput) {
        if (userInput == null) return null;
        String key = userInput.toLowerCase().trim();

        // Direct learned responses
        if (responsePatterns.containsKey(key)) {
            List<String> responses = responsePatterns.get(key);
            String best = null;
            int bestScore = Integer.MIN_VALUE;
            for (String r : responses) {
                String rk = key + " -> " + r;
                int score = responseSuccess.getOrDefault(rk, 0);
                if (score > bestScore) {
                    bestScore = score;
                    best = r;
                }
            }
            if (best != null && bestScore >= 0) return best;
        }

        // Fuzzy match: compare to existing pattern keys
        double threshold = 0.6;
        for (Map.Entry<String, List<String>> entry : responsePatterns.entrySet()) {
            double similarity = new NLPProcessor().calculateSimilarity(userInput, entry.getKey());
            if (similarity >= threshold) {
                List<String> rs = entry.getValue();
                if (!rs.isEmpty()) return rs.get(0);
            }
        }

        return null;
    }

    public void addTrainingExample(String question, String answer) {
        if (question == null || answer == null) return;
        TrainingExample ex = new TrainingExample(question.trim(), answer.trim());
        trainingExamples.add(ex);
        // update responsePatterns
        String key = question.trim().toLowerCase();
        responsePatterns.computeIfAbsent(key, k -> new ArrayList<>()).add(answer.trim());
    }

    public List<TrainingExample> getTrainingExamples() {
        return trainingExamples;
    }

    public Map<String, Integer> getResponseSuccess() {
        return responseSuccess;
    }
}

class TrainingExample {
    public String question;
    public String answer;

    public TrainingExample(String question, String answer) {
        this.question = question;
        this.answer = answer;
    }

    @Override
    public String toString() {
        return "Q: " + question + " | A: " + answer;
    }
}