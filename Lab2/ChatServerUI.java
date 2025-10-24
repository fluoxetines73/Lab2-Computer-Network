package Lab2;

import javax.swing.*;
import java.awt.*;

public class ChatServerUI extends JFrame {
    private JTextField portField;
    private JButton startBtn, stopBtn;
    private JTextArea logArea;
    private JList<String> clientList;
    private DefaultListModel<String> clientModel;
    private JLabel statusLabel;

    public ChatServerUI() {
        super("Chat Server");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(800, 500);
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        // Top (control bar)
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Port:"));
        portField = new JTextField("5000", 8);
        top.add(portField);
        startBtn = new JButton("Start");
        stopBtn = new JButton("Stop");
        stopBtn.setEnabled(false);
        top.add(startBtn);
        top.add(stopBtn);
        add(top, BorderLayout.NORTH);

        // Center split: log (left) + client list (right)
        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane logScroll = new JScrollPane(logArea);

        clientModel = new DefaultListModel<>();
        clientList = new JList<>(clientModel);
        JScrollPane clientScroll = new JScrollPane(clientList);
        clientScroll.setPreferredSize(new Dimension(220, 0));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, logScroll, clientScroll);
        split.setResizeWeight(0.75);
        add(split, BorderLayout.CENTER);

        // Footer: status
        statusLabel = new JLabel("Stopped");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        add(statusLabel, BorderLayout.SOUTH);

        // ====== Hook để sau này gắn logic mạng ======
        startBtn.addActionListener(e -> {
            startBtn.setEnabled(false);
            stopBtn.setEnabled(true);
            statusLabel.setText("Running on port " + portField.getText());
            appendLog("[Server] Started.");
            // TODO: tạo ServerSocket, thread accept, thêm client vào clientModel
        });

        stopBtn.addActionListener(e -> {
            stopBtn.setEnabled(false);
            startBtn.setEnabled(true);
            statusLabel.setText("Stopped");
            appendLog("[Server] Stopped.");
            // TODO: đóng ServerSocket & ngắt clients, clear clientModel
        });
    }

    public void appendLog(String s) {
        logArea.append(s + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    // Demo chạy
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatServerUI().setVisible(true));
    }
}
