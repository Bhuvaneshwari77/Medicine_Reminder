import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class MedSave {

    static class Reminder {
        int id;
        String name;
        String date;   // Format: YYYY-MM-DD
        int hour24;    // 0-23
        int minute;    // 0-59
        String displayTime;
        boolean triggered = false;

        Reminder(String name, String date, int hour24, int minute, String displayTime) {
            this.name = name;
            this.date = date;
            this.hour24 = hour24;
            this.minute = minute;
            this.displayTime = displayTime;
        }
    }

    static List<Reminder> reminderList = new ArrayList<>();
    static DefaultTableModel model;
    static JFrame frame;
    static JButton btnStopAlarm;
    static Clip activeClip;
    static volatile boolean isAlarmPlaying = false;

    static Connection getConnection() throws SQLException {
        String url = "jdbc:mysql://localhost:3306/user_db";
        String user = "root";
        String password = "Sitara@1999*";
        return DriverManager.getConnection(url, user, password);
    }

    public static void main(String[] args) {

        frame = new JFrame("CareChime");
        JTable table = new JTable();

        // Soft Sky Blue Background
        frame.getContentPane().setBackground(new Color(235, 245, 251));

        // Centered Title Banner
        JLabel titleLabel = new JLabel("CARECHIME - MEDICINE REMINDER", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        titleLabel.setForeground(new Color(27, 79, 114));
        titleLabel.setBounds(0, 10, 1100, 40);
        frame.add(titleLabel);

        // Table Columns: Name, Date, Time
        Object[] columns = {"Medicine Name", "Date (YYYY-MM-DD)", "Time"};
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table.setModel(model);

        // Load saved reminders from MySQL on startup
        try (Connection conn = getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM reminders")) {
            while (rs.next()) {
                Reminder r = new Reminder(
                    rs.getString("med_name"),
                    rs.getString("med_date"),
                    rs.getInt("hour24"),
                    rs.getInt("minute"),
                    rs.getString("display_time")
                );
                r.id = rs.getInt("id");
                reminderList.add(r);
                model.addRow(new Object[]{r.name, r.date, r.displayTime});
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        // Table Styling
        table.setBackground(Color.WHITE);
        table.setForeground(new Color(33, 47, 61));
        table.setSelectionBackground(new Color(174, 214, 241));
        table.setSelectionForeground(Color.BLACK);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 18));
        table.getTableHeader().setBackground(new Color(41, 128, 185));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setRowHeight(32);

        JScrollPane pane = new JScrollPane(table);
        pane.setBounds(25, 58, 1035, 285);
        pane.getViewport().setBackground(Color.WHITE);
        frame.add(pane);

        // Labels Styling
        Font labelFont = new Font("Segoe UI", Font.BOLD, 15);
        Color labelColor = new Color(27, 79, 114);

        JLabel lblName = new JLabel("Medicine Name:");
        JLabel lblDate = new JLabel("Start Date (YYYY-MM-DD):");
        JLabel lblDays = new JLabel("Repeat for Days (e.g. 30):");
        JLabel lblHour = new JLabel("Hour (1-12):");
        JLabel lblMin  = new JLabel("Minute (0-59):");
        JLabel lblAmPm = new JLabel("AM / PM:");

        JLabel[] labels = {lblName, lblDate, lblDays, lblHour, lblMin, lblAmPm};
        for (JLabel lbl : labels) {
            lbl.setFont(labelFont);
            lbl.setForeground(labelColor);
            frame.add(lbl);
        }

        // Input Fields
        JTextField medName = new JTextField();
        JTextField txtDate = new JTextField(LocalDate.now().toString());
        JTextField txtDays = new JTextField("1");
        JTextField timeH = new JTextField();
        JTextField timeM = new JTextField();
        JComboBox<String> amPmBox = new JComboBox<>(new String[]{"AM", "PM"});

        Color boxBgColor = new Color(254, 249, 231);
        Color boxTextColor = new Color(28, 40, 51);
        Font boxFont = new Font("Segoe UI", Font.PLAIN, 16);

        JTextField[] fields = {medName, txtDate, txtDays, timeH, timeM};
        for (JTextField field : fields) {
            field.setBackground(boxBgColor);
            field.setForeground(boxTextColor);
            field.setFont(boxFont);
            field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(93, 173, 226), 1),
                BorderFactory.createEmptyBorder(2, 8, 2, 8)
            ));
            frame.add(field);
        }

        amPmBox.setBackground(boxBgColor);
        amPmBox.setForeground(boxTextColor);
        amPmBox.setFont(boxFont);
        frame.add(amPmBox);

        // Left Column Positions
        lblName.setBounds(25, 365, 195, 30);
        medName.setBounds(225, 365, 180, 32);

        lblDate.setBounds(25, 410, 195, 30);
        txtDate.setBounds(225, 410, 180, 32);

        lblDays.setBounds(25, 455, 195, 30);
        txtDays.setBounds(225, 455, 180, 32);

        // Middle Column Positions
        lblHour.setBounds(440, 365, 120, 30);
        timeH.setBounds(565, 365, 140, 32);

        lblMin.setBounds(440, 410, 120, 30);
        timeM.setBounds(565, 410, 140, 32);

        lblAmPm.setBounds(440, 455, 120, 30);
        amPmBox.setBounds(565, 455, 140, 32);

        // Action Buttons
        JButton btnAdd = new JButton("Add");
        JButton btnUpdate = new JButton("Update");
        JButton btnDelete = new JButton("Delete");
        btnStopAlarm = new JButton("STOP ALARM");

        Font btnFont = new Font("Segoe UI", Font.BOLD, 16);
        btnAdd.setFont(btnFont);
        btnAdd.setBackground(new Color(39, 174, 96));
        btnAdd.setForeground(Color.WHITE);
        btnAdd.setFocusPainted(false);

        btnUpdate.setFont(btnFont);
        btnUpdate.setBackground(new Color(41, 128, 185));
        btnUpdate.setForeground(Color.WHITE);
        btnUpdate.setFocusPainted(false);

        btnDelete.setFont(btnFont);
        btnDelete.setBackground(new Color(192, 57, 43));
        btnDelete.setForeground(Color.WHITE);
        btnDelete.setFocusPainted(false);

        btnStopAlarm.setFont(new Font("Segoe UI", Font.BOLD, 17));
        btnStopAlarm.setBackground(new Color(142, 68, 173));
        btnStopAlarm.setForeground(Color.WHITE);
        btnStopAlarm.setFocusPainted(false);
        btnStopAlarm.setEnabled(false);

        btnAdd.setBounds(750, 365, 310, 34);
        btnUpdate.setBounds(750, 410, 150, 34);
        btnDelete.setBounds(910, 410, 150, 34);
        btnStopAlarm.setBounds(750, 455, 310, 42);

        frame.add(btnAdd);
        frame.add(btnUpdate);
        frame.add(btnDelete);
        frame.add(btnStopAlarm);

        // Populate input fields when clicking a row in the table
        table.getSelectionModel().addListSelectionListener(e -> {
            int i = table.getSelectedRow();
            if (i >= 0 && i < reminderList.size()) {
                Reminder r = reminderList.get(i);
                medName.setText(r.name);
                txtDate.setText(r.date);
                int h12 = r.hour24 % 12;
                if (h12 == 0) h12 = 12;
                timeH.setText(String.valueOf(h12));
                timeM.setText(String.valueOf(r.minute));
                amPmBox.setSelectedItem(r.hour24 >= 12 ? "PM" : "AM");
            }
        });

        // STOP ALARM BUTTON ACTION
        btnStopAlarm.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                stopSound();
            }
        });

        // ADD BUTTON ACTION
        btnAdd.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String name = medName.getText().trim();
                String dateStr = txtDate.getText().trim();
                String daysStr = txtDays.getText().trim();
                String hourStr = timeH.getText().trim();
                String minStr = timeM.getText().trim();
                String ampm = amPmBox.getSelectedItem().toString();

                if (name.isEmpty()) {
                    JOptionPane.showMessageDialog(frame, "Please enter the Medicine Name.");
                    return;
                }

                try {

LocalDate startDate = LocalDate.parse(dateStr);
int days = Integer.parseInt(daysStr);
int hour = Integer.parseInt(hourStr);
int min = Integer.parseInt(minStr);
if (days < 1 || hour < 1 || hour > 12 || min < 0 || min > 59) {
JOptionPane.showMessageDialog(frame, "Check Days (>=1), Hour (1-12), and Minute (0-59).");
return;
}
int hour24 = hour % 12;
if (ampm.equals("PM")) hour24 += 12;
String displayTime = String.format("%02d:%02d %s", hour, min, ampm);
for (int i = 0; i < days; i++) {
String currentDate = startDate.plusDays(i).toString();
Reminder r = new Reminder(name, currentDate, hour24, min, displayTime);
try (Connection conn = getConnection();
PreparedStatement ps = conn.prepareStatement(
"INSERT INTO reminders (med_name, med_date, hour24, minute, display_time) VALUES (?, ?, ?, ?, ?)",
Statement.RETURN_GENERATED_KEYS)) {
ps.setString(1, r.name);
ps.setString(2, r.date);
ps.setInt(3, r.hour24);
ps.setInt(4, r.minute);
ps.setString(5, r.displayTime);
ps.executeUpdate();
ResultSet keys = ps.getGeneratedKeys();
if (keys.next()) {
r.id = keys.getInt(1);
}
} catch (SQLException ex) {
ex.printStackTrace();
}
reminderList.add(r);
model.addRow(new Object[]{r.name, r.date, r.displayTime});
}
medName.setText("");
timeH.setText("");
timeM.setText("");
} catch (DateTimeParseException ex) {
JOptionPane.showMessageDialog(frame, "Invalid Date format. Use YYYY-MM-DD.");
} catch (NumberFormatException ex) {
JOptionPane.showMessageDialog(frame, "Days, Hour, and Minute must be valid numbers.");
}
}
});
// UPDATE BUTTON ACTION
btnUpdate.addActionListener(new ActionListener() {
@Override
public void actionPerformed(ActionEvent e) {
int i = table.getSelectedRow();
if (i < 0) {
JOptionPane.showMessageDialog(frame, "Please click a row in the table first to update.");
return;
}
try {
String name = medName.getText().trim();
LocalDate date = LocalDate.parse(txtDate.getText().trim());
int hour = Integer.parseInt(timeH.getText().trim());
int min = Integer.parseInt(timeM.getText().trim());
String ampm = amPmBox.getSelectedItem().toString();
if (name.isEmpty() || hour < 1 || hour > 12 || min < 0 || min > 59) {
JOptionPane.showMessageDialog(frame, "Check Medicine Name, Hour (1-12), and Minute (0-59).");
return;
}
int hour24 = hour % 12;
if (ampm.equals("PM")) hour24 += 12;
String formattedTime = String.format("%02d:%02d %s", hour, min, ampm);
Reminder updated = new Reminder(name, date.toString(), hour24, min, formattedTime);
updated.id = reminderList.get(i).id;
try (Connection conn = getConnection();
PreparedStatement ps = conn.prepareStatement(
"UPDATE reminders SET med_name=?, med_date=?, hour24=?, minute=?, display_time=? WHERE id=?")) {
ps.setString(1, updated.name);
ps.setString(2, updated.date);
ps.setInt(3, updated.hour24);
ps.setInt(4, updated.minute);
ps.setString(5, updated.displayTime);
ps.setInt(6, updated.id);
ps.executeUpdate();
} catch (SQLException ex) {
ex.printStackTrace();
}
reminderList.set(i, updated);
model.setValueAt(name, i, 0);
model.setValueAt(date.toString(), i, 1);
model.setValueAt(formattedTime, i, 2);
} catch (Exception ex) {
JOptionPane.showMessageDialog(frame, "Invalid input. Check Date (YYYY-MM-DD) and Time numbers.");
}
}
});
// DELETE BUTTON ACTION
btnDelete.addActionListener(new ActionListener() {
@Override
public void actionPerformed(ActionEvent e) {
int i = table.getSelectedRow();
if (i >= 0) {
Reminder target = reminderList.get(i);
try (Connection conn = getConnection()) {
int rowsDeleted = 0;
if (target.id > 0) {
try (PreparedStatement ps = conn.prepareStatement("DELETE FROM reminders WHERE id=?")) {
ps.setInt(1, target.id);
rowsDeleted = ps.executeUpdate();
}
}
// Fallback if id was 0: match by name, date, and display_time
if (rowsDeleted == 0) {
try (PreparedStatement ps = conn.prepareStatement(
"DELETE FROM reminders WHERE med_name=? AND med_date=? AND display_time=? LIMIT 1")) {
ps.setString(1, target.name);
ps.setString(2, target.date);
ps.setString(3, target.displayTime);
rowsDeleted = ps.executeUpdate();
}
}
System.out.println("Deleted from MySQL, rows affected: " + rowsDeleted);
} catch (SQLException ex) {
ex.printStackTrace();
}
reminderList.remove(i);
model.removeRow(i);
} else {
JOptionPane.showMessageDialog(frame, "Please click a row in the table first to delete.");
}
}
});
frame.setLayout(null);
frame.setSize(1100, 560);
frame.setLocationRelativeTo(null);
frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
frame.setVisible(true);
// Background Timer checking Date + Time every 3 seconds
Timer timer = new Timer();
timer.schedule(new TimerTask() {
@Override
public void run() {
checkAlarms();
}
}, 0, 3000);
}
static void checkAlarms() {
String today = LocalDate.now().toString();
LocalTime now = LocalTime.now();
for (Reminder r : reminderList) {
if (!r.triggered && r.date.equals(today)
&& r.hour24 == now.getHour() && r.minute == now.getMinute()) {
r.triggered = true;
playSound("alarm.wav");
SwingUtilities.invokeLater(() -> {
btnStopAlarm.setEnabled(true);
JOptionPane.showMessageDialog(frame,
"Time to take your medicine: " + r.name + " (" + r.displayTime + ")",
"CareChime Alarm",
JOptionPane.INFORMATION_MESSAGE);
});
}
}
}
static void playSound(String filePath) {
try {
stopSound();
File audioFile = new File(filePath);
if (!audioFile.exists()) {
audioFile = new File("C:\\Users\\acer\\Downloads\\MedReminder-master\\MedReminder-master\\alarm.wav");
}
if (audioFile.exists()) {
AudioInputStream audioStream = AudioSystem.getAudioInputStream(audioFile);
activeClip = AudioSystem.getClip();
activeClip.open(audioStream);
activeClip.loop(Clip.LOOP_CONTINUOUSLY);
activeClip.start();
isAlarmPlaying = true;
}
} catch (Exception e) {
e.printStackTrace();
}
}
static void stopSound() {
try {
if (activeClip != null && activeClip.isRunning()) {
activeClip.stop();
activeClip.close();
}
isAlarmPlaying = false;
if (btnStopAlarm != null) {
SwingUtilities.invokeLater(() -> btnStopAlarm.setEnabled(false));
}
} catch (Exception e) {
e.printStackTrace();
}
}
}