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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class PrincipalDashboard extends JFrame {
    private static final Color CARD_BG = Color.WHITE;
    private static final Color CARD_HOVER_BG = new Color(227, 242, 253);
    private static final Color CARD_BORDER = new Color(180, 195, 210);
    private static final Color CARD_HOVER_BORDER = new Color(25, 118, 210);

    private final User currentUser;
    private final JTabbedPane tabs = new JTabbedPane();

    private final JLabel lblTotalStudents = new JLabel("0");
    private final JLabel lblTotalBuses = new JLabel("0");
    private final JLabel lblTotalStaff = new JLabel("0");
    private final JLabel lblFeesCollected = new JLabel("$0.00");
    private final JLabel lblPayrollTotal = new JLabel("$0.00");

    private final DefaultTableModel studentsModel = new DefaultTableModel(
            new String[]{"ID", "Code", "Full Name", "Gender", "Class", "Guardian", "Phone", "Status"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Integer.class : String.class;
        }
    };

    private final TableRowSorter<DefaultTableModel> studentsSorter = new TableRowSorter<>(studentsModel);
    private final JTextField txtSearchStudent = new JTextField(26);
    private JTable studentsTable;

    private final DefaultTableModel staffModel = new DefaultTableModel(
            new String[]{"Staff ID", "Code", "Full Name", "Department", "Position", "Phone", "Base Salary", "Status"}, 0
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
            if (columnIndex == 6) {
                return Double.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> staffSorter = new TableRowSorter<>(staffModel);
    private final JTextField txtSearchStaff = new JTextField(26);
    private JTable staffTable;

    private final DefaultTableModel feesModel = new DefaultTableModel(
            new String[]{"Fee ID", "Student Code", "Student Name", "Term", "Total Fee", "Paid", "Balance", "Status"}, 0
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
            if (columnIndex >= 4 && columnIndex <= 6) {
                return Double.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> feesSorter = new TableRowSorter<>(feesModel);
    private final JTextField txtSearchFees = new JTextField(24);

    private final DefaultTableModel payrollModel = new DefaultTableModel(
            new String[]{"Payroll ID", "Staff Code", "Staff Name", "Period", "Base", "Bonus", "Deductions", "Net Salary", "Status"}, 0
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
            if (columnIndex >= 4 && columnIndex <= 7) {
                return Double.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> payrollSorter = new TableRowSorter<>(payrollModel);
    private final JTextField txtSearchPayroll = new JTextField(24);

    private final DefaultTableModel busesModel = new DefaultTableModel(
            new String[]{"Bus ID", "Code", "Plate No.", "Route", "Driver", "Phone", "Capacity", "Status"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            if (columnIndex == 0 || columnIndex == 6) {
                return Integer.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> busesSorter = new TableRowSorter<>(busesModel);
    private final JTextField txtSearchBuses = new JTextField(26);

    public PrincipalDashboard(User user) {
        this.currentUser = user;
        setTitle("Principal Dashboard - " + user.getFullName());
        setSize(1120, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout(10, 10));
        add(buildHeaderPanel(), BorderLayout.NORTH);

        tabs.addTab("Guudmar (Overview)", buildOverviewPanel());
        tabs.addTab("Ardayda (Students)", buildStudentsPanel());
        tabs.addTab("Shaqaalaha (Staff)", buildStaffPanel());
        tabs.addTab("Fee-ga & Mushaharka", buildFinancePayrollPanel());
        tabs.addTab("Basaska (Buses)", buildBusesPanel());
        add(tabs, BorderLayout.CENTER);

        refreshAllData();
    }

    private void refreshAllData() {
        loadDashboardStats();
        loadStudentsTable();
        loadStaffTable();
        loadFeesTable();
        loadPayrollTable();
        loadBusesTable();
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel title = new JLabel("Xarunta Kormeerka Madaxweynaha Dugsiga");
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
        JPanel grid = new JPanel(new GridLayout(2, 3, 15, 15));
        grid.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        grid.add(createInteractiveStatCard(
                "Wadarta Ardayda",
                "Guji si aad u aragto liiska ardayda & search",
                lblTotalStudents,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Basaska Dugsiga",
                "Guji si aad u gasho qaybta basaska",
                lblTotalBuses,
                () -> tabs.setSelectedIndex(4)
        ));

        grid.add(createInteractiveStatCard(
                "Shaqaalaha & Macallimiinta",
                "Guji si aad u maamusho shaqaalaha",
                lblTotalStaff,
                () -> tabs.setSelectedIndex(2)
        ));

        grid.add(createInteractiveStatCard(
                "Fee-ga La Ururiyay",
                "Guji si aad u aragto xogta fee-ga ardayda",
                lblFeesCollected,
                () -> tabs.setSelectedIndex(3)
        ));

        grid.add(createInteractiveStatCard(
                "Wadarta Mushaharka",
                "Guji si aad u aragto mushahar bixinta",
                lblPayrollTotal,
                () -> tabs.setSelectedIndex(3)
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

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 26));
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

    private JPanel buildStudentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Arday (Magac / Code / Fasal / Waalid):", txtSearchStudent, studentsSorter), BorderLayout.NORTH);

        studentsTable = new JTable(studentsModel);
        studentsTable.setRowSorter(studentsSorter);
        studentsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(studentsTable), BorderLayout.CENTER);

        JButton btnEditStudent = new JButton("Wax ka Beddel Ardayga (Edit)");
        btnEditStudent.addActionListener(e -> showEditStudentDialog());

        JButton btnAddStudent = new JButton("Ku Dar Arday Cusub");
        btnAddStudent.addActionListener(e -> showAddStudentDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomBar.add(btnEditStudent);
        bottomBar.add(btnAddStudent);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildStaffPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Shaqaale (Magac / Code / Waax / Jago):", txtSearchStaff, staffSorter), BorderLayout.NORTH);

        staffTable = new JTable(staffModel);
        staffTable.setRowSorter(staffSorter);
        staffTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(staffTable), BorderLayout.CENTER);

        JButton btnDeleteStaff = new JButton("Tirtir Shaqaale (Delete)");
        btnDeleteStaff.addActionListener(e -> deleteSelectedStaff());

        JButton btnEditStaff = new JButton("Wax ka Beddel Shaqaale (Edit)");
        btnEditStaff.addActionListener(e -> showEditStaffDialog());

        JButton btnAddStaff = new JButton("Ku Dar Shaqaale / Macallin");
        btnAddStaff.addActionListener(e -> showAddStaffDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomBar.add(btnDeleteStaff);
        bottomBar.add(btnEditStaff);
        bottomBar.add(btnAddStaff);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildFinancePayrollPanel() {
        JPanel split = new JPanel(new GridLayout(2, 1, 10, 10));
        split.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTable feesTable = new JTable(feesModel);
        feesTable.setRowSorter(feesSorter);

        JPanel feesPanel = new JPanel(new BorderLayout(5, 5));
        feesPanel.setBorder(BorderFactory.createTitledBorder("Fee-ga Ardayda (Student Fees)"));
        feesPanel.add(createSearchBar("Raadi Fee (Arday / Code / Term / Status):", txtSearchFees, feesSorter), BorderLayout.NORTH);
        feesPanel.add(new JScrollPane(feesTable), BorderLayout.CENTER);

        JButton btnAddFee = new JButton("Diiwaangeli Fee Arday");
        btnAddFee.addActionListener(e -> showAddFeeDialog());
        JPanel feeActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        feeActions.add(btnAddFee);
        feesPanel.add(feeActions, BorderLayout.SOUTH);

        JTable payrollTable = new JTable(payrollModel);
        payrollTable.setRowSorter(payrollSorter);

        JPanel payrollPanel = new JPanel(new BorderLayout(5, 5));
        payrollPanel.setBorder(BorderFactory.createTitledBorder("Mushahar Bixinta Shaqaalaha (Payroll)"));
        payrollPanel.add(createSearchBar("Raadi Mushahar (Shaqaale / Code / Period):", txtSearchPayroll, payrollSorter), BorderLayout.NORTH);
        payrollPanel.add(new JScrollPane(payrollTable), BorderLayout.CENTER);

        JButton btnAddPayroll = new JButton("Samee Mushahar (Payroll)");
        btnAddPayroll.addActionListener(e -> showAddPayrollDialog());
        JPanel payrollActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        payrollActions.add(btnAddPayroll);
        payrollPanel.add(payrollActions, BorderLayout.SOUTH);

        split.add(feesPanel);
        split.add(payrollPanel);
        return split;
    }

    private JPanel buildBusesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Bas (Code / Plate / Route / Driver):", txtSearchBuses, busesSorter), BorderLayout.NORTH);

        JTable busesTable = new JTable(busesModel);
        busesTable.setRowSorter(busesSorter);
        panel.add(new JScrollPane(busesTable), BorderLayout.CENTER);

        JButton btnAddBus = new JButton("Ku Dar Bas Cusub");
        btnAddBus.addActionListener(e -> showAddBusDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomBar.add(btnAddBus);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private void showAddStudentDialog() {
        JTextField txtCode = new JTextField();
        JTextField txtName = new JTextField();
        JComboBox<String> cmbGender = new JComboBox<>(new String[]{"Male", "Female"});
        JTextField txtClass = new JTextField();
        JTextField txtGuardian = new JTextField();
        JTextField txtPhone = new JTextField();

        Object[] fields = {
                "Student Code (e.g. STU-004):", txtCode,
                "Full Name:", txtName,
                "Gender:", cmbGender,
                "Class (e.g. Form 2A):", txtClass,
                "Guardian Name:", txtGuardian,
                "Guardian Phone:", txtPhone
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Diiwaangeli Arday Cusub", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String code = txtCode.getText().trim();
            String name = txtName.getText().trim();
            String gender = (String) cmbGender.getSelectedItem();
            String className = txtClass.getText().trim();
            String guardian = txtGuardian.getText().trim();
            String phone = txtPhone.getText().trim();

            if (code.isEmpty() || name.isEmpty() || className.isEmpty() || guardian.isEmpty() || phone.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Fadlan buuxi dhammaan meelaha bannaan.", "Digniin", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String sql = "INSERT INTO students (student_code, full_name, gender, class_name, guardian_name, guardian_phone) VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, code);
                ps.setString(2, name);
                ps.setString(3, gender);
                ps.setString(4, className);
                ps.setString(5, guardian);
                ps.setString(6, phone);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Ardayga si guul ah ayaa loo diiwaangeliyay!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showEditStudentDialog() {
        List<StudentOption> options = fetchStudentsForCombo();
        if (options.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiro arday diiwaangashan oo wax laga beddelo.", "Xog", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<StudentOption> cmbStudent = new JComboBox<>(options.toArray(new StudentOption[0]));
        int selectedTableRow = studentsTable != null ? studentsTable.getSelectedRow() : -1;
        if (selectedTableRow != -1) {
            int modelRow = studentsTable.convertRowIndexToModel(selectedTableRow);
            int selectedId = (int) studentsModel.getValueAt(modelRow, 0);
            for (int i = 0; i < cmbStudent.getItemCount(); i++) {
                if (cmbStudent.getItemAt(i).id == selectedId) {
                    cmbStudent.setSelectedIndex(i);
                    break;
                }
            }
        }

        JLabel lblOldSummary = new JLabel();
        lblOldSummary.setForeground(new Color(80, 90, 100));

        JTextField txtCode = new JTextField();
        JTextField txtName = new JTextField();
        JComboBox<String> cmbGender = new JComboBox<>(new String[]{"Male", "Female"});
        JTextField txtClass = new JTextField();
        JTextField txtGuardian = new JTextField();
        JTextField txtPhone = new JTextField();
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Active", "Suspended", "Graduated", "Inactive"});

        Runnable populateFromSelected = () -> {
            StudentOption s = (StudentOption) cmbStudent.getSelectedItem();
            if (s != null) {
                lblOldSummary.setText("Hore: " + s.code + " | " + s.fullName + " | " + s.className + " | " + s.guardian + " | " + s.phone + " [" + s.status + "]");
                txtCode.setText(s.code);
                txtName.setText(s.fullName);
                cmbGender.setSelectedItem(s.gender);
                txtClass.setText(s.className);
                txtGuardian.setText(s.guardian);
                txtPhone.setText(s.phone);
                cmbStatus.setSelectedItem(s.status);
            }
        };

        cmbStudent.addActionListener(e -> populateFromSelected.run());
        populateFromSelected.run();

        Object[] fields = {
                "Dooro Ardayga aad Wax ka Beddelayso:", cmbStudent,
                "Xogtii Hore ee Ardayga:", lblOldSummary,
                "Student Code:", txtCode,
                "Full Name:", txtName,
                "Gender:", cmbGender,
                "Class:", txtClass,
                "Guardian Name:", txtGuardian,
                "Guardian Phone:", txtPhone,
                "Status:", cmbStatus
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Wax ka Beddel Xogta Ardayga", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            StudentOption target = (StudentOption) cmbStudent.getSelectedItem();
            if (target == null) {
                return;
            }

            String code = txtCode.getText().trim();
            String name = txtName.getText().trim();
            String gender = (String) cmbGender.getSelectedItem();
            String className = txtClass.getText().trim();
            String guardian = txtGuardian.getText().trim();
            String phone = txtPhone.getText().trim();
            String status = (String) cmbStatus.getSelectedItem();

            if (code.isEmpty() || name.isEmpty() || className.isEmpty() || guardian.isEmpty() || phone.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Fadlan buuxi dhammaan xogta ardayga.", "Digniin", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String sql = "UPDATE students SET student_code = ?, full_name = ?, gender = ?, class_name = ?, " +
                         "guardian_name = ?, guardian_phone = ?, status = ? WHERE student_id = ?";
            try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, code);
                ps.setString(2, name);
                ps.setString(3, gender);
                ps.setString(4, className);
                ps.setString(5, guardian);
                ps.setString(6, phone);
                ps.setString(7, status);
                ps.setInt(8, target.id);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Xogta ardayga si guul ah ayaa loo cusboonaysiiyay!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad markii ardayga la cusboonaysiinayay: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAddStaffDialog() {
        JTextField txtCode = new JTextField();
        JTextField txtName = new JTextField();
        JTextField txtDept = new JTextField("Academics");
        JTextField txtPos = new JTextField("Teacher");
        JTextField txtPhone = new JTextField();
        JTextField txtSalary = new JTextField();

        Object[] fields = {
                "Staff Code (e.g. STF-005):", txtCode,
                "Full Name:", txtName,
                "Department:", txtDept,
                "Position:", txtPos,
                "Phone:", txtPhone,
                "Base Salary:", txtSalary
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Diiwaangeli Shaqaale Cusub", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String code = txtCode.getText().trim();
                String name = txtName.getText().trim();
                String dept = txtDept.getText().trim();
                String pos = txtPos.getText().trim();
                String phone = txtPhone.getText().trim();
                double salary = Double.parseDouble(txtSalary.getText().trim());

                if (code.isEmpty() || name.isEmpty() || dept.isEmpty() || pos.isEmpty() || phone.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Fadlan buuxi dhammaan meelaha bannaan.", "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String sql = "INSERT INTO staff (staff_code, full_name, department, position, phone, base_salary) VALUES (?, ?, ?, ?, ?, ?)";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, code);
                    ps.setString(2, name);
                    ps.setString(3, dept);
                    ps.setString(4, pos);
                    ps.setString(5, phone);
                    ps.setDouble(6, salary);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Shaqaalaha si guul ah ayaa loo diiwaangeliyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad diiwaangelinta shaqaalaha: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showEditStaffDialog() {
        List<StaffOption> options = fetchStaffForCombo();
        if (options.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiro shaqaale diiwaangashan oo wax laga beddelo.", "Xog", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<StaffOption> cmbStaff = new JComboBox<>(options.toArray(new StaffOption[0]));
        int selectedRow = staffTable != null ? staffTable.getSelectedRow() : -1;
        if (selectedRow != -1) {
            int modelRow = staffTable.convertRowIndexToModel(selectedRow);
            int selectedId = (int) staffModel.getValueAt(modelRow, 0);
            for (int i = 0; i < cmbStaff.getItemCount(); i++) {
                if (cmbStaff.getItemAt(i).id == selectedId) {
                    cmbStaff.setSelectedIndex(i);
                    break;
                }
            }
        }

        JLabel lblOldSummary = new JLabel();
        lblOldSummary.setForeground(new Color(80, 90, 100));

        JTextField txtCode = new JTextField();
        JTextField txtName = new JTextField();
        JTextField txtDept = new JTextField();
        JTextField txtPos = new JTextField();
        JTextField txtPhone = new JTextField();
        JTextField txtSalary = new JTextField();
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Active", "Inactive", "On Leave"});

        Runnable populateFromSelected = () -> {
            StaffOption st = (StaffOption) cmbStaff.getSelectedItem();
            if (st != null) {
                lblOldSummary.setText("Hore: " + st.code + " | " + st.fullName + " | " + st.department +
                        " | " + st.position + " | " + st.phone + " | $" + st.baseSalary + " [" + st.status + "]");
                txtCode.setText(st.code);
                txtName.setText(st.fullName);
                txtDept.setText(st.department);
                txtPos.setText(st.position);
                txtPhone.setText(st.phone);
                txtSalary.setText(String.valueOf(st.baseSalary));
                cmbStatus.setSelectedItem(st.status);
            }
        };

        cmbStaff.addActionListener(e -> populateFromSelected.run());
        populateFromSelected.run();

        Object[] fields = {
                "Dooro Shaqaalaha aad Wax ka Beddelayso:", cmbStaff,
                "Xogtii Hore ee Shaqaalaha:", lblOldSummary,
                "Staff Code:", txtCode,
                "Full Name:", txtName,
                "Department:", txtDept,
                "Position:", txtPos,
                "Phone:", txtPhone,
                "Base Salary:", txtSalary,
                "Status:", cmbStatus
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Wax ka Beddel Xogta Shaqaalaha", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                StaffOption target = (StaffOption) cmbStaff.getSelectedItem();
                if (target == null) {
                    return;
                }

                String code = txtCode.getText().trim();
                String name = txtName.getText().trim();
                String dept = txtDept.getText().trim();
                String pos = txtPos.getText().trim();
                String phone = txtPhone.getText().trim();
                double salary = Double.parseDouble(txtSalary.getText().trim());
                String status = (String) cmbStatus.getSelectedItem();

                if (code.isEmpty() || name.isEmpty() || dept.isEmpty() || pos.isEmpty() || phone.isEmpty() || salary < 0) {
                    JOptionPane.showMessageDialog(this, "Fadlan buuxi dhammaan xogta shaqaalaha si sax ah.",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String sql = "UPDATE staff SET staff_code = ?, full_name = ?, department = ?, position = ?, " +
                             "phone = ?, base_salary = ?, status = ? WHERE staff_id = ?";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, code);
                    ps.setString(2, name);
                    ps.setString(3, dept);
                    ps.setString(4, pos);
                    ps.setString(5, phone);
                    ps.setDouble(6, salary);
                    ps.setString(7, status);
                    ps.setInt(8, target.id);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Xogta shaqaalaha si guul ah ayaa loo cusboonaysiiyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad markii shaqaalaha la cusboonaysiinayay: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedStaff() {
        int selectedRow = staffTable != null ? staffTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro shaqaale ka mid ah jadwalka si aad u tirtirto.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = staffTable.convertRowIndexToModel(selectedRow);
        int staffId = (int) staffModel.getValueAt(modelRow, 0);
        String code = String.valueOf(staffModel.getValueAt(modelRow, 1));
        String name = String.valueOf(staffModel.getValueAt(modelRow, 2));

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Ma hubtaa inaad tirtirto shaqaalahan:\n" + code + " - " + name + " (ID: " + staffId + ")?",
                "Xaqiiji Tirtiridda",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            String sql = "DELETE FROM staff WHERE staff_id = ?";
            try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, staffId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Shaqaalaha si guul ah ayaa loo tirtiray!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Lama tirtiri karo shaqaalahan haddii uu leeyahay xog xidhiidhsan (tusaale mushahar/payroll).\n" +
                        "Waxaad ka dhigi kartaa 'Inactive' adigoo Edit gujinaya.\nFaahfaahin: " + ex.getMessage(),
                        "Khalad Tirtirid", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAddFeeDialog() {
        List<StudentOption> students = fetchStudentsForCombo();
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore ku dar arday ka hor intaadan fee diiwaangelin.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JComboBox<StudentOption> cmbStudent = new JComboBox<>(students.toArray(new StudentOption[0]));
        JTextField txtTerm = new JTextField("Term 1 - 2026");
        JTextField txtTotal = new JTextField("190.0");
        JTextField txtPaid = new JTextField();
        JTextField txtMethod = new JTextField("ZAAD / Cash");

        Object[] fields = {
                "Dooro Ardayga:", cmbStudent,
                "Term:", txtTerm,
                "Total Fee (Wadarta Fee-ga):", txtTotal,
                "Paid Amount (Lacagta hadda la bixiyay):", txtPaid,
                "Payment Method:", txtMethod
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Diiwaangeli / Ku Dar Fee Arday", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                StudentOption selectedStudent = (StudentOption) cmbStudent.getSelectedItem();
                if (selectedStudent == null) {
                    return;
                }
                String term = txtTerm.getText().trim();
                double enteredTotal = Double.parseDouble(txtTotal.getText().trim());
                double newPayment = Double.parseDouble(txtPaid.getText().trim());
                String method = txtMethod.getText().trim();

                if (term.isEmpty() || enteredTotal < 0 || newPayment < 0) {
                    JOptionPane.showMessageDialog(this, "Fadlan geli xog sax ah (lacagaha ha ka dhigin taban).",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String checkSql = "SELECT fee_id, total_fee, paid_amount FROM student_fees " +
                                  "WHERE student_id = ? AND term = ? ORDER BY fee_id ASC LIMIT 1";

                try (Connection conn = DBConnection.getConnection();
                     PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
                    checkPs.setInt(1, selectedStudent.id);
                    checkPs.setString(2, term);

                    try (ResultSet rs = checkPs.executeQuery()) {
                        if (rs.next()) {
                            int existingFeeId = rs.getInt("fee_id");
                            double existingPaid = rs.getDouble("paid_amount");
                            double finalTotal = enteredTotal > 0 ? enteredTotal : rs.getDouble("total_fee");
                            double updatedPaid = existingPaid + newPayment;
                            String status = updatedPaid >= finalTotal ? "Paid" : (updatedPaid > 0 ? "Partial" : "Unpaid");

                            String updateSql = "UPDATE student_fees SET total_fee = ?, paid_amount = ?, " +
                                               "payment_method = ?, payment_date = CURRENT_DATE, status = ? " +
                                               "WHERE fee_id = ?";
                            try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                                updatePs.setDouble(1, finalTotal);
                                updatePs.setDouble(2, updatedPaid);
                                updatePs.setString(3, method);
                                updatePs.setString(4, status);
                                updatePs.setInt(5, existingFeeId);
                                updatePs.executeUpdate();
                            }
                            JOptionPane.showMessageDialog(this,
                                    "Lacagta waa lagu daray diiwaankii hore!\nWadarta la bixiyay: " + updatedPaid +
                                    " / " + finalTotal + "\nXaaladda: " + status);
                        } else {
                            String status = newPayment >= enteredTotal ? "Paid" : (newPayment > 0 ? "Partial" : "Unpaid");
                            String insertSql = "INSERT INTO student_fees (student_id, term, total_fee, paid_amount, payment_method, payment_date, status) " +
                                               "VALUES (?, ?, ?, ?, ?, CURRENT_DATE, ?)";
                            try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                                insertPs.setInt(1, selectedStudent.id);
                                insertPs.setString(2, term);
                                insertPs.setDouble(3, enteredTotal);
                                insertPs.setDouble(4, newPayment);
                                insertPs.setString(5, method);
                                insertPs.setString(6, status);
                                insertPs.executeUpdate();
                            }
                            JOptionPane.showMessageDialog(this, "Fee-ga si guul ah ayaa loo diiwaangeliyay!");
                        }
                    }
                }
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad xogta fee-ga: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAddPayrollDialog() {
        List<StaffOption> staffList = fetchStaffForCombo();
        if (staffList.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore diiwaangeli shaqaale ka hor intaadan mushahar samayn.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JComboBox<StaffOption> cmbStaff = new JComboBox<>(staffList.toArray(new StaffOption[0]));
        JTextField txtPeriod = new JTextField("2026-12");
        JTextField txtBase = new JTextField();
        JTextField txtBonus = new JTextField("0");
        JTextField txtDeductions = new JTextField("0");

        Runnable fillDefaultSalary = () -> {
            StaffOption st = (StaffOption) cmbStaff.getSelectedItem();
            if (st != null) {
                txtBase.setText(String.valueOf(st.baseSalary));
            }
        };
        cmbStaff.addActionListener(e -> fillDefaultSalary.run());
        fillDefaultSalary.run();

        Object[] fields = {
                "Dooro Shaqaalaha:", cmbStaff,
                "Pay Period (YYYY-MM):", txtPeriod,
                "Base Salary:", txtBase,
                "Bonus:", txtBonus,
                "Deductions:", txtDeductions
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Samee Mushahar (Payroll)", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                StaffOption selectedStaff = (StaffOption) cmbStaff.getSelectedItem();
                if (selectedStaff == null) {
                    return;
                }
                String period = txtPeriod.getText().trim();
                double base = Double.parseDouble(txtBase.getText().trim());
                double bonus = Double.parseDouble(txtBonus.getText().trim());
                double deductions = Double.parseDouble(txtDeductions.getText().trim());

                String sql = "INSERT INTO payroll (staff_id, pay_period, base_salary, bonus, deductions, payment_status, paid_date, processed_by) " +
                             "VALUES (?, ?, ?, ?, ?, 'Paid', CURRENT_DATE, ?)";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, selectedStaff.id);
                    ps.setString(2, period);
                    ps.setDouble(3, base);
                    ps.setDouble(4, bonus);
                    ps.setDouble(5, deductions);
                    ps.setInt(6, currentUser.getUserId());
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Mushaharka si guul ah ayaa loo diiwaangeliyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad mushaharka: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAddBusDialog() {
        JTextField txtCode = new JTextField();
        JTextField txtPlate = new JTextField();
        JTextField txtRoute = new JTextField();
        JTextField txtDriver = new JTextField();
        JTextField txtPhone = new JTextField();
        JTextField txtCapacity = new JTextField("30");

        Object[] fields = {
                "Bus Code (e.g. BUS-03):", txtCode,
                "Plate Number:", txtPlate,
                "Route Name:", txtRoute,
                "Driver Name:", txtDriver,
                "Driver Phone:", txtPhone,
                "Capacity:", txtCapacity
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Ku Dar Bas Cusub", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String code = txtCode.getText().trim();
                String plate = txtPlate.getText().trim();
                String route = txtRoute.getText().trim();
                String driver = txtDriver.getText().trim();
                String phone = txtPhone.getText().trim();
                int capacity = Integer.parseInt(txtCapacity.getText().trim());

                String sql = "INSERT INTO buses (bus_code, plate_number, route_name, driver_name, driver_phone, capacity) " +
                             "VALUES (?, ?, ?, ?, ?, ?)";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, code);
                    ps.setString(2, plate);
                    ps.setString(3, route);
                    ps.setString(4, driver);
                    ps.setString(5, phone);
                    ps.setInt(6, capacity);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Baska si guul ah ayaa loo diiwaangeliyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad baska: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private List<StudentOption> fetchStudentsForCombo() {
        List<StudentOption> list = new ArrayList<>();
        String sql = "SELECT student_id, student_code, full_name, gender, class_name, guardian_name, guardian_phone, status " +
                     "FROM students ORDER BY student_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new StudentOption(
                        rs.getInt("student_id"),
                        rs.getString("student_code"),
                        rs.getString("full_name"),
                        rs.getString("gender"),
                        rs.getString("class_name"),
                        rs.getString("guardian_name"),
                        rs.getString("guardian_phone"),
                        rs.getString("status")
                ));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private List<StaffOption> fetchStaffForCombo() {
        List<StaffOption> list = new ArrayList<>();
        String sql = "SELECT staff_id, staff_code, full_name, department, position, phone, base_salary, status " +
                     "FROM staff ORDER BY staff_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new StaffOption(
                        rs.getInt("staff_id"),
                        rs.getString("staff_code"),
                        rs.getString("full_name"),
                        rs.getString("department"),
                        rs.getString("position"),
                        rs.getString("phone"),
                        rs.getDouble("base_salary"),
                        rs.getString("status")
                ));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private void loadDashboardStats() {
        try (Connection conn = DBConnection.getConnection()) {
            lblTotalStudents.setText(String.valueOf(querySingleInt(conn, "SELECT COUNT(*) FROM students")));
            lblTotalBuses.setText(String.valueOf(querySingleInt(conn, "SELECT COUNT(*) FROM buses")));
            lblTotalStaff.setText(String.valueOf(querySingleInt(conn, "SELECT COUNT(*) FROM staff")));

            double feesPaid = querySingleDouble(conn, "SELECT COALESCE(SUM(paid_amount), 0) FROM student_fees");
            double netPayroll = querySingleDouble(conn, "SELECT COALESCE(SUM(net_salary), 0) FROM payroll");

            lblFeesCollected.setText(String.format("$%.2f", feesPaid));
            lblPayrollTotal.setText(String.format("$%.2f", netPayroll));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad tirakoobka: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadStudentsTable() {
        studentsModel.setRowCount(0);
        String sql = "SELECT student_id, student_code, full_name, gender, class_name, guardian_name, guardian_phone, status " +
                     "FROM students ORDER BY student_id ASC";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                studentsModel.addRow(new Object[]{
                        rs.getInt("student_id"), rs.getString("student_code"), rs.getString("full_name"),
                        rs.getString("gender"), rs.getString("class_name"), rs.getString("guardian_name"),
                        rs.getString("guardian_phone"), rs.getString("status")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad ardayda: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadStaffTable() {
        staffModel.setRowCount(0);
        String sql = "SELECT staff_id, staff_code, full_name, department, position, phone, base_salary, status " +
                     "FROM staff ORDER BY staff_id ASC";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                staffModel.addRow(new Object[]{
                        rs.getInt("staff_id"), rs.getString("staff_code"), rs.getString("full_name"),
                        rs.getString("department"), rs.getString("position"), rs.getString("phone"),
                        rs.getDouble("base_salary"), rs.getString("status")
                });
            }
        } catch (Exception ignored) {
        }
    }

    private void loadFeesTable() {
        feesModel.setRowCount(0);
        String sql = "SELECT f.fee_id, s.student_code, s.full_name, f.term, f.total_fee, f.paid_amount, f.balance, f.status " +
                     "FROM student_fees f JOIN students s ON f.student_id = s.student_id ORDER BY f.fee_id ASC";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                feesModel.addRow(new Object[]{
                        rs.getInt("fee_id"), rs.getString("student_code"), rs.getString("full_name"),
                        rs.getString("term"), rs.getDouble("total_fee"), rs.getDouble("paid_amount"),
                        rs.getDouble("balance"), rs.getString("status")
                });
            }
        } catch (Exception ignored) {
        }
    }

    private void loadPayrollTable() {
        payrollModel.setRowCount(0);
        String sql = "SELECT p.payroll_id, st.staff_code, st.full_name, p.pay_period, p.base_salary, p.bonus, p.deductions, p.net_salary, p.payment_status " +
                     "FROM payroll p JOIN staff st ON p.staff_id = st.staff_id ORDER BY p.payroll_id ASC";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                payrollModel.addRow(new Object[]{
                        rs.getInt("payroll_id"), rs.getString("staff_code"), rs.getString("full_name"),
                        rs.getString("pay_period"), rs.getDouble("base_salary"), rs.getDouble("bonus"),
                        rs.getDouble("deductions"), rs.getDouble("net_salary"), rs.getString("payment_status")
                });
            }
        } catch (Exception ignored) {
        }
    }

    private void loadBusesTable() {
        busesModel.setRowCount(0);
        String sql = "SELECT bus_id, bus_code, plate_number, route_name, driver_name, driver_phone, capacity, status FROM buses ORDER BY bus_id ASC";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                busesModel.addRow(new Object[]{
                        rs.getInt("bus_id"), rs.getString("bus_code"), rs.getString("plate_number"),
                        rs.getString("route_name"), rs.getString("driver_name"), rs.getString("driver_phone"),
                        rs.getInt("capacity"), rs.getString("status")
                });
            }
        } catch (Exception ignored) {
        }
    }

    private int querySingleInt(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private double querySingleDouble(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    private static class StudentOption {
        final int id;
        final String code;
        final String fullName;
        final String gender;
        final String className;
        final String guardian;
        final String phone;
        final String status;

        StudentOption(int id, String code, String fullName, String gender, String className,
                      String guardian, String phone, String status) {
            this.id = id;
            this.code = code;
            this.fullName = fullName;
            this.gender = gender;
            this.className = className;
            this.guardian = guardian;
            this.phone = phone;
            this.status = status;
        }

        @Override
        public String toString() {
            return code + " - " + fullName + " (" + className + ")";
        }
    }

    private static class StaffOption {
        final int id;
        final String code;
        final String fullName;
        final String department;
        final String position;
        final String phone;
        final double baseSalary;
        final String status;

        StaffOption(int id, String code, String fullName, String department, String position,
                    String phone, double baseSalary, String status) {
            this.id = id;
            this.code = code;
            this.fullName = fullName;
            this.department = department;
            this.position = position;
            this.phone = phone;
            this.baseSalary = baseSalary;
            this.status = status;
        }

        @Override
        public String toString() {
            return code + " - " + fullName + " (" + position + " - $" + baseSalary + ")";
        }
    }
}