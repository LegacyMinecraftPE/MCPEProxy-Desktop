package net.eqozqq.mcpeproxy;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class MainFrame extends JFrame {

    private JTextField addressField;
    private JTextField portField;
    private JButton toggleButton;
    private JLabel statusLabel;

    private UdpProxy udpProxy;
    private Thread proxyThread;

    private DefaultListModel<Server> listModel;
    private JList<Server> serverList;

    private final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 42);
    private final Font LABEL_FONT = new Font("Segoe UI", Font.PLAIN, 18);
    private final Font INPUT_FONT = new Font("Segoe UI", Font.PLAIN, 20);
    private final Font BUTTON_FONT = new Font("Segoe UI", Font.BOLD, 22);
    private final Font LIST_FONT = new Font("Segoe UI", Font.PLAIN, 20);

    public MainFrame() {
        setTitle("MCPE Proxy");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 700);
        setResizable(false);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(LABEL_FONT);
        
        tabbedPane.addTab("Home", createHomePanel());
        tabbedPane.addTab("Servers", createServersPanel());

        add(tabbedPane);
    }

    private JPanel createHomePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));

        panel.add(Box.createVerticalGlue());
        JLabel titleLabel = new JLabel("MCPE Proxy");
        titleLabel.setFont(TITLE_FONT);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(titleLabel);

        panel.add(Box.createRigidArea(new Dimension(0, 50)));

        addressField = new JTextField();
        addressField.setFont(INPUT_FONT);
        addressField.setHorizontalAlignment(JTextField.CENTER);
        addressField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        addressField.putClientProperty("JTextField.placeholderText", "Server address");
        panel.add(addressField);

        panel.add(Box.createRigidArea(new Dimension(0, 20)));

        portField = new JTextField("19132");
        portField.setFont(INPUT_FONT);
        portField.setHorizontalAlignment(JTextField.CENTER);
        portField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        portField.putClientProperty("JTextField.placeholderText", "Server port");
        panel.add(portField);

        panel.add(Box.createRigidArea(new Dimension(0, 40)));

        toggleButton = new JButton("Enable Proxy");
        toggleButton.setFont(BUTTON_FONT);
        toggleButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        toggleButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        toggleButton.addActionListener(e -> toggleProxy());
        panel.add(toggleButton);

        panel.add(Box.createRigidArea(new Dimension(0, 20)));

        statusLabel = new JLabel("Status: Stopped");
        statusLabel.setFont(LABEL_FONT);
        statusLabel.setForeground(Color.GRAY);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(statusLabel);

        panel.add(Box.createVerticalGlue());

        return panel;
    }

    private JPanel createServersPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        listModel = new DefaultListModel<>();
        List<Server> servers = ServerStorage.loadServers();
        for (Server s : servers) {
            listModel.addElement(s);
        }

        serverList = new JList<>(listModel);
        serverList.setFont(LIST_FONT);
        serverList.setFixedCellHeight(60);
        serverList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        
        JPopupMenu contextMenu = new JPopupMenu();
        JMenuItem editItem = new JMenuItem("Edit");
        editItem.setFont(LABEL_FONT);
        JMenuItem deleteItem = new JMenuItem("Delete");
        deleteItem.setFont(LABEL_FONT);
        contextMenu.add(editItem);
        contextMenu.add(deleteItem);

        serverList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    serverList.setSelectedIndex(serverList.locationToIndex(e.getPoint()));
                    if (serverList.getSelectedIndex() != -1) {
                        contextMenu.show(serverList, e.getX(), e.getY());
                    }
                } else if (e.getClickCount() == 2) {
                    Server selected = serverList.getSelectedValue();
                    if (selected != null) {
                        startProxyForServer(selected);
                    }
                }
            }
        });

        editItem.addActionListener(e -> showAddEditDialog(serverList.getSelectedValue()));
        deleteItem.addActionListener(e -> deleteServer(serverList.getSelectedValue()));

        JScrollPane scrollPane = new JScrollPane(serverList);
        scrollPane.setBorder(null);
        panel.add(scrollPane, BorderLayout.CENTER);

        JButton addButton = new JButton("Add Server");
        addButton.setFont(BUTTON_FONT);
        addButton.setPreferredSize(new Dimension(0, 70));
        addButton.addActionListener(e -> showAddEditDialog(null));
        panel.add(addButton, BorderLayout.SOUTH);

        return panel;
    }

    private void toggleProxy() {
        if (udpProxy != null && udpProxy.isRunning()) {
            stopProxy();
        } else {
            String address = addressField.getText().trim();
            String portStr = portField.getText().trim();

            if (address.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Error: Invalid address");
                return;
            }

            int port;
            try {
                port = Integer.parseInt(portStr);
                if (port < 1 || port > 65535) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Error: Invalid port");
                return;
            }

            startProxy(address, port);
        }
    }

    private void startProxy(String address, int port) {
        udpProxy = new UdpProxy(address, port);
        proxyThread = new Thread(() -> udpProxy.run());
        proxyThread.start();
        
        updateUI(true);
    }

    private void stopProxy() {
        if (udpProxy != null) {
            udpProxy.stop();
        }
        updateUI(false);
    }

    private void updateUI(boolean running) {
        SwingUtilities.invokeLater(() -> {
            if (running) {
                toggleButton.setText("Disable Proxy");
                statusLabel.setText("Status: Running on 0.0.0.0:19132");
                statusLabel.setForeground(new Color(100, 200, 100));
                addressField.setEnabled(false);
                portField.setEnabled(false);
            } else {
                toggleButton.setText("Enable Proxy");
                statusLabel.setText("Status: Stopped");
                statusLabel.setForeground(Color.GRAY);
                addressField.setEnabled(true);
                portField.setEnabled(true);
            }
        });
    }

    private void startProxyForServer(Server server) {
        JTabbedPane tabs = (JTabbedPane) getContentPane().getComponent(0);
        tabs.setSelectedIndex(0);
        addressField.setText(server.getAddress());
        portField.setText(String.valueOf(server.getPort()));
        
        if (udpProxy != null && udpProxy.isRunning()) {
            stopProxy();
        }
        startProxy(server.getAddress(), server.getPort());
    }

    private void showAddEditDialog(Server serverToEdit) {
        JTextField addrField = new JTextField(serverToEdit != null ? serverToEdit.getAddress() : "");
        addrField.setFont(INPUT_FONT);
        addrField.putClientProperty("JTextField.placeholderText", "Server address");
        
        JTextField pField = new JTextField(serverToEdit != null ? String.valueOf(serverToEdit.getPort()) : "");
        pField.setFont(INPUT_FONT);
        pField.putClientProperty("JTextField.placeholderText", "Server port");
        
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 10));
        panel.add(addrField);
        panel.add(pField);
        
        panel.setPreferredSize(new Dimension(300, 100));

        int result = JOptionPane.showConfirmDialog(this, panel, 
                serverToEdit == null ? "Add Server" : "Edit Server", 
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String address = addrField.getText().trim();
            String portStr = pField.getText().trim();

            if (address.isEmpty()) return;

            int port;
            try {
                port = Integer.parseInt(portStr);
            } catch (NumberFormatException e) {
                return;
            }

            if (serverToEdit != null) {
                serverToEdit.setAddress(address);
                serverToEdit.setPort(port);
            } else {
                listModel.addElement(new Server(address, port));
            }
            
            saveList();
            serverList.repaint();
        }
    }

    private void deleteServer(Server server) {
        if (server != null) {
            listModel.removeElement(server);
            saveList();
        }
    }

    private void saveList() {
        List<Server> servers = java.util.Collections.list(listModel.elements());
        ServerStorage.saveServers(servers);
    }
}