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
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class TransportDashboard extends JFrame {
    private static final Color CARD_BG = Color.WHITE;
    private static final Color CARD_HOVER_BG = new Color(227, 242, 253);
    private static final Color CARD_BORDER = new Color(180, 195, 210);
    private static final Color CARD_HOVER_BORDER = new Color(25, 118, 210);

    private final User currentUser;
    private final JTabbedPane tabs = new JTabbedPane();

    private final JLabel lblTotalBuses = new JLabel("0");
    private final JLabel lblActiveRoutes = new JLabel("0");
    private final JLabel lblAssignedStudents = new JLabel("0");
    private final JLabel lblMonthlyRevenue = new JLabel("$0.00");

    private final DefaultTableModel routesModel = new DefaultTableModel(
            new String[]{"Route ID", "Bus / Plate No", "Route Name", "Driver Name", "Driver Phone", "Capacity", "Monthly Fee ($)", "Status"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            if (columnIndex == 0 || columnIndex == 5) {
                return Integer.class;
            }
            if (columnIndex == 6) {
                return Double.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> routesSorter = new TableRowSorter<>(routesModel);
    private final JTextField txtSearchRoutes = new JTextField(26);
    private JTable routesTable;

    private final DefaultTableModel assignmentsModel = new DefaultTableModel(
            new String[]{"Assign ID", "Student Code", "Student Name", "Class", "Bus / Plate No", "Route Name", "Pickup Stop", "Monthly Fee ($)", "Status"}, 0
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
            if (columnIndex == 7) {
                return Double.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> assignmentsSorter = new TableRowSorter<>(assignmentsModel);
    private final JTextField txtSearchAssignments = new JTextField(26);
    private JTable assignmentsTable;

    public TransportDashboard(User user) {
        this.currentUser = user;
        setTitle("Transport Dashboard - " + user.getFullName());
        setSize(1180, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout(10, 10));
        add(buildHeaderPanel(), BorderLayout.NORTH);

        ensureTransportTablesExist();

        tabs.addTab("Guudmar (Overview)", buildOverviewPanel());
        tabs.addTab("Basaska & Jidadka (Buses & Routes)", buildRoutesPanel());
        tabs.addTab("Ardayda Gaadiidka (Student Transport)", buildAssignmentsPanel());
        add(tabs, BorderLayout.CENTER);

        refreshAllData();
    }

    private void ensureTransportTablesExist() {
        String createRoutesSql = "CREATE TABLE IF NOT EXISTS transport_routes (" +
                               "route_id INT AUTO_INCREMENT PRIMARY KEY, " +
                               "bus_number VARCHAR(40) NOT NULL, " +
                               "route_name VARCHAR(100) NOT NULL, " +
                               "driver_name VARCHAR(100) NOT NULL, " +
                               "driver_phone VARCHAR(40), " +
                               "capacity INT NOT NULL DEFAULT 30, " +
                               "monthly_fee DECIMAL(10,2) NOT NULL DEFAULT 25.00, " +
                               "status VARCHAR(20) NOT NULL DEFAULT 'Active', " +
                               "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";

        String createAssignmentsSql = "CREATE TABLE IF NOT EXISTS student_transport (" +
                                    "assignment_id INT AUTO_INCREMENT PRIMARY KEY, " +
                                    "student_id INT NOT NULL, " +
                                    "route_id INT NOT NULL, " +
                                    "pickup_stop VARCHAR(100) DEFAULT '', " +
                                    "status VARCHAR(20) NOT NULL DEFAULT 'Active', " +
                                    "assigned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                                    "UNIQUE KEY uq_student_transport (student_id), " +
                                    "CONSTRAINT fk_st_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE, " +
                                    "CONSTRAINT fk_st_route FOREIGN KEY (route_id) REFERENCES transport_routes(route_id) ON DELETE CASCADE)";

        try (Connection conn = DBConnection.getConnection(); Statement st = conn.createStatement()) {
            st.execute(createRoutesSql);
            st.execute(createAssignmentsSql);
        } catch (Exception ignored) {
        }
    }

    private void refreshAllData() {
        loadOverviewStats();
        loadRoutesTable();
        loadAssignmentsTable();
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel title = new JLabel("Xarunta Maamulka Gaadiidka Dugsiga (Transport)");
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
                "Tirada Guud ee Basaska (Total Buses)",
                "Guji si aad u aragto basaska iyo jidadka",
                lblTotalBuses,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Jidadka Firfircoon (Active Routes)",
                "Guji si aad u maareyso xaaladda jidadka",
                lblActiveRoutes,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Ardayda Gaadiidka Raacda (Assigned Students)",
                "Guji si aad u aragto ardayda ku xidhan basaska",
                lblAssignedStudents,
                () -> tabs.setSelectedIndex(2)
        ));

        grid.add(createInteractiveStatCard(
                "Dakhliga Bisha ee Gaadiidka (Est. Monthly)",
                "Guji si aad u hubiso ardayda firfircoon iyo fee-ga",
                lblMonthlyRevenue,
                () -> tabs.setSelectedIndex(2)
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

    private JPanel buildRoutesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Bas / Jid (Bus No / Route / Driver / Status):", txtSearchRoutes, routesSorter), BorderLayout.NORTH);

        routesTable = new JTable(routesModel);
        routesTable.setRowSorter(routesSorter);
        routesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(routesTable), BorderLayout.CENTER);

        JButton btnDeleteRoute = new JButton("Tirtir (Delete)");
        btnDeleteRoute.addActionListener(e -> deleteSelectedRoute());

        JButton btnEditRoute = new JButton("Wax ka Beddel (Edit)");
        btnEditRoute.addActionListener(e -> showEditRouteDialog());

        JButton btnAddRoute = new JButton("Ku Dar Bas / Jid (Add Route)");
        btnAddRoute.addActionListener(e -> showAddRouteDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottomBar.add(btnDeleteRoute);
        bottomBar.add(btnEditRoute);
        bottomBar.add(btnAddRoute);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildAssignmentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Arday Gaadiidka (Code / Name / Fasal / Bus / Route / Stop):", txtSearchAssignments, assignmentsSorter), BorderLayout.NORTH);

        assignmentsTable = new JTable(assignmentsModel);
        assignmentsTable.setRowSorter(assignmentsSorter);
        assignmentsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(assignmentsTable), BorderLayout.CENTER);

        JButton btnFullReport = new JButton("Warbixin Arday (Grades + Attendance + Fees)");
        btnFullReport.addActionListener(e -> openStudentFullReportDialog());

        JButton btnRemoveAssign = new JButton("Ka Saar Gaadiidka (Remove)");
        btnRemoveAssign.addActionListener(e -> deleteSelectedAssignment());

        JButton btnEditAssign = new JButton("Beddel Jid / Xaalad (Edit)");
        btnEditAssign.addActionListener(e -> showEditAssignmentDialog());

        JButton btnAssignStudent = new JButton("Ku Dar Arday Bas (Assign Student)");
        btnAssignStudent.addActionListener(e -> showAssignStudentDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottomBar.add(btnFullReport);
        bottomBar.add(btnRemoveAssign);
        bottomBar.add(btnEditAssign);
        bottomBar.add(btnAssignStudent);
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
        if (assignmentsTable != null && assignmentsTable.getSelectedRow() != -1) {
            int modelRow = assignmentsTable.convertRowIndexToModel(assignmentsTable.getSelectedRow());
            String code = String.valueOf(assignmentsModel.getValueAt(modelRow, 1));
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

    private void showAddRouteDialog() {
        JTextField txtBusNo = new JTextField();
        JTextField txtRouteName = new JTextField();
        JTextField txtDriver = new JTextField();
        JTextField txtPhone = new JTextField();
        JTextField txtCapacity = new JTextField("35");
        JTextField txtFee = new JTextField("25.00");
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Active", "Maintenance", "Inactive"});

        Object[] fields = {
                "Lambarka Baska / Plate No:", txtBusNo,
                "Magaca Jidka (Route Name):", txtRouteName,
                "Magaca Darawalka:", txtDriver,
                "Telefoonka Darawalka:", txtPhone,
                "Tirada Qaadi Karo (Capacity):", txtCapacity,
                "Lacagta Bisha ($):", txtFee,
                "Xaaladda (Status):", cmbStatus
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Ku Dar Bas / Jid Cusub", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String busNo = txtBusNo.getText().trim();
                String routeName = txtRouteName.getText().trim();
                String driver = txtDriver.getText().trim();
                String phone = txtPhone.getText().trim();
                int capacity = Integer.parseInt(txtCapacity.getText().trim());
                double fee = Double.parseDouble(txtFee.getText().trim());
                String status = (String) cmbStatus.getSelectedItem();

                if (busNo.isEmpty() || routeName.isEmpty() || driver.isEmpty() || capacity <= 0 || fee < 0) {
                    JOptionPane.showMessageDialog(this, "Fadlan buuxi Bus No, Route Name, Driver, Capacity (>0) iyo Fee.",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String sql = "INSERT INTO transport_routes (bus_number, route_name, driver_name, driver_phone, capacity, monthly_fee, status) " +
                             "VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, busNo);
                    ps.setString(2, routeName);
                    ps.setString(3, driver);
                    ps.setString(4, phone);
                    ps.setInt(5, capacity);
                    ps.setDouble(6, fee);
                    ps.setString(7, status);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Baska / Jidka si guul ah ayaa loo diiwaangeliyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad diiwaangelinta baska: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showEditRouteDialog() {
        int selectedRow = routesTable != null ? routesTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro bas / jid si aad wax uga beddesho.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = routesTable.convertRowIndexToModel(selectedRow);
        int routeId = (int) routesModel.getValueAt(modelRow, 0);

        JTextField txtBusNo = new JTextField(String.valueOf(routesModel.getValueAt(modelRow, 1)));
        JTextField txtRouteName = new JTextField(String.valueOf(routesModel.getValueAt(modelRow, 2)));
        JTextField txtDriver = new JTextField(String.valueOf(routesModel.getValueAt(modelRow, 3)));
        JTextField txtPhone = new JTextField(String.valueOf(routesModel.getValueAt(modelRow, 4)));
        JTextField txtCapacity = new JTextField(String.valueOf(routesModel.getValueAt(modelRow, 5)));
        JTextField txtFee = new JTextField(String.valueOf(routesModel.getValueAt(modelRow, 6)));
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Active", "Maintenance", "Inactive"});
        cmbStatus.setSelectedItem(String.valueOf(routesModel.getValueAt(modelRow, 7)));

        Object[] fields = {
                "Lambarka Baska / Plate No:", txtBusNo,
                "Magaca Jidka (Route Name):", txtRouteName,
                "Magaca Darawalka:", txtDriver,
                "Telefoonka Darawalka:", txtPhone,
                "Tirada Qaadi Karo (Capacity):", txtCapacity,
                "Lacagta Bisha ($):", txtFee,
                "Xaaladda (Status):", cmbStatus
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Wax ka Beddel Baska / Jidka", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String busNo = txtBusNo.getText().trim();
                String routeName = txtRouteName.getText().trim();
                String driver = txtDriver.getText().trim();
                String phone = txtPhone.getText().trim();
                int capacity = Integer.parseInt(txtCapacity.getText().trim());
                double fee = Double.parseDouble(txtFee.getText().trim());
                String status = (String) cmbStatus.getSelectedItem();

                if (busNo.isEmpty() || routeName.isEmpty() || driver.isEmpty() || capacity <= 0 || fee < 0) {
                    JOptionPane.showMessageDialog(this, "Fadlan hubi in xogtu sax tahay.",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String sql = "UPDATE transport_routes SET bus_number = ?, route_name = ?, driver_name = ?, " +
                             "driver_phone = ?, capacity = ?, monthly_fee = ?, status = ? WHERE route_id = ?";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, busNo);
                    ps.setString(2, routeName);
                    ps.setString(3, driver);
                    ps.setString(4, phone);
                    ps.setInt(5, capacity);
                    ps.setDouble(6, fee);
                    ps.setString(7, status);
                    ps.setInt(8, routeId);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Xogta baska / jidka waa la cusboonaysiiyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad cusboonaysiinta: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedRoute() {
        int selectedRow = routesTable != null ? routesTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro bas / jid si aad u tirtirto.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = routesTable.convertRowIndexToModel(selectedRow);
        int routeId = (int) routesModel.getValueAt(modelRow, 0);
        String routeInfo = routesModel.getValueAt(modelRow, 1) + " - " + routesModel.getValueAt(modelRow, 2);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Ma hubtaa inaad tirtirto jidka (" + routeInfo + ")? Ardayda ku xidhan isna way ka baxayaan.",
                "Xaqiiji Tirtiridda", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM transport_routes WHERE route_id = ?")) {
                ps.setInt(1, routeId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Baska / Jidka waa la tirtiray!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad tirtiridda: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAssignStudentDialog() {
        List<StudentOption> students = fetchStudents();
        List<RouteOption> routes = fetchRoutes();

        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiraan arday diiwaangashan.", "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (routes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore ku dar ugu yaraan hal bas / jid tab-ka Basaska & Jidadka.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JComboBox<StudentOption> cmbStudent = new JComboBox<>(students.toArray(new StudentOption[0]));
        JComboBox<RouteOption> cmbRoute = new JComboBox<>(routes.toArray(new RouteOption[0]));
        JTextField txtStop = new JTextField();
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Active", "Suspended"});

        Object[] fields = {
                "Dooro Ardayga:", cmbStudent,
                "Dooro Baska / Jidka:", cmbRoute,
                "Goobta Laga Qaado (Pickup Stop):", txtStop,
                "Xaaladda:", cmbStatus
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Ku Dar Arday Bas", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            StudentOption st = (StudentOption) cmbStudent.getSelectedItem();
            RouteOption rt = (RouteOption) cmbRoute.getSelectedItem();
            if (st == null || rt == null) {
                return;
            }

            String stop = txtStop.getText().trim();
            String status = (String) cmbStatus.getSelectedItem();

            String sql = "INSERT INTO student_transport (student_id, route_id, pickup_stop, status) VALUES (?, ?, ?, ?) " +
                         "ON DUPLICATE KEY UPDATE route_id = VALUES(route_id), pickup_stop = VALUES(pickup_stop), status = VALUES(status)";
            try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, st.id);
                ps.setInt(2, rt.id);
                ps.setString(3, stop);
                ps.setString(4, status);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Ardayga si guul ah ayaa loogu daray gaadiidka!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad ku daridda ardayga: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showEditAssignmentDialog() {
        int selectedRow = assignmentsTable != null ? assignmentsTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro arday ka mid ah jadwalka gaadiidka.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<RouteOption> routes = fetchRoutes();
        if (routes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiraan jidad diyaar ah.", "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = assignmentsTable.convertRowIndexToModel(selectedRow);
        int assignId = (int) assignmentsModel.getValueAt(modelRow, 0);
        String studentInfo = assignmentsModel.getValueAt(modelRow, 1) + " - " + assignmentsModel.getValueAt(modelRow, 2);
        String currentRouteLabel = assignmentsModel.getValueAt(modelRow, 4) + " - " + assignmentsModel.getValueAt(modelRow, 5);
        String currentStop = String.valueOf(assignmentsModel.getValueAt(modelRow, 6));
        String currentStatus = String.valueOf(assignmentsModel.getValueAt(modelRow, 8));

        JComboBox<RouteOption> cmbRoute = new JComboBox<>(routes.toArray(new RouteOption[0]));
        for (int i = 0; i < cmbRoute.getItemCount(); i++) {
            if (cmbRoute.getItemAt(i).toString().startsWith(currentRouteLabel)) {
                cmbRoute.setSelectedIndex(i);
                break;
            }
        }

        JTextField txtStop = new JTextField(currentStop);
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Active", "Suspended"});
        cmbStatus.setSelectedItem(currentStatus);

        Object[] fields = {
                "Ardayga:", new JLabel(studentInfo),
                "Baska / Jidka Cusub:", cmbRoute,
                "Goobta Laga Qaado (Pickup Stop):", txtStop,
                "Xaaladda:", cmbStatus
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Wax ka Beddel Gaadiidka Ardayga", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            RouteOption rt = (RouteOption) cmbRoute.getSelectedItem();
            if (rt == null) {
                return;
            }
            String stop = txtStop.getText().trim();
            String status = (String) cmbStatus.getSelectedItem();

            String sql = "UPDATE student_transport SET route_id = ?, pickup_stop = ?, status = ? WHERE assignment_id = ?";
            try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, rt.id);
                ps.setString(2, stop);
                ps.setString(3, status);
                ps.setInt(4, assignId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Xogta gaadiidka ardayga waa la cusboonaysiiyay!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad cusboonaysiinta: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedAssignment() {
        int selectedRow = assignmentsTable != null ? assignmentsTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro saf si aad ardayga uga saarto gaadiidka.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = assignmentsTable.convertRowIndexToModel(selectedRow);
        int assignId = (int) assignmentsModel.getValueAt(modelRow, 0);
        String studentName = String.valueOf(assignmentsModel.getValueAt(modelRow, 2));

        int confirm = JOptionPane.showConfirmDialog(this,
                "Ma hubtaa inaad " + studentName + " ka saarto jadwalka gaadiidka?",
                "Xaqiiji Ka Saaridda", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM student_transport WHERE assignment_id = ?")) {
                ps.setInt(1, assignId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Ardayga waa laga saaray jadwalka gaadiidka!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad ka saaridda: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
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

    private List<RouteOption> fetchRoutes() {
        List<RouteOption> list = new ArrayList<>();
        String sql = "SELECT route_id, bus_number, route_name, monthly_fee FROM transport_routes ORDER BY route_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new RouteOption(
                        rs.getInt("route_id"),
                        rs.getString("bus_number"),
                        rs.getString("route_name"),
                        rs.getDouble("monthly_fee")
                ));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private void loadOverviewStats() {
        try (Connection conn = DBConnection.getConnection()) {
            int totalBuses = querySingleInt(conn, "SELECT COUNT(*) FROM transport_routes");
            int activeRoutes = querySingleInt(conn, "SELECT COUNT(*) FROM transport_routes WHERE status = 'Active'");
            int assignedStudents = querySingleInt(conn, "SELECT COUNT(*) FROM student_transport WHERE status = 'Active'");
            double monthlyRevenue = querySingleDouble(conn,
                    "SELECT COALESCE(SUM(r.monthly_fee), 0) " +
                    "FROM student_transport st " +
                    "JOIN transport_routes r ON st.route_id = r.route_id " +
                    "WHERE st.status = 'Active'");

            lblTotalBuses.setText(String.valueOf(totalBuses));
            lblActiveRoutes.setText(String.valueOf(activeRoutes));
            lblAssignedStudents.setText(String.valueOf(assignedStudents));
            lblMonthlyRevenue.setText(String.format("$%.2f", monthlyRevenue));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad tirakoobka Transport: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadRoutesTable() {
        routesModel.setRowCount(0);
        String sql = "SELECT route_id, bus_number, route_name, driver_name, driver_phone, capacity, monthly_fee, status " +
                     "FROM transport_routes ORDER BY route_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                routesModel.addRow(new Object[]{
                        rs.getInt("route_id"),
                        rs.getString("bus_number"),
                        rs.getString("route_name"),
                        rs.getString("driver_name"),
                        rs.getString("driver_phone"),
                        rs.getInt("capacity"),
                        rs.getDouble("monthly_fee"),
                        rs.getString("status")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad soo akhrinta basaska: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAssignmentsTable() {
        assignmentsModel.setRowCount(0);
        String sql = "SELECT st.assignment_id, s.student_code, s.full_name, s.class_name, " +
                     "r.bus_number, r.route_name, st.pickup_stop, r.monthly_fee, st.status " +
                     "FROM student_transport st " +
                     "JOIN students s ON st.student_id = s.student_id " +
                     "JOIN transport_routes r ON st.route_id = r.route_id " +
                     "ORDER BY st.assignment_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                assignmentsModel.addRow(new Object[]{
                        rs.getInt("assignment_id"),
                        rs.getString("student_code"),
                        rs.getString("full_name"),
                        rs.getString("class_name"),
                        rs.getString("bus_number"),
                        rs.getString("route_name"),
                        rs.getString("pickup_stop"),
                        rs.getDouble("monthly_fee"),
                        rs.getString("status")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad soo akhrinta ardayda gaadiidka: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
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

    private static class RouteOption {
        final int id;
        final String busNumber;
        final String routeName;
        final double monthlyFee;

        RouteOption(int id, String busNumber, String routeName, double monthlyFee) {
            this.id = id;
            this.busNumber = busNumber;
            this.routeName = routeName;
            this.monthlyFee = monthlyFee;
        }

        @Override
        public String toString() {
            return busNumber + " - " + routeName + " ($" + String.format("%.2f", monthlyFee) + "/mo)";
        }
    }
}