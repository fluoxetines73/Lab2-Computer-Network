package Lab2;

import javax.swing.*;
import java.awt.*;

public class ChatClientUI extends JFrame {
    private JTextField hostField, portField, userField;
    private JButton connectBtn, disconnectBtn, sendBtn, clearBtn;
    private JTextArea chatArea;
    private JTextField inputField;
    private DefaultListModel<String> sideModel;
    private JList<String> sideList;
    private JLabel statusLabel;

    public ChatClientUI() {
        super("Chat Client");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 560);
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        // Header (connection bar)
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Host:"));
        hostField = new JTextField("127.0.0.1", 10);
        top.add(hostField);
        top.add(new JLabel("Port:"));
        portField = new JTextField("5000", 6);
        top.add(portField);
        top.add(new JLabel("Username:"));
        userField = new JTextField("alice", 10);
        top.add(userField);
        connectBtn = new JButton("Connect");
        disconnectBtn = new JButton("Disconnect");
        disconnectBtn.setEnabled(false);
        top.add(connectBtn);
        top.add(disconnectBtn);
        add(top, BorderLayout.NORTH);

        // Left: danh sách user/phòng
        sideModel = new DefaultListModel<>();
        sideList = new JList<>(sideModel);
        sideList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sideModel.addElement("#general");
        sideModel.addElement("#random");
        sideModel.addElement("@bob");
        JScrollPane leftScroll = new JScrollPane(sideList);
        leftScroll.setPreferredSize(new Dimension(220, 0));

        // Center: vùng chat
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        JScrollPane chatScroll = new JScrollPane(chatArea);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftScroll, chatScroll);
        split.setResizeWeight(0.25);
        add(split, BorderLayout.CENTER);

        // ==== BOTTOM: input + buttons + status (tất cả trong MỘT panel) ====
        JPanel bottom = new JPanel();
        bottom.setLayout(new BorderLayout(6, 6));
        bottom.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        // row nhập + nút
        JPanel inputRow = new JPanel(new BorderLayout(6, 6));
        inputField = new JTextField();
        inputField.setToolTipText("Type a message and press Enter");
        inputRow.add(inputField, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        clearBtn = new JButton("Clear");
        sendBtn = new JButton("Send");
        btnRow.add(clearBtn);
        btnRow.add(sendBtn);
        inputRow.add(btnRow, BorderLayout.EAST);

        // status
        statusLabel = new JLabel("Disconnected");
        JPanel statusRow = new JPanel(new BorderLayout());
        statusRow.add(statusLabel, BorderLayout.WEST);

        bottom.add(inputRow, BorderLayout.CENTER);
        bottom.add(statusRow, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);
        // ==== END BOTTOM ====

        // ====== Hook để sau này gắn logic mạng ======
        connectBtn.addActionListener(e -> {
            connectBtn.setEnabled(false);
            disconnectBtn.setEnabled(true);
            statusLabel.setText("Connected to " + hostField.getText() + ":" + portField.getText());
            appendChat("[System] Connected as " + userField.getText());
            // TODO: mở Socket, start receiver thread
        });

        disconnectBtn.addActionListener(e -> {
            connectBtn.setEnabled(true);
            disconnectBtn.setEnabled(false);
            statusLabel.setText("Disconnected");
            appendChat("[System] Disconnected.");
            // TODO: đóng Socket, dừng receiver thread
        });

        sendBtn.addActionListener(e -> sendCurrentMessage());
        inputField.addActionListener(e -> sendCurrentMessage()); // Enter to send
        clearBtn.addActionListener(e -> chatArea.setText(""));

        sideList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String target = sideList.getSelectedValue();
                appendChat("[System] Switched to: " + target);
                // TODO: đổi kênh/phòng, filter hiển thị, v.v.
            }
        });

        // Phím tắt Ctrl+Enter để gửi
        inputField.getInputMap().put(KeyStroke.getKeyStroke("ctrl ENTER"), "sendMsg");
        inputField.getActionMap().put("sendMsg", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                sendCurrentMessage();
            }
        });
    }

    private void sendCurrentMessage() {
        String msg = inputField.getText().trim();
        if (msg.isEmpty())
            return;
        appendChat(userField.getText() + ": " + msg);
        inputField.setText("");
        // TODO: gửi msg qua socket writer.println(msg)
    }

    public void appendChat(String s) {
        chatArea.append(s + "\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatClientUI().setVisible(true));
    }
}
