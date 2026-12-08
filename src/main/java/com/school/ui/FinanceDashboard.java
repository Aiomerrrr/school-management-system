package com.school.ui;

import com.school.model.User;
import com.school.util.DBConnection;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class FinanceDashboard extends JFrame {
    private static final Color CARD_BG = Color.WHITE;
    private static final Color CARD_HOVER_BG = new Color(227, 242, 253);
    private static final Color CARD_BORDER = new Color(180, 195, 210);
    private static final Color CARD_HOVER_BORDER = new Color(25, 118, 210);

    private final User currentUser;
    private final JTabbedPane tabs = new JTabbedPane();

    private final JLabel lblTotalBilled = new JLabel("$0.00");
    private final JLabel lblTotalCollected = new JLabel("$0.00");
    private final JLabel lblTotalBalance = new JLabel("$0.00");
    private final JLabel lblUnpaidCount = new JLabel("0");

    private final DefaultTableModel feesModel = new DefaultTableModel(
            new String[]{"Fee ID", "Student Code", "Student Name", "Class", "Term", "Total Fee", "Paid", "Balance", "Status", "Payment Date", "Method"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            if (columnIndex == 0) {
                return Integer.class;
            }
            if (columnIndex >= 5 && columnIndex <= 7) {
                return Double.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> feesSorter = new TableRowSorter<>(feesModel);
    private final JTextField txtSearchFees = new JTextField(26);
    private JTable feesTable;

    private final DefaultTableModel expensesModel = new DefaultTableModel(
            new String[]{"Exp ID", "Category", "Description", "Amount", "Date", "Method"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            if (columnIndex == 0) {
                return Integer.class;
            }
            if (columnIndex == 3) {
                return Double.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> expensesSorter = new TableRowSorter<>(expensesModel);
    private final JTextField txtSearchExpenses = new JTextField(26);
    private JTable expensesTable;

    public FinanceDashboard(User user) {
        this.currentUser = user;
        setTitle("Finance Dashboard - " + user.getFullName());
        setSize(1180, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout(10, 10));
        add(buildHeaderPanel(), BorderLayout.NORTH);

        ensureExpensesTableExists();

        tabs.addTab("Guudmar (Overview)", buildOverviewPanel());
        tabs.addTab("Lacagaha Ardayda (Student Fees)", buildFeesPanel());
        tabs.addTab("Kharashaadka (Expenses)", buildExpensesPanel());
        add(tabs, BorderLayout.CENTER);

        refreshAllData();
    }

    private void ensureExpensesTableExists() {
        String sql = "CREATE TABLE IF NOT EXISTS expenses (" +
                     "expense_id INT AUTO_INCREMENT PRIMARY KEY, " +
                     "category VARCHAR(60) NOT NULL, " +
                     "description VARCHAR(200), " +
                     "amount DECIMAL(10,2) NOT NULL, " +
                     "expense_date DATE NOT NULL, " +
                     "payment_method VARCHAR(40) DEFAULT 'Cash', " +
                     "recorded_by INT NULL, " +
                     "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
        try (Connection conn = DBConnection.getConnection(); Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (Exception ignored) {
        }
    }

    private void refreshAllData() {
        loadOverviewStats();
        loadFeesTable();
        loadExpensesTable();
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel title = new JLabel("Xarunta Maamulka Maaliyadda (Finance)");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightPanel.add(new JLabel("Logged in: " + currentUser.getFullName() + " [" + currentUser.getRole() + "]"));

        JButton btnRefresh = new JButton("Cusboonaysii (Refresh)");
        btnRefresh.addActionListener(e -> refreshAllData());

        JButton btnLogout = new JButton("Ka Bax (Logout)");
        btnLogout.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        rightPanel.add(btnRefresh);
        rightPanel.add(btnLogout);

        header.add(title, BorderLayout.WEST);
        header.add(rightPanel, BorderLayout.EAST);
        return header;
    }

    private JPanel buildOverviewPanel() {
        JPanel grid = new JPanel(new GridLayout(2, 2, 15, 15));
        grid.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        grid.add(createInteractiveStatCard(
                "Wadarta Lacagta la Dalbay (Total Billed)",
                "Guji si aad u eegto diiwaanka fee-ga ardayda",
                lblTotalBilled,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Wadarta Lacagta la Helay (Total Collected)",
                "Guji si aad u diiwaangeliso ama u eegto lacagaha la bixiyay",
                lblTotalCollected,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Hadhaaga Guud (Total Balance)",
                "Guji si aad u hubiso ardayda uu hadhaagu ka saaran yahay",
                lblTotalBalance,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Diiwaanno Aan Dhammaystirnayn (Pending / Partial)",
                "Guji si aad u maareyso lacagaha dhiman",
                lblUnpaidCount,
                () -> tabs.setSelectedIndex(1)
        ));

        return grid;
    }

    private JPanel createInteractiveStatCard(String labelText, String hintText, JLabel valueLabel, Runnable onClickAction) {
        JPanel card = new JPanel(new BorderLayout(5, 5));
        card.setBackground(CARD_BG);
        card.setOpaque(true);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        JLabel lblTitle = new JLabel(labelText);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 15));

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel lblHint = new JLabel(hintText, SwingConstants.CENTER);
        lblHint.setFont(new Font("SansSerif", Font.ITALIC, 12));
        lblHint.setForeground(new Color(90, 100, 110));

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(lblHint, BorderLayout.SOUTH);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                card.setBackground(CARD_HOVER_BG);
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(CARD_HOVER_BORDER, 2),
                        BorderFactory.createEmptyBorder(14, 14, 14, 14)
                ));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBackground(CARD_BG);
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(CARD_BORDER, 1),
                        BorderFactory.createEmptyBorder(15, 15, 15, 15)
                ));
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && onClickAction != null) {
                    onClickAction.run();
                }
            }
        });

        return card;
    }

    private JPanel createSearchBar(String labelText, JTextField searchField, TableRowSorter<?> sorter) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.add(new JLabel(labelText));
        bar.add(searchField);

        JButton btnClear = new JButton("Nadiifi");
        btnClear.addActionListener(e -> searchField.setText(""));
        bar.add(btnClear);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void filter() {
                String query = searchField.getText().trim();
                if (query.isEmpty()) {
                    sorter.setRowFilter(null);
                } else {
                    sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(query)));
                }
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                filter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filter();
            }
        });

        return bar;
    }

    private JPanel buildFeesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Fee (Arday / Code / Fasal / Term / Status / Method):", txtSearchFees, feesSorter), BorderLayout.NORTH);

        feesTable = new JTable(feesModel);
        feesTable.setRowSorter(feesSorter);
        feesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(feesTable), BorderLayout.CENTER);

        JButton btnFullReport = new JButton("Warbixin Arday (Grades + Attendance + Fees)");
        btnFullReport.addActionListener(e -> openStudentFullReportDialog());

        JButton btnDeleteFee = new JButton("Tirtir (Delete)");
        btnDeleteFee.addActionListener(e -> deleteSelectedFee());

        JButton btnEditFee = new JButton("Wax ka Beddel (Edit)");
        btnEditFee.addActionListener(e -> showEditFeeDialog());

        JButton btnPayFee = new JButton("Qabo Lacag (Record Payment)");
        btnPayFee.addActionListener(e -> showRecordPaymentDialog());

        JButton btnAddFee = new JButton("Ku Dar Fee Cusub (Add Fee)");
        btnAddFee.addActionListener(e -> showAddFeeDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottomBar.add(btnFullReport);
        bottomBar.add(btnDeleteFee);
        bottomBar.add(btnEditFee);
        bottomBar.add(btnPayFee);
        bottomBar.add(btnAddFee);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildExpensesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Kharash (Category / Description / Date / Method):", txtSearchExpenses, expensesSorter), BorderLayout.NORTH);

        expensesTable = new JTable(expensesModel);
        expensesTable.setRowSorter(expensesSorter);
        expensesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(expensesTable), BorderLayout.CENTER);

        JButton btnDeleteExp = new JButton("Tirtir Kharash (Delete)");
        btnDeleteExp.addActionListener(e -> deleteSelectedExpense());

        JButton btnAddExp = new JButton("Diiwaangeli Kharash (Add Expense)");
        btnAddExp.addActionListener(e -> showAddExpenseDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottomBar.add(btnDeleteExp);
        bottomBar.add(btnAddExp);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private void openStudentFullReportDialog() {
        List<StudentOption> students = fetchStudents();
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiraan arday diiwaangashan.", "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Integer preselectedId = null;
        if (feesTable != null && feesTable.getSelectedRow() != -1) {
            int modelRow = feesTable.convertRowIndexToModel(feesTable.getSelectedRow());
            String code = String.valueOf(feesModel.getValueAt(modelRow, 1));
            for (StudentOption s : students) {
                if (s.code.equals(code)) {
                    preselectedId = s.id;
                    break;
                }
            }
        }

        JComboBox<StudentOption> cmbStudent = new JComboBox<>(students.toArray(new StudentOption[0]));
        if (preselectedId != null) {
            for (int i = 0; i < cmbStudent.getItemCount(); i++) {
                if (cmbStudent.getItemAt(i).id == preselectedId) {
                    cmbStudent.setSelectedIndex(i);
                    break;
                }
            }
        }

        Object[] fields = {"Dooro Ardayga aad rabto Warbixintiisa (Grades + Attendance + Fees):", cmbStudent};
        if (JOptionPane.showConfirmDialog(this, fields, "Warbixinta Dhammaystiran ee Ardayga", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            StudentOption chosen = (StudentOption) cmbStudent.getSelectedItem();
            if (chosen != null) {
                new StudentReportDialog(this, chosen.id, chosen.code, chosen.fullName).setVisible(true);
            }
        }
    }

    private String computeFeeStatus(double totalFee, double paidAmount) {
        if (paidAmount >= totalFee && totalFee > 0) {
            return "Paid";
        }
        if (paidAmount > 0) {
            return "Partial";
        }
        return "Pending";
    }

    private void showAddFeeDialog() {
        List<StudentOption> students = fetchStudents();
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiraan arday diiwaangashan.", "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JComboBox<StudentOption> cmbStudent = new JComboBox<>(students.toArray(new StudentOption[0]));
        JTextField txtTerm = new JTextField("Term 1 - 2026");
        JTextField txtTotalFee = new JTextField("150.00");
        JTextField txtPaid = new JTextField("0.00");
        JTextField txtDate = new JTextField(LocalDate.now().toString());
        JComboBox<String> cmbMethod = new JComboBox<>(new String[]{"Waafi / Zaad", "eDahab", "Bank", "Cash"});

        Object[] fields = {
                "Dooro Ardayga:", cmbStudent,
                "Term (e.g. Term 1 - 2026):", txtTerm,
                "Wadarta Fee-ga ($):", txtTotalFee,
                "Lacagta la Bixiyay ($):", txtPaid,
                "Taariikhda (YYYY-MM-DD):", txtDate,
                "Habka Bixinta (Payment Method):", cmbMethod
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Ku Dar Fee Cusub", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                StudentOption st = (StudentOption) cmbStudent.getSelectedItem();
                if (st == null) {
                    return;
                }
                String term = txtTerm.getText().trim();
                double totalFee = Double.parseDouble(txtTotalFee.getText().trim());
                double paid = Double.parseDouble(txtPaid.getText().trim());
                Date payDate = Date.valueOf(txtDate.getText().trim());
                String method = (String) cmbMethod.getSelectedItem();

                if (term.isEmpty() || totalFee <= 0 || paid < 0 || paid > totalFee) {
                    JOptionPane.showMessageDialog(this,
                            "Fadlan hubi in Term-ku buuxo, Total Fee uu ka weyn yahay 0, Paid-kuna u dhexeeyo 0 ilaa Total Fee.",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                double balance = totalFee - paid;
                String status = computeFeeStatus(totalFee, paid);

                String sql = "INSERT INTO student_fees (student_id, term, total_fee, paid_amount, balance, status, payment_date, payment_method, recorded_by) " +
                             "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, st.id);
                    ps.setString(2, term);
                    ps.setDouble(3, totalFee);
                    ps.setDouble(4, paid);
                    ps.setDouble(5, balance);
                    ps.setString(6, status);
                    ps.setDate(7, payDate);
                    ps.setString(8, method);
                    ps.setInt(9, currentUser.getUserId());
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Fee-ga si guul ah ayaa loo diiwaangeliyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad diiwaangelinta fee-ga: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showRecordPaymentDialog() {
        int selectedRow = feesTable != null ? feesTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro saf ka mid ah jadwalka fee-ga.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = feesTable.convertRowIndexToModel(selectedRow);
        int feeId = (int) feesModel.getValueAt(modelRow, 0);
        String studentInfo = feesModel.getValueAt(modelRow, 1) + " - " + feesModel.getValueAt(modelRow, 2);
        double totalFee = ((Number) feesModel.getValueAt(modelRow, 5)).doubleValue();
        double currentPaid = ((Number) feesModel.getValueAt(modelRow, 6)).doubleValue();
        double currentBalance = ((Number) feesModel.getValueAt(modelRow, 7)).doubleValue();
        String currentMethod = String.valueOf(feesModel.getValueAt(modelRow, 10));

        if (currentBalance <= 0) {
            JOptionPane.showMessageDialog(this, "Ardaygan wax hadhaa ah ugama hadhin fee-gan (Paid).",
                    "Xog", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JTextField txtAddAmount = new JTextField(String.format("%.2f", currentBalance));
        JTextField txtDate = new JTextField(LocalDate.now().toString());
        JComboBox<String> cmbMethod = new JComboBox<>(new String[]{"Waafi / Zaad", "eDahab", "Bank", "Cash"});
        if (currentMethod != null && !currentMethod.isEmpty()) {
            cmbMethod.setSelectedItem(currentMethod);
        }

        Object[] fields = {
                "Ardayga:", new JLabel(studentInfo),
                "Hadhaaga Hadda yaal ($):", new JLabel(String.format("$%.2f", currentBalance)),
                "Lacagta La Bixinayo Hadda ($):", txtAddAmount,
                "Taariikhda Bixinta (YYYY-MM-DD):", txtDate,
                "Habka Bixinta:", cmbMethod
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Qabo Lacag (Record Payment)", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                double payment = Double.parseDouble(txtAddAmount.getText().trim());
                Date payDate = Date.valueOf(txtDate.getText().trim());
                String method = (String) cmbMethod.getSelectedItem();

                if (payment <= 0 || payment > currentBalance + 0.0001) {
                    JOptionPane.showMessageDialog(this,
                            "Lacagtu waa inay ka weyn tahay 0 kana yaraan ama la ekaataa hadhaaga ($" + String.format("%.2f", currentBalance) + ").",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                double newPaid = Math.min(totalFee, currentPaid + payment);
                double newBalance = Math.max(0.0, totalFee - newPaid);
                String newStatus = computeFeeStatus(totalFee, newPaid);

                String sql = "UPDATE student_fees SET paid_amount = ?, balance = ?, status = ?, payment_date = ?, " +
                             "payment_method = ?, recorded_by = ? WHERE fee_id = ?";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setDouble(1, newPaid);
                    ps.setDouble(2, newBalance);
                    ps.setString(3, newStatus);
                    ps.setDate(4, payDate);
                    ps.setString(5, method);
                    ps.setInt(6, currentUser.getUserId());
                    ps.setInt(7, feeId);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Lacagta si guul ah ayaa loo diiwaangeliyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad diiwaangelinta lacagta: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showEditFeeDialog() {
        int selectedRow = feesTable != null ? feesTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro saf ka mid ah jadwalka fee-ga.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = feesTable.convertRowIndexToModel(selectedRow);
        int feeId = (int) feesModel.getValueAt(modelRow, 0);
        String studentInfo = feesModel.getValueAt(modelRow, 1) + " - " + feesModel.getValueAt(modelRow, 2);
        String currentTerm = String.valueOf(feesModel.getValueAt(modelRow, 4));
        String currentTotal = String.valueOf(feesModel.getValueAt(modelRow, 5));
        String currentPaid = String.valueOf(feesModel.getValueAt(modelRow, 6));
        String currentDate = feesModel.getValueAt(modelRow, 9) == null || String.valueOf(feesModel.getValueAt(modelRow, 9)).isEmpty()
                ? LocalDate.now().toString()
                : String.valueOf(feesModel.getValueAt(modelRow, 9));
        String currentMethod = String.valueOf(feesModel.getValueAt(modelRow, 10));

        JTextField txtTerm = new JTextField(currentTerm);
        JTextField txtTotal = new JTextField(currentTotal);
        JTextField txtPaid = new JTextField(currentPaid);
        JTextField txtDate = new JTextField(currentDate);
        JComboBox<String> cmbMethod = new JComboBox<>(new String[]{"Waafi / Zaad", "eDahab", "Bank", "Cash"});
        if (currentMethod != null && !currentMethod.isEmpty()) {
            cmbMethod.setSelectedItem(currentMethod);
        }

        Object[] fields = {
                "Ardayga:", new JLabel(studentInfo),
                "Term:", txtTerm,
                "Total Fee ($):", txtTotal,
                "Paid Amount ($):", txtPaid,
                "Payment Date (YYYY-MM-DD):", txtDate,
                "Payment Method:", cmbMethod
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Wax ka Beddel Fee-ga", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String term = txtTerm.getText().trim();
                double totalFee = Double.parseDouble(txtTotal.getText().trim());
                double paid = Double.parseDouble(txtPaid.getText().trim());
                Date payDate = Date.valueOf(txtDate.getText().trim());
                String method = (String) cmbMethod.getSelectedItem();

                if (term.isEmpty() || totalFee <= 0 || paid < 0 || paid > totalFee) {
                    JOptionPane.showMessageDialog(this, "Fadlan hubi in xogta iyo lacaguhu sax yihiin.",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                double balance = totalFee - paid;
                String status = computeFeeStatus(totalFee, paid);

                String sql = "UPDATE student_fees SET term = ?, total_fee = ?, paid_amount = ?, balance = ?, " +
                             "status = ?, payment_date = ?, payment_method = ?, recorded_by = ? WHERE fee_id = ?";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, term);
                    ps.setDouble(2, totalFee);
                    ps.setDouble(3, paid);
                    ps.setDouble(4, balance);
                    ps.setString(5, status);
                    ps.setDate(6, payDate);
                    ps.setString(7, method);
                    ps.setInt(8, currentUser.getUserId());
                    ps.setInt(9, feeId);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Fee-ga si guul ah ayaa loo cusboonaysiiyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad cusboonaysiinta fee-ga: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedFee() {
        int selectedRow = feesTable != null ? feesTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro saf si aad u tirtirto.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = feesTable.convertRowIndexToModel(selectedRow);
        int feeId = (int) feesModel.getValueAt(modelRow, 0);
        String studentName = String.valueOf(feesModel.getValueAt(modelRow, 2));
        String term = String.valueOf(feesModel.getValueAt(modelRow, 4));

        int confirm = JOptionPane.showConfirmDialog(this,
                "Ma hubtaa inaad tirtirto diiwaanka fee-ga ee " + studentName + " (" + term + ")?",
                "Xaqiiji Tirtiridda", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM student_fees WHERE fee_id = ?")) {
                ps.setInt(1, feeId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Diiwaanka fee-ga waa la tirtiray!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad tirtiridda: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAddExpenseDialog() {
        JComboBox<String> cmbCategory = new JComboBox<>(new String[]{
                "Utilities (Koronto / Biyo / Internet)",
                "Salaries & Wages",
                "Maintenance & Repairs",
                "Stationery & Teaching Materials",
                "Transport & Fuel",
                "Other"
        });
        JTextField txtDesc = new JTextField();
        JTextField txtAmount = new JTextField();
        JTextField txtDate = new JTextField(LocalDate.now().toString());
        JComboBox<String> cmbMethod = new JComboBox<>(new String[]{"Waafi / Zaad", "eDahab", "Bank", "Cash"});

        Object[] fields = {
                "Qaybta Kharashka (Category):", cmbCategory,
                "Faahfaahin (Description):", txtDesc,
                "Qiimaha ($):", txtAmount,
                "Taariikhda (YYYY-MM-DD):", txtDate,
                "Habka Bixinta:", cmbMethod
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Diiwaangeli Kharash Cusub", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String category = (String) cmbCategory.getSelectedItem();
                String desc = txtDesc.getText().trim();
                double amount = Double.parseDouble(txtAmount.getText().trim());
                Date expDate = Date.valueOf(txtDate.getText().trim());
                String method = (String) cmbMethod.getSelectedItem();

                if (amount <= 0) {
                    JOptionPane.showMessageDialog(this, "Qiimaha kharashku waa inuu ka weyn yahay 0.",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String sql = "INSERT INTO expenses (category, description, amount, expense_date, payment_method, recorded_by) " +
                             "VALUES (?, ?, ?, ?, ?, ?)";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, category);
                    ps.setString(2, desc);
                    ps.setDouble(3, amount);
                    ps.setDate(4, expDate);
                    ps.setString(5, method);
                    ps.setInt(6, currentUser.getUserId());
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Kharashka si guul ah ayaa loo diiwaangeliyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad diiwaangelinta kharashka: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedExpense() {
        int selectedRow = expensesTable != null ? expensesTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro kharash si aad u tirtirto.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = expensesTable.convertRowIndexToModel(selectedRow);
        int expId = (int) expensesModel.getValueAt(modelRow, 0);
        String category = String.valueOf(expensesModel.getValueAt(modelRow, 1));
        Object amount = expensesModel.getValueAt(modelRow, 3);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Ma hubtaa inaad tirtirto kharashka (" + category + " - $" + amount + ")?",
                "Xaqiiji Tirtiridda", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM expenses WHERE expense_id = ?")) {
                ps.setInt(1, expId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Kharashka waa la tirtiray!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad tirtiridda: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private List<StudentOption> fetchStudents() {
        List<StudentOption> list = new ArrayList<>();
        String sql = "SELECT student_id, student_code, full_name, class_name FROM students ORDER BY student_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new StudentOption(
                        rs.getInt("student_id"),
                        rs.getString("student_code"),
                        rs.getString("full_name"),
                        rs.getString("class_name")
                ));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private void loadOverviewStats() {
        try (Connection conn = DBConnection.getConnection()) {
            double billed = querySingleDouble(conn, "SELECT COALESCE(SUM(total_fee), 0) FROM student_fees");
            double collected = querySingleDouble(conn, "SELECT COALESCE(SUM(paid_amount), 0) FROM student_fees");
            double balance = querySingleDouble(conn, "SELECT COALESCE(SUM(balance), 0) FROM student_fees");
            int unpaid = querySingleInt(conn, "SELECT COUNT(*) FROM student_fees WHERE status <> 'Paid'");

            lblTotalBilled.setText(String.format("$%.2f", billed));
            lblTotalCollected.setText(String.format("$%.2f", collected));
            lblTotalBalance.setText(String.format("$%.2f", balance));
            lblUnpaidCount.setText(String.valueOf(unpaid));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad tirakoobka Finance: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadFeesTable() {
        feesModel.setRowCount(0);
        String sql = "SELECT f.fee_id, s.student_code, s.full_name, s.class_name, f.term, f.total_fee, " +
                     "f.paid_amount, f.balance, f.status, f.payment_date, f.payment_method " +
                     "FROM student_fees f JOIN students s ON f.student_id = s.student_id " +
                     "ORDER BY f.fee_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date payDate = rs.getDate("payment_date");
                feesModel.addRow(new Object[]{
                        rs.getInt("fee_id"),
                        rs.getString("student_code"),
                        rs.getString("full_name"),
                        rs.getString("class_name"),
                        rs.getString("term"),
                        rs.getDouble("total_fee"),
                        rs.getDouble("paid_amount"),
                        rs.getDouble("balance"),
                        rs.getString("status"),
                        payDate != null ? payDate.toString() : "",
                        rs.getString("payment_method")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad soo akhrinta fee-ga: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadExpensesTable() {
        expensesModel.setRowCount(0);
        String sql = "SELECT expense_id, category, description, amount, expense_date, payment_method " +
                     "FROM expenses ORDER BY expense_date DESC, expense_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date expDate = rs.getDate("expense_date");
                expensesModel.addRow(new Object[]{
                        rs.getInt("expense_id"),
                        rs.getString("category"),
                        rs.getString("description"),
                        rs.getDouble("amount"),
                        expDate != null ? expDate.toString() : "",
                        rs.getString("payment_method")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad soo akhrinta kharashaadka: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private double querySingleDouble(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    private int querySingleInt(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static class StudentOption {
        final int id;
        final String code;
        final String fullName;
        final String className;

        StudentOption(int id, String code, String fullName, String className) {
            this.id = id;
            this.code = code;
            this.fullName = fullName;
            this.className = className;
        }

        @Override
        public String toString() {
            return code + " - " + fullName + " (" + className + ")";
        }
    }
}