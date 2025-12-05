import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class Task3 {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatWindow(new Chatbot()).showUI());
    }
}

class ChatWindow {
    private final Chatbot bot;
    private JFrame frame;
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendButton;

    ChatWindow(Chatbot bot) { this.bot = bot; }

    void showUI() {
        frame = new JFrame("AI Chatbot");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(700, 520);
        frame.setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10,10));
        root.setBorder(new EmptyBorder(12,12,12,12));
        root.setBackground(Color.WHITE);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        JScrollPane scroll = new JScrollPane(chatArea);

        JPanel inputPanel = new JPanel(new BorderLayout(8,8));
        inputField = new JTextField();
        inputField.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        sendButton = new JButton("Send");
        sendButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));

        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        root.add(scroll, BorderLayout.CENTER);
        root.add(inputPanel, BorderLayout.SOUTH);
        frame.setContentPane(root);

        Action sendAction = new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { sendMessage(); }
        };
        inputField.addActionListener(sendAction);
        sendButton.addActionListener(sendAction);

        append("Assistant", "Hello! I'm your AI chatbot. How can I help today?");
        frame.setVisible(true);
        inputField.requestFocusInWindow();
    }

    private void sendMessage() {
        String userText = inputField.getText().trim();
        if (userText.isEmpty()) return;
        inputField.setText("");
        append("You", userText);
        String reply = bot.reply(userText);
        append("Assistant", reply);
    }

    private void append(String speaker, String text) {
        chatArea.append(speaker + ": " + text + "\n\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }
}

class Chatbot {
    private final NLP nlp = new NLP();
    private final Map<String, List<String>> intents = new HashMap<>();
    private final Map<String, String> intentResponses = new HashMap<>();
    private final List<FAQ> faqs = new ArrayList<>();

    Chatbot() {
        intents.put("greet", List.of("hello","hi","hey","good morning","good evening"));
        intents.put("bye", List.of("bye","goodbye","see you","see ya","later"));
        intents.put("thanks", List.of("thanks","thank you","thx","ty"));
        intents.put("help", List.of("help","support","assist","how to","guide"));
        intents.put("hours", List.of("hours","open","opening","closing","time"));

        intentResponses.put("greet", "Hi! How can I help you today?");
        intentResponses.put("bye", "Goodbye! Have a great day.");
        intentResponses.put("thanks", "You're welcome!");
        intentResponses.put("help", "You can ask me about features, usage, and common questions.");
        intentResponses.put("hours", "We're available 24/7 online.");

        faqs.add(new FAQ("How do I reset my password?", "Go to Settings → Security → Reset Password, then follow the prompts."));
        faqs.add(new FAQ("How to contact support?", "Email support@example.com or use the Help menu to open a ticket."));
        faqs.add(new FAQ("What payment methods are accepted?", "We accept credit/debit cards and UPI."));
        faqs.add(new FAQ("How to update the app?", "Visit the downloads page and install the latest version."));
        faqs.add(new FAQ("Where can I find documentation?", "See the Docs section on our website for guides and API references."));
    }

    String reply(String userText) {
        String normalized = userText.toLowerCase(Locale.ROOT).trim();

        String intent = detectIntent(normalized);
        if (intent != null) return intentResponses.get(intent);

        FAQ best = bestFAQMatch(normalized);
        if (best != null) return best.answer;

        return smallTalkOrFallback(normalized);
    }

    private String detectIntent(String text) {
        List<String> toks = nlp.tokens(text);
        for (Map.Entry<String, List<String>> e : intents.entrySet()) {
            for (String kw : e.getValue()) {
                if (text.contains(kw) || toks.containsAll(nlp.tokens(kw))) return e.getKey();
            }
        }
        return null;
    }

    private FAQ bestFAQMatch(String text) {
        List<String> qTokens = nlp.tokens(text);
        if (qTokens.isEmpty()) return null;
        Map<String, Double> qVec = nlp.tf(qTokens);
        double bestScore = 0.0;
        FAQ best = null;
        for (FAQ f : faqs) {
            List<String> ft = nlp.tokens(f.question.toLowerCase(Locale.ROOT));
            Map<String, Double> fVec = nlp.tf(ft);
            double score = nlp.cosine(qVec, fVec);
            if (score > bestScore) { bestScore = score; best = f; }
        }
        if (bestScore >= 0.25) return best;
        return null;
    }

    private String smallTalkOrFallback(String text) {
        if (text.endsWith("?")) return "I'm not sure yet, but I'm learning. Could you provide more details?";
        if (text.length() < 4) return "Could you elaborate a bit more?";
        return "I didn't fully get that. Try rephrasing or ask about help, hours, or FAQs.";
    }
}

class NLP {
    private final Set<String> stop = new HashSet<>(List.of(
            "a","an","the","is","are","to","of","and","or","in","on","for","with","at","by","it","this","that","be","as","from","we","you","i"
    ));

    List<String> tokens(String s) {
        if (s == null || s.isBlank()) return List.of();
        String cleaned = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\s]", " ");
        String[] parts = cleaned.trim().split("\\s+");
        List<String> out = new ArrayList<>();
        for (String p : parts) {
            if (p.isBlank()) continue;
            if (stop.contains(p)) continue;
            out.add(stem(p));
        }
        return out;
    }

    String stem(String w) {
        if (w.length() <= 3) return w;
        String r = w;
        for (String suf : List.of("ing","ed","ly","es","s")) {
            if (r.endsWith(suf) && r.length() - suf.length() >= 3) {
                r = r.substring(0, r.length() - suf.length());
                break;
            }
        }
        return r;
    }

    Map<String, Double> tf(List<String> toks) {
        Map<String, Double> m = new HashMap<>();
        for (String t : toks) m.put(t, m.getOrDefault(t, 0.0) + 1.0);
        double norm = Math.max(1.0, toks.size());
        for (Map.Entry<String, Double> e : m.entrySet()) e.setValue(e.getValue() / norm);
        return m;
    }

    double cosine(Map<String, Double> a, Map<String, Double> b) {
        Set<String> keys = new HashSet<>();
        keys.addAll(a.keySet());
        keys.addAll(b.keySet());
        double dot = 0, na = 0, nb = 0;
        for (String k : keys) {
            double va = a.getOrDefault(k, 0.0);
            double vb = b.getOrDefault(k, 0.0);
            dot += va * vb;
            na += va * va;
            nb += vb * vb;
        }
        double denom = Math.sqrt(na) * Math.sqrt(nb);
        return denom == 0 ? 0 : dot / denom;
    }
}

class FAQ {
    final String question;
    final String answer;
    FAQ(String q, String a) { this.question = q; this.answer = a; }
}
