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
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class AcademicDashboard extends JFrame {
    private static final Color CARD_BG = Color.WHITE;
    private static final Color CARD_HOVER_BG = new Color(227, 242, 253);
    private static final Color CARD_BORDER = new Color(180, 195, 210);
    private static final Color CARD_HOVER_BORDER = new Color(25, 118, 210);

    private final User currentUser;
    private final JTabbedPane tabs = new JTabbedPane();

    private final JLabel lblActiveStudents = new JLabel("0");
    private final JLabel lblPresentToday = new JLabel("0");
    private final JLabel lblAbsentToday = new JLabel("0");
    private final JLabel lblTotalAssessments = new JLabel("0");

    private final DefaultTableModel attendanceModel = new DefaultTableModel(
            new String[]{"Att ID", "Student Code", "Student Name", "Class", "Date", "Status", "Remarks"}, 0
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
    private final TableRowSorter<DefaultTableModel> attendanceSorter = new TableRowSorter<>(attendanceModel);
    private final JTextField txtSearchAttendance = new JTextField(26);
    private JTable attendanceTable;

    private final DefaultTableModel assessmentsModel = new DefaultTableModel(
            new String[]{"ID", "Student Code", "Student Name", "Class", "Subject", "Type", "Term", "Score", "Max", "Percent", "Grade", "Recorded At"}, 0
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
            if (columnIndex == 7 || columnIndex == 8) {
                return Double.class;
            }
            return String.class;
        }
    };
    private final TableRowSorter<DefaultTableModel> assessmentsSorter = new TableRowSorter<>(assessmentsModel);
    private final JTextField txtSearchAssessments = new JTextField(26);
    private JTable assessmentsTable;

    public AcademicDashboard(User user) {
        this.currentUser = user;
        setTitle("Academic Dashboard - " + user.getFullName());
        setSize(1160, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout(10, 10));
        add(buildHeaderPanel(), BorderLayout.NORTH);

        tabs.addTab("Guudmar (Overview)", buildOverviewPanel());
        tabs.addTab("Xaadirinta (Attendance)", buildAttendancePanel());
        tabs.addTab("Assignments & Imtixaannada", buildAssessmentsPanel());
        add(tabs, BorderLayout.CENTER);

        refreshAllData();
    }

    private void refreshAllData() {
        loadOverviewStats();
        loadAttendanceTable();
        loadAssessmentsTable();
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel title = new JLabel("Xarunta Maamulka Waxbarashada (Academics)");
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
                "Ardayda Firfircoon (Active Students)",
                "Guji si aad u diiwaangeliso xaadirinta ardayda",
                lblActiveStudents,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Jooga Maanta (Present Today)",
                "Guji si aad u eegto faahfaahinta xaadirinta",
                lblPresentToday,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Maqan Maanta (Absent Today)",
                "Guji si aad u hubiso ardayda maqan",
                lblAbsentToday,
                () -> tabs.setSelectedIndex(1)
        ));

        grid.add(createInteractiveStatCard(
                "Assignments & Imtixaanno",
                "Guji si aad u geliso ama u eegto natiijooyinka",
                lblTotalAssessments,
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

    private JPanel buildAttendancePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Xaadirin (Arday / Code / Fasal / Taariikh / Status):", txtSearchAttendance, attendanceSorter), BorderLayout.NORTH);

        attendanceTable = new JTable(attendanceModel);
        attendanceTable.setRowSorter(attendanceSorter);
        attendanceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(attendanceTable), BorderLayout.CENTER);

        JButton btnFullReport = new JButton("Warbixin Arday (Grades + Attendance + Fees)");
        btnFullReport.addActionListener(e -> openStudentFullReportDialog());

        JButton btnDeleteAtt = new JButton("Tirtir (Delete)");
        btnDeleteAtt.addActionListener(e -> deleteSelectedAttendance());

        JButton btnEditAtt = new JButton("Wax ka Beddel (Edit)");
        btnEditAtt.addActionListener(e -> showEditAttendanceDialog());

        JButton btnAddAtt = new JButton("Diiwaangeli Xaadirin (Record Attendance)");
        btnAddAtt.addActionListener(e -> showAddAttendanceDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomBar.add(btnFullReport);
        bottomBar.add(btnDeleteAtt);
        bottomBar.add(btnEditAtt);
        bottomBar.add(btnAddAtt);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildAssessmentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(createSearchBar("Raadi Natiijo (Arday / Code / Fasal / Maaddo / Term / Grade):", txtSearchAssessments, assessmentsSorter), BorderLayout.NORTH);

        assessmentsTable = new JTable(assessmentsModel);
        assessmentsTable.setRowSorter(assessmentsSorter);
        assessmentsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(assessmentsTable), BorderLayout.CENTER);

        JButton btnFullReport = new JButton("Warbixin Arday (Grades + Attendance + Fees)");
        btnFullReport.addActionListener(e -> openStudentFullReportDialog());

        JButton btnDeleteAss = new JButton("Tirtir Natiijo (Delete)");
        btnDeleteAss.addActionListener(e -> deleteSelectedAssessment());

        JButton btnEditAss = new JButton("Wax ka Beddel Natiijo (Edit)");
        btnEditAss.addActionListener(e -> showEditAssessmentDialog());

        JButton btnAddAss = new JButton("Ku Dar Assignment / Imtixaan");
        btnAddAss.addActionListener(e -> showAddAssessmentDialog());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomBar.add(btnFullReport);
        bottomBar.add(btnDeleteAss);
        bottomBar.add(btnEditAss);
        bottomBar.add(btnAddAss);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private void openStudentFullReportDialog() {
        List<StudentOption> students = fetchActiveStudents();
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiraan arday firfircoon.", "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Integer preselectedId = null;
        if (tabs.getSelectedIndex() == 1 && attendanceTable != null && attendanceTable.getSelectedRow() != -1) {
            int modelRow = attendanceTable.convertRowIndexToModel(attendanceTable.getSelectedRow());
            String code = String.valueOf(attendanceModel.getValueAt(modelRow, 1));
            for (StudentOption s : students) {
                if (s.code.equals(code)) {
                    preselectedId = s.id;
                    break;
                }
            }
        } else if (tabs.getSelectedIndex() == 2 && assessmentsTable != null && assessmentsTable.getSelectedRow() != -1) {
            int modelRow = assessmentsTable.convertRowIndexToModel(assessmentsTable.getSelectedRow());
            String code = String.valueOf(assessmentsModel.getValueAt(modelRow, 1));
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

    private double getMaxScoreForType(String type) {
        if (type == null) return 10.0;
        return switch (type) {
            case "Assignment", "Quiz" -> 10.0;
            case "Midterm" -> 20.0;
            case "Final" -> 60.0;
            default -> 10.0;
        };
    }

    private void showAddAttendanceDialog() {
        List<StudentOption> students = fetchActiveStudents();
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiraan arday firfircoon oo la diiwaangeliyo.", "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JComboBox<StudentOption> cmbStudent = new JComboBox<>(students.toArray(new StudentOption[0]));
        JTextField txtDate = new JTextField(LocalDate.now().toString());
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Present", "Absent", "Late", "Excused"});
        JTextField txtRemarks = new JTextField();

        Object[] fields = {
                "Dooro Ardayga:", cmbStudent,
                "Taariikhda (YYYY-MM-DD):", txtDate,
                "Xaaladda (Status):", cmbStatus,
                "Faallo (Remarks - ikhtiyaari):", txtRemarks
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Diiwaangeli Xaadirinta Ardayga", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                StudentOption st = (StudentOption) cmbStudent.getSelectedItem();
                if (st == null) {
                    return;
                }
                Date attDate = Date.valueOf(txtDate.getText().trim());
                String status = (String) cmbStatus.getSelectedItem();
                String remarks = txtRemarks.getText().trim();

                String sql = "INSERT INTO attendance (student_id, attendance_date, status, remarks, recorded_by) " +
                             "VALUES (?, ?, ?, ?, ?) " +
                             "ON DUPLICATE KEY UPDATE status = VALUES(status), remarks = VALUES(remarks), recorded_by = VALUES(recorded_by)";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, st.id);
                    ps.setDate(2, attDate);
                    ps.setString(3, status);
                    ps.setString(4, remarks);
                    ps.setInt(5, currentUser.getUserId());
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Xaadirinta si guul ah ayaa loo kaydiyay!");
                    refreshAllData();
                }
            } catch (IllegalArgumentException dateEx) {
                JOptionPane.showMessageDialog(this, "Fadlan taariikhda u qor qaabka YYYY-MM-DD (tusaale: 2026-12-04).",
                        "Khalad Taariikh", JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad xaadirinta: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showEditAttendanceDialog() {
        int selectedRow = attendanceTable != null ? attendanceTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro saf ka mid ah jadwalka xaadirinta.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = attendanceTable.convertRowIndexToModel(selectedRow);
        int attId = (int) attendanceModel.getValueAt(modelRow, 0);
        String studentInfo = attendanceModel.getValueAt(modelRow, 1) + " - " + attendanceModel.getValueAt(modelRow, 2);
        String currentDate = String.valueOf(attendanceModel.getValueAt(modelRow, 4));
        String currentStatus = String.valueOf(attendanceModel.getValueAt(modelRow, 5));
        String currentRemarks = attendanceModel.getValueAt(modelRow, 6) == null ? "" : String.valueOf(attendanceModel.getValueAt(modelRow, 6));

        JTextField txtDate = new JTextField(currentDate);
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Present", "Absent", "Late", "Excused"});
        cmbStatus.setSelectedItem(currentStatus);
        JTextField txtRemarks = new JTextField(currentRemarks);

        Object[] fields = {
                "Ardayga:", new JLabel(studentInfo),
                "Taariikhda (YYYY-MM-DD):", txtDate,
                "Xaaladda (Status):", cmbStatus,
                "Faallo (Remarks):", txtRemarks
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Wax ka Beddel Xaadirinta", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                Date attDate = Date.valueOf(txtDate.getText().trim());
                String status = (String) cmbStatus.getSelectedItem();
                String remarks = txtRemarks.getText().trim();

                String sql = "UPDATE attendance SET attendance_date = ?, status = ?, remarks = ?, recorded_by = ? WHERE attendance_id = ?";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setDate(1, attDate);
                    ps.setString(2, status);
                    ps.setString(3, remarks);
                    ps.setInt(4, currentUser.getUserId());
                    ps.setInt(5, attId);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Xaadirinta si guul ah ayaa loo cusboonaysiiyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad cusboonaysiinta xaadirinta: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedAttendance() {
        int selectedRow = attendanceTable != null ? attendanceTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro saf si aad u tirtirto.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = attendanceTable.convertRowIndexToModel(selectedRow);
        int attId = (int) attendanceModel.getValueAt(modelRow, 0);
        String studentName = String.valueOf(attendanceModel.getValueAt(modelRow, 2));
        String date = String.valueOf(attendanceModel.getValueAt(modelRow, 4));

        int confirm = JOptionPane.showConfirmDialog(this,
                "Ma hubtaa inaad tirtirto xaadirinta " + studentName + " ee taariikhda " + date + "?",
                "Xaqiiji Tirtiridda", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM attendance WHERE attendance_id = ?")) {
                ps.setInt(1, attId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Xaadirinta waa la tirtiray!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad tirtiridda: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAddAssessmentDialog() {
        List<StudentOption> students = fetchActiveStudents();
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ma jiraan arday firfircoon.", "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JComboBox<StudentOption> cmbStudent = new JComboBox<>(students.toArray(new StudentOption[0]));
        JTextField txtSubject = new JTextField("Mathematics");
        JComboBox<String> cmbType = new JComboBox<>(new String[]{"Assignment", "Quiz", "Midterm", "Final"});
        JTextField txtTerm = new JTextField("Term 1 - 2026");
        JTextField txtMax = new JTextField("10");
        txtMax.setEditable(false);
        JTextField txtScore = new JTextField();

        cmbType.addActionListener(e -> {
            String selectedType = (String) cmbType.getSelectedItem();
            double maxVal = getMaxScoreForType(selectedType);
            txtMax.setText(maxVal == Math.floor(maxVal) ? String.valueOf((int) maxVal) : String.valueOf(maxVal));
        });

        Object[] fields = {
                "Dooro Ardayga:", cmbStudent,
                "Maaddada (Subject Name):", txtSubject,
                "Nooca (Assessment Type):", cmbType,
                "Term (e.g. Term 1 - 2026):", txtTerm,
                "Max Score (Automatic):", txtMax,
                "Dhibcaha uu Keenay (Score):", txtScore
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Ku Dar Assignment / Imtixaan", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                StudentOption st = (StudentOption) cmbStudent.getSelectedItem();
                if (st == null) {
                    return;
                }
                String subjectName = txtSubject.getText().trim();
                String type = (String) cmbType.getSelectedItem();
                String term = txtTerm.getText().trim();
                double maxScore = getMaxScoreForType(type);
                double score = Double.parseDouble(txtScore.getText().trim());

                if (subjectName.isEmpty() || term.isEmpty() || score < 0 || score > maxScore) {
                    JOptionPane.showMessageDialog(this,
                            "Fadlan hubi in maaddada iyo term-ku buuxaan, score-kuna u dhexeeyo 0 ilaa " + maxScore + " (" + type + ").",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String sql = "INSERT INTO assessments (student_id, subject_name, assessment_type, term, score, max_score, recorded_by) " +
                             "VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, st.id);
                    ps.setString(2, subjectName);
                    ps.setString(3, type);
                    ps.setString(4, term);
                    ps.setDouble(5, score);
                    ps.setDouble(6, maxScore);
                    ps.setInt(7, currentUser.getUserId());
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Natiijada si guul ah ayaa loo diiwaangeliyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad diiwaangelinta natiijada: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showEditAssessmentDialog() {
        int selectedRow = assessmentsTable != null ? assessmentsTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro natiijo ka mid ah jadwalka.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = assessmentsTable.convertRowIndexToModel(selectedRow);
        int assId = (int) assessmentsModel.getValueAt(modelRow, 0);
        String studentInfo = assessmentsModel.getValueAt(modelRow, 1) + " - " + assessmentsModel.getValueAt(modelRow, 2);
        String currentSubject = String.valueOf(assessmentsModel.getValueAt(modelRow, 4));
        String currentType = String.valueOf(assessmentsModel.getValueAt(modelRow, 5));
        String currentTerm = String.valueOf(assessmentsModel.getValueAt(modelRow, 6));
        String currentScore = String.valueOf(assessmentsModel.getValueAt(modelRow, 7));

        JTextField txtSubject = new JTextField(currentSubject);
        JComboBox<String> cmbType = new JComboBox<>(new String[]{"Assignment", "Quiz", "Midterm", "Final"});
        cmbType.setSelectedItem(currentType);
        JTextField txtTerm = new JTextField(currentTerm);

        double initialMax = getMaxScoreForType(currentType);
        JTextField txtMax = new JTextField(String.valueOf((int) initialMax));
        txtMax.setEditable(false);
        JTextField txtScore = new JTextField(currentScore);

        cmbType.addActionListener(e -> {
            String selectedType = (String) cmbType.getSelectedItem();
            double maxVal = getMaxScoreForType(selectedType);
            txtMax.setText(String.valueOf((int) maxVal));
        });

        Object[] fields = {
                "Ardayga:", new JLabel(studentInfo),
                "Maaddada (Subject Name):", txtSubject,
                "Nooca (Type):", cmbType,
                "Term:", txtTerm,
                "Max Score (Automatic):", txtMax,
                "Score:", txtScore
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Wax ka Beddel Natiijada", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String subjectName = txtSubject.getText().trim();
                String type = (String) cmbType.getSelectedItem();
                String term = txtTerm.getText().trim();
                double maxScore = getMaxScoreForType(type);
                double score = Double.parseDouble(txtScore.getText().trim());

                if (subjectName.isEmpty() || term.isEmpty() || score < 0 || score > maxScore) {
                    JOptionPane.showMessageDialog(this,
                            "Fadlan hubi in xogta ay buuxdo, score-kuna u dhexeeyo 0 ilaa " + maxScore + " (" + type + ").",
                            "Digniin", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String sql = "UPDATE assessments SET subject_name = ?, assessment_type = ?, term = ?, score = ?, " +
                             "max_score = ?, recorded_by = ? WHERE assessment_id = ?";
                try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, subjectName);
                    ps.setString(2, type);
                    ps.setString(3, term);
                    ps.setDouble(4, score);
                    ps.setDouble(5, maxScore);
                    ps.setInt(6, currentUser.getUserId());
                    ps.setInt(7, assId);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Natiijada si guul ah ayaa loo cusboonaysiiyay!");
                    refreshAllData();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad cusboonaysiinta natiijada: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedAssessment() {
        int selectedRow = assessmentsTable != null ? assessmentsTable.getSelectedRow() : -1;
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Fadlan marka hore dooro natiijo si aad u tirtirto.",
                    "Digniin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = assessmentsTable.convertRowIndexToModel(selectedRow);
        int assId = (int) assessmentsModel.getValueAt(modelRow, 0);
        String studentName = String.valueOf(assessmentsModel.getValueAt(modelRow, 2));
        String subject = String.valueOf(assessmentsModel.getValueAt(modelRow, 4));
        String term = String.valueOf(assessmentsModel.getValueAt(modelRow, 6));

        int confirm = JOptionPane.showConfirmDialog(this,
                "Ma hubtaa inaad tirtirto natiijada " + studentName + " (" + subject + " - " + term + ")?",
                "Xaqiiji Tirtiridda", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM assessments WHERE assessment_id = ?")) {
                ps.setInt(1, assId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Natiijada waa la tirtiray!");
                refreshAllData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad tirtiridda: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private List<StudentOption> fetchActiveStudents() {
        List<StudentOption> list = new ArrayList<>();
        String sql = "SELECT student_id, student_code, full_name, class_name FROM students WHERE status = 'Active' ORDER BY student_id ASC";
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
            lblActiveStudents.setText(String.valueOf(querySingleInt(conn, "SELECT COUNT(*) FROM students WHERE status = 'Active'")));
            lblPresentToday.setText(String.valueOf(querySingleInt(conn, "SELECT COUNT(*) FROM attendance WHERE attendance_date = CURRENT_DATE AND status = 'Present'")));
            lblAbsentToday.setText(String.valueOf(querySingleInt(conn, "SELECT COUNT(*) FROM attendance WHERE attendance_date = CURRENT_DATE AND status = 'Absent'")));
            lblTotalAssessments.setText(String.valueOf(querySingleInt(conn, "SELECT COUNT(*) FROM assessments")));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad tirakoobka Academics: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAttendanceTable() {
        attendanceModel.setRowCount(0);
        String sql = "SELECT a.attendance_id, s.student_code, s.full_name, s.class_name, a.attendance_date, a.status, a.remarks " +
                     "FROM attendance a JOIN students s ON a.student_id = s.student_id " +
                     "ORDER BY a.attendance_date DESC, a.attendance_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                attendanceModel.addRow(new Object[]{
                        rs.getInt("attendance_id"),
                        rs.getString("student_code"),
                        rs.getString("full_name"),
                        rs.getString("class_name"),
                        rs.getDate("attendance_date").toString(),
                        rs.getString("status"),
                        rs.getString("remarks")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad soo akhrinta xaadirinta: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAssessmentsTable() {
        assessmentsModel.setRowCount(0);
        String sql = "SELECT a.assessment_id, s.student_code, s.full_name, s.class_name, a.subject_name, " +
                     "a.assessment_type, a.term, a.score, a.max_score, a.recorded_at " +
                     "FROM assessments a JOIN students s ON a.student_id = s.student_id " +
                     "ORDER BY a.recorded_at DESC, a.assessment_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                double score = rs.getDouble("score");
                double max = rs.getDouble("max_score");
                double pct = max > 0 ? (score / max) * 100.0 : 0.0;
                Timestamp ts = rs.getTimestamp("recorded_at");
                String recordedDate = ts != null ? ts.toLocalDateTime().toLocalDate().toString() : "";

                assessmentsModel.addRow(new Object[]{
                        rs.getInt("assessment_id"),
                        rs.getString("student_code"),
                        rs.getString("full_name"),
                        rs.getString("class_name"),
                        rs.getString("subject_name"),
                        rs.getString("assessment_type"),
                        rs.getString("term"),
                        score,
                        max,
                        String.format("%.1f%%", pct),
                        computeLetterGrade(pct),
                        recordedDate
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Khalad soo akhrinta imtixaannada: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String computeLetterGrade(double pct) {
        if (pct >= 87.0) return "A";
        if (pct >= 77.0) return "B";
        if (pct >= 65.0) return "C";
        if (pct >= 50.0) return "D";
        return "F";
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