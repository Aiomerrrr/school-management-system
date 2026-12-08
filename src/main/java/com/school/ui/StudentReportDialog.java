package com.school.ui;

import com.school.util.DBConnection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;

public class StudentReportDialog extends JDialog {
    private final int studentId;
    private final String studentCode;
    private final String studentName;

    private String className = "";
    private String guardianName = "";
    private String guardianPhone = "";
    private String studentStatus = "";

    private final JLabel lblGradesSummary = new JLabel("0 / 0 (0.0%)");
    private final JLabel lblAttendanceSummary = new JLabel("0%");
    private final JLabel lblFeesSummary = new JLabel("$0.00");

    private final DefaultTableModel gradesModel = new DefaultTableModel(
            new String[]{"Subject", "Type", "Term", "Score", "Max", "Percent", "Grade", "Date"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final DefaultTableModel attendanceModel = new DefaultTableModel(
            new String[]{"Date", "Status", "Remarks"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final DefaultTableModel feesModel = new DefaultTableModel(
            new String[]{"Term", "Total Fee", "Paid", "Balance", "Status", "Payment Date", "Method"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public StudentReportDialog(Frame owner, int studentId, String studentCode, String studentName) {
        super(owner, "Warbixinta Dhammaystiran ee Ardayga - " + studentCode + " (" + studentName + ")", true);
        this.studentId = studentId;
        this.studentCode = studentCode;
        this.studentName = studentName;

        setSize(980, 650);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        loadStudentProfile();
        add(buildTopPanel(), BorderLayout.NORTH);
        add(buildDetailsTabs(), BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);

        loadAllReportData();
    }

    private void loadStudentProfile() {
        String sql = "SELECT class_name, guardian_name, guardian_phone, status FROM students WHERE student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    className = rs.getString("class_name");
                    guardianName = rs.getString("guardian_name");
                    guardianPhone = rs.getString("guardian_phone");
                    studentStatus = rs.getString("status");
                }
            }
        } catch (Exception ignored) {
        }
    }

    private JPanel buildTopPanel() {
        JPanel top = new JPanel(new BorderLayout(10, 10));
        top.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));

        JPanel infoCard = new JPanel(new GridLayout(2, 2, 10, 4));
        infoCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Xogta Ardayga & Waalidka"),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        infoCard.add(new JLabel("Ardayga: " + studentCode + " — " + studentName));
        infoCard.add(new JLabel("Fasalka (Class): " + nonEmpty(className) + "  |  Xaaladda: " + nonEmpty(studentStatus)));
        infoCard.add(new JLabel("Waalidka (Guardian): " + nonEmpty(guardianName)));
        infoCard.add(new JLabel("Telefoonka Waalidka: " + nonEmpty(guardianPhone)));

        JPanel summaryGrid = new JPanel(new GridLayout(1, 3, 10, 10));
        summaryGrid.add(createSummaryBox("Grades & Natiijooyinka", lblGradesSummary, new Color(227, 242, 253)));
        summaryGrid.add(createSummaryBox("Xaadirinta (Attendance)", lblAttendanceSummary, new Color(232, 245, 233)));
        summaryGrid.add(createSummaryBox("Fee-ga & Hadhaaga", lblFeesSummary, new Color(255, 243, 224)));

        top.add(infoCard, BorderLayout.NORTH);
        top.add(summaryGrid, BorderLayout.CENTER);
        return top;
    }

    private JPanel createSummaryBox(String title, JLabel valueLabel, Color bg) {
        JPanel box = new JPanel(new BorderLayout(4, 4));
        box.setBackground(bg);
        box.setOpaque(true);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(180, 195, 210), 1),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 13));

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);

        box.add(lblTitle, BorderLayout.NORTH);
        box.add(valueLabel, BorderLayout.CENTER);
        return box;
    }

    private JTabbedPane buildDetailsTabs() {
        JTabbedPane detailTabs = new JTabbedPane();

        JTable tblGrades = new JTable(gradesModel);
        tblGrades.setAutoCreateRowSorter(true);
        detailTabs.addTab("Grades & Imtixaannada", new JScrollPane(tblGrades));

        JTable tblAtt = new JTable(attendanceModel);
        tblAtt.setAutoCreateRowSorter(true);
        detailTabs.addTab("Xaadirinta (Attendance)", new JScrollPane(tblAtt));

        JTable tblFees = new JTable(feesModel);
        tblFees.setAutoCreateRowSorter(true);
        detailTabs.addTab("Fee-ga (Fees)", new JScrollPane(tblFees));

        return detailTabs;
    }

    private JPanel buildBottomPanel() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));

        JButton btnExport = new JButton("Kaydi Warbixin (.TXT)");
        btnExport.addActionListener(e -> exportReportToTextFile());

        JButton btnClose = new JButton("Xidh (Close)");
        btnClose.addActionListener(e -> dispose());

        bottom.add(btnExport);
        bottom.add(btnClose);
        return bottom;
    }

    private void loadAllReportData() {
        loadGradesAndComputeSummary();
        loadAttendanceAndComputeSummary();
        loadFeesAndComputeSummary();
    }

    private void loadGradesAndComputeSummary() {
        gradesModel.setRowCount(0);
        double totalScore = 0.0;
        double totalMax = 0.0;
        int count = 0;

        String sql = "SELECT subject_name, assessment_type, term, score, max_score, recorded_at " +
                     "FROM assessments WHERE student_id = ? ORDER BY recorded_at DESC, assessment_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    count++;
                    String subject = rs.getString("subject_name");
                    String type = rs.getString("assessment_type");
                    String term = rs.getString("term");
                    double score = rs.getDouble("score");
                    double max = rs.getDouble("max_score");
                    double pct = max > 0 ? (score / max) * 100.0 : 0.0;
                    Timestamp ts = rs.getTimestamp("recorded_at");
                    String dateStr = ts != null ? ts.toLocalDateTime().toLocalDate().toString() : "";

                    totalScore += score;
                    totalMax += max;

                    gradesModel.addRow(new Object[]{
                            subject,
                            type,
                            term,
                            score,
                            max,
                            String.format("%.1f%%", pct),
                            computeLetterGrade(pct),
                            dateStr
                    });
                }
            }
        } catch (Exception ignored) {
        }

        if (count == 0) {
            lblGradesSummary.setText("Wax natiijo ah lama gelin");
        } else {
            double overallPct = totalMax > 0 ? (totalScore / totalMax) * 100.0 : 0.0;
            lblGradesSummary.setText(String.format("%.1f / %.1f (%.1f%% - Grade %s)",
                    totalScore, totalMax, overallPct, computeLetterGrade(overallPct)));
        }
    }

    private void loadAttendanceAndComputeSummary() {
        attendanceModel.setRowCount(0);
        int totalDays = 0;
        int presentCount = 0;
        int absentCount = 0;
        int lateCount = 0;
        int excusedCount = 0;

        String sql = "SELECT attendance_date, status, remarks FROM attendance " +
                     "WHERE student_id = ? ORDER BY attendance_date DESC, attendance_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    totalDays++;
                    String dateStr = rs.getDate("attendance_date").toString();
                    String status = rs.getString("status");
                    String remarks = rs.getString("remarks");

                    if ("Present".equalsIgnoreCase(status)) presentCount++;
                    else if ("Absent".equalsIgnoreCase(status)) absentCount++;
                    else if ("Late".equalsIgnoreCase(status)) lateCount++;
                    else if ("Excused".equalsIgnoreCase(status)) excusedCount++;

                    attendanceModel.addRow(new Object[]{dateStr, status, remarks});
                }
            }
        } catch (Exception ignored) {
        }

        if (totalDays == 0) {
            lblAttendanceSummary.setText("Xog xaadirin lama hayo");
        } else {
            double attRate = ((presentCount + lateCount) * 100.0) / totalDays;
            lblAttendanceSummary.setText(String.format("%.1f%% (P:%d | A:%d | L:%d | E:%d)",
                    attRate, presentCount, absentCount, lateCount, excusedCount));
        }
    }

    private void loadFeesAndComputeSummary() {
        feesModel.setRowCount(0);
        double totalFee = 0.0;
        double totalPaid = 0.0;
        double totalBalance = 0.0;

        String sql = "SELECT term, total_fee, paid_amount, balance, status, payment_date, payment_method " +
                     "FROM student_fees WHERE student_id = ? ORDER BY fee_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String term = rs.getString("term");
                    double fee = rs.getDouble("total_fee");
                    double paid = rs.getDouble("paid_amount");
                    double bal = rs.getDouble("balance");
                    String status = rs.getString("status");
                    String payDate = rs.getDate("payment_date") != null ? rs.getDate("payment_date").toString() : "";
                    String method = rs.getString("payment_method");

                    totalFee += fee;
                    totalPaid += paid;
                    totalBalance += bal;

                    feesModel.addRow(new Object[]{term, fee, paid, bal, status, payDate, method});
                }
            }
        } catch (Exception ignored) {
        }

        if (feesModel.getRowCount() == 0) {
            lblFeesSummary.setText("Xog fee lama diiwaangelin");
        } else {
            lblFeesSummary.setText(String.format("Paid: $%.2f / $%.2f | Bal: $%.2f",
                    totalPaid, totalFee, totalBalance));
        }
    }

    private void exportReportToTextFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("Warbixinta_" + studentCode + "_" + LocalDate.now() + ".txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try (PrintWriter out = new PrintWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
                out.println("==========================================================");
                out.println("WARBIXINTA DHAMMAYSTIRAN EE ARDAYGA (PARENT REPORT)");
                out.println("==========================================================");
                out.println("Taariikhda Warbixinta: " + LocalDate.now());
                out.println("Ardayga: " + studentCode + " - " + studentName);
                out.println("Fasalka: " + nonEmpty(className) + " | Xaaladda: " + nonEmpty(studentStatus));
                out.println("Waalidka: " + nonEmpty(guardianName) + " (" + nonEmpty(guardianPhone) + ")");
                out.println();
                out.println("KOOBKA GUUD:");
                out.println("- Grades:     " + lblGradesSummary.getText());
                out.println("- Attendance: " + lblAttendanceSummary.getText());
                out.println("- Fees:       " + lblFeesSummary.getText());
                out.println();
                out.println("--- GRADES & IMTIXAANNADA ---");
                for (int r = 0; r < gradesModel.getRowCount(); r++) {
                    out.printf("  * %s | %s (%s): %.1f / %.1f [%s - %s] (%s)%n",
                            gradesModel.getValueAt(r, 0),
                            gradesModel.getValueAt(r, 1),
                            gradesModel.getValueAt(r, 2),
                            gradesModel.getValueAt(r, 3),
                            gradesModel.getValueAt(r, 4),
                            gradesModel.getValueAt(r, 5),
                            gradesModel.getValueAt(r, 6),
                            gradesModel.getValueAt(r, 7));
                }
                out.println();
                out.println("--- XAADIRINTA (ATTENDANCE) ---");
                for (int r = 0; r < attendanceModel.getRowCount(); r++) {
                    out.printf("  * %s | %s | %s%n",
                            attendanceModel.getValueAt(r, 0),
                            attendanceModel.getValueAt(r, 1),
                            nonEmpty(String.valueOf(attendanceModel.getValueAt(r, 2))));
                }
                out.println();
                out.println("--- FEE-GA (FEES) ---");
                for (int r = 0; r < feesModel.getRowCount(); r++) {
                    out.printf("  * %s | Total: %s | Paid: %s | Balance: %s | %s%n",
                            feesModel.getValueAt(r, 0),
                            feesModel.getValueAt(r, 1),
                            feesModel.getValueAt(r, 2),
                            feesModel.getValueAt(r, 3),
                            feesModel.getValueAt(r, 4));
                }
                JOptionPane.showMessageDialog(this, "Warbixinta si guul ah ayaa loo kaydiyay:\n" + file.getAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khalad markii faylka la kaydinayay: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private String computeLetterGrade(double pct) {
        if (pct >= 87.0) return "A";
        if (pct >= 77.0) return "B";
        if (pct >= 65.0) return "C";
        if (pct >= 50.0) return "D";
        return "F";
    }

    private String nonEmpty(String val) {
        return (val == null || val.trim().isEmpty() || "null".equalsIgnoreCase(val.trim())) ? "-" : val.trim();
    }
}