package com.school.ui;

import com.school.dao.UserDAO;
import com.school.model.User;

import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JFrame {
    private final JTextField txtUsername = new JTextField(20);
    private final JPasswordField txtPassword = new JPasswordField(20);
    private final UserDAO userDAO = new UserDAO();

    public LoginFrame() {
        setTitle("School Management System - Login");
        setSize(420, 260);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JLabel lblTitle = new JLabel("Nidaamka Maamulka Dugsiga (Login)", SwingConstants.CENTER);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblTitle.setBorder(BorderFactory.createEmptyBorder(15, 10, 5, 10));
        add(lblTitle, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(10, 25, 10, 25));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Username:"), gbc);

        gbc.gridx = 1;
        formPanel.add(txtUsername, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(new JLabel("Password:"), gbc);

        gbc.gridx = 1;
        formPanel.add(txtPassword, gbc);

        JButton btnLogin = new JButton("Soo Gal (Login)");
        btnLogin.addActionListener(e -> handleLogin());

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(14, 6, 4, 6);
        formPanel.add(btnLogin, gbc);

        add(formPanel, BorderLayout.CENTER);
        getRootPane().setDefaultButton(btnLogin);
    }

    private void handleLogin() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword()).trim();

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Fadlan geli username iyo password.", "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            User user = userDAO.authenticate(username, password);
            if (user == null) {
                JOptionPane.showMessageDialog(this, "Username ama Password waa khalad!", "Khalad Gelitaan", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String role = user.getRole() == null ? "" : user.getRole().trim().toUpperCase();

            switch (role) {
                case "PRINCIPAL":
                case "ADMIN":
                    new PrincipalDashboard(user).setVisible(true);
                    dispose();
                    break;
                case "ACADEMIC":
                case "ACADEMIC_MANAGER":
                case "ACADEMICS":
                    new AcademicDashboard(user).setVisible(true);
                    dispose();
                    break;
                case "FINANCE":
                case "FINANCE_MANAGER":
                case "ACCOUNTANT":
                    new FinanceDashboard(user).setVisible(true);
                    dispose();
                    break;
                case "TRANSPORT":
                case "TRANSPORT_MANAGER":
                    new TransportDashboard(user).setVisible(true);
                    dispose();
                    break;
                default:
                    JOptionPane.showMessageDialog(
                            this,
                            "Doorka (" + user.getRole() + ") shaashaddiisa weli lama dhisin.",
                            "Xog",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    break;
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad xidhiidhka database-ka: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}