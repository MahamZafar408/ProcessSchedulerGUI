import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

class Process {
    int pid, arrival, burst, remaining, completion, waiting, turnaround;
    Color color; 

    Process(int pid, int arrival, int burst) {
        this.pid = pid;
        this.arrival = arrival;
        this.burst = burst;
        this.remaining = burst;
        this.color = generateColor(pid); 
    }

    private Color generateColor(int pid) {
        
        float hue = (pid * 0.618f) % 1; 
        return Color.getHSBColor(hue, 0.8f, 0.9f);
    }
}

public class SchedulerSimulatorGUI extends JFrame {
    private JTextField pidField, arrivalField, burstField, quantumField;
    private JComboBox<String> algorithmCombo;
    private DefaultTableModel model;
    private JPanel ganttPanel;
    private java.util.List<Process> processes = new ArrayList<>();
    private java.util.List<String> timeline = new ArrayList<>();

    private final Color BACKGROUND = new Color(230, 240, 255);
    private final Color ACCENT = new Color(70, 130, 180);
    private final Color HEADER = new Color(112, 128, 144);
    private final Color TABLE_BG = Color.WHITE;

    public SchedulerSimulatorGUI() {
        setTitle("Process Scheduler Simulator");
        setSize(1000, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BACKGROUND);
        setLayout(new BorderLayout());

        JPanel inputPanel = new JPanel(new GridLayout(2, 6, 10, 10));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        inputPanel.setBackground(new Color(200, 220, 240));

        Font labelFont = new Font("Arial", Font.BOLD, 14);
        Font fieldFont = new Font("Arial", Font.PLAIN, 14);

        inputPanel.add(createHeaderLabel("PID", labelFont));
        inputPanel.add(createHeaderLabel("Arrival Time", labelFont));
        inputPanel.add(createHeaderLabel("Burst Time", labelFont));
        inputPanel.add(createHeaderLabel("Quantum (RR)", labelFont));
        inputPanel.add(createHeaderLabel("Algorithm", labelFont));
        inputPanel.add(createHeaderLabel("Action", labelFont));

        pidField = new JTextField(); pidField.setFont(fieldFont);
        arrivalField = new JTextField(); arrivalField.setFont(fieldFont);
        burstField = new JTextField(); burstField.setFont(fieldFont);
        quantumField = new JTextField(); quantumField.setFont(fieldFont);
        algorithmCombo = new JComboBox<>(new String[]{"Round Robin", "FCFS", "SRTF"});
        algorithmCombo.setFont(fieldFont);

        JButton addButton = new JButton("Add Process");
        styleButton(addButton, ACCENT);
        addButton.addActionListener(e -> addProcess());

        inputPanel.add(pidField);
        inputPanel.add(arrivalField);
        inputPanel.add(burstField);
        inputPanel.add(quantumField);
        inputPanel.add(algorithmCombo);
        inputPanel.add(addButton);

        add(inputPanel, BorderLayout.NORTH);

        model = new DefaultTableModel(new String[]{"PID", "Arrival", "Burst", "Completion", "Waiting", "Turnaround"}, 0);
        JTable table = new JTable(model);
        table.setFont(new Font("Serif", Font.PLAIN, 14));
        table.setRowHeight(24);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));
        table.getTableHeader().setBackground(HEADER);
        table.getTableHeader().setForeground(Color.WHITE);
        table.setBackground(TABLE_BG);

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(new Color(240, 248, 255));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        ganttPanel = new GanttChartPanel();
        ganttPanel.setBackground(Color.WHITE);

        JButton simulateButton = new JButton("Simulate");
        styleButton(simulateButton, new Color(34, 139, 34));
        simulateButton.addActionListener(e -> simulate());

        bottomPanel.add(simulateButton, BorderLayout.NORTH);
        bottomPanel.add(ganttPanel, BorderLayout.CENTER);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JLabel createHeaderLabel(String text, Font font) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setFont(font);
        label.setForeground(HEADER);
        return label;
    }

    private void styleButton(JButton button, Color bgColor) {
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
    }

    private void addProcess() {
        try {
            int pid = Integer.parseInt(pidField.getText());
            int arrival = Integer.parseInt(arrivalField.getText());
            int burst = Integer.parseInt(burstField.getText());
            processes.add(new Process(pid, arrival, burst));
            model.addRow(new Object[]{pid, arrival, burst, "-", "-", "-"});
            pidField.setText("");
            arrivalField.setText("");
            burstField.setText("");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void simulate() {
        if (processes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No processes added.");
            return;
        }

        String algo = (String) algorithmCombo.getSelectedItem();
        timeline.clear();
        
        for (Process p : processes) {
            p.remaining = p.burst;
            p.completion = 0;
            p.waiting = 0;
            p.turnaround = 0;
        }

        switch (algo) {
            case "Round Robin":
                roundRobin();
                break;
            case "FCFS":
                fcfs();
                break;
            case "SRTF":
                srtf();
                break;
        }

        updateResultsTable();
        ganttPanel.repaint();
    }

    private void roundRobin() {
        try {
            int quantum = Integer.parseInt(quantumField.getText());
            Queue<Process> queue = new LinkedList<>();
            processes.sort(Comparator.comparingInt(p -> p.arrival));
            int time = 0, i = 0;

            while (!queue.isEmpty() || i < processes.size()) {
                while (i < processes.size() && processes.get(i).arrival <= time)
                    queue.add(processes.get(i++));

                if (queue.isEmpty()) {
                    time = processes.get(i).arrival;
                    continue;
                }

                Process p = queue.poll();
                int execTime = Math.min(p.remaining, quantum);
                for (int t = 0; t < execTime; t++) timeline.add("P" + p.pid);
                time += execTime;
                p.remaining -= execTime;

                while (i < processes.size() && processes.get(i).arrival <= time)
                    queue.add(processes.get(i++));

                if (p.remaining > 0)
                    queue.add(p);
                else {
                    p.completion = time;
                    p.turnaround = p.completion - p.arrival;
                    p.waiting = p.turnaround - p.burst;
                }
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter a valid quantum for Round Robin.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void fcfs() {
        processes.sort(Comparator.comparingInt(p -> p.arrival));
        int time = 0;

        for (Process p : processes) {
            if (time < p.arrival)
                time = p.arrival;

            for (int t = 0; t < p.burst; t++)
                timeline.add("P" + p.pid);

            time += p.burst;
            p.completion = time;
            p.turnaround = p.completion - p.arrival;
            p.waiting = p.turnaround - p.burst;
        }
    }

    private void srtf() {
        processes.sort(Comparator.comparingInt(p -> p.arrival));
        PriorityQueue<Process> pq = new PriorityQueue<>(Comparator.comparingInt(p -> p.remaining));
        int time = 0, i = 0;

        while (i < processes.size() || !pq.isEmpty()) {
            while (i < processes.size() && processes.get(i).arrival <= time)
                pq.add(processes.get(i++));

            if (pq.isEmpty()) {
                time = processes.get(i).arrival;
                continue;
            }

            Process p = pq.poll();
            p.remaining--;
            timeline.add("P" + p.pid);
            time++;

            if (p.remaining > 0)
                pq.add(p);
            else {
                p.completion = time;
                p.turnaround = p.completion - p.arrival;
                p.waiting = p.turnaround - p.burst;
            }
        }
    }

    private void updateResultsTable() {
        for (int i = 0; i < processes.size(); i++) {
            Process p = processes.get(i);
            model.setValueAt(p.completion, i, 3);
            model.setValueAt(p.waiting, i, 4);
            model.setValueAt(p.turnaround, i, 5);
        }
    }

    private class GanttChartPanel extends JPanel {
        private final Map<String, Color> processColors = new HashMap<>();

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(800, 100);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (timeline.isEmpty()) return;

            int x = 50, y = 30;
            int barHeight = 30, barWidth = 25;

            g.setColor(Color.BLACK);
            for (int i = 0; i < timeline.size(); i++) {
                g.drawString(String.valueOf(i), x + (i * barWidth), y + barHeight + 15);
            }

            for (int i = 0; i < timeline.size(); i++) {
                String pid = timeline.get(i);
                Process p = processes.stream().filter(proc -> ("P" + proc.pid).equals(pid)).findFirst().orElse(null);
                
                if (p != null) {
                    g.setColor(p.color);
                    g.fillRect(x + (i * barWidth), y, barWidth, barHeight);
                    g.setColor(Color.BLACK);
                    g.drawRect(x + (i * barWidth), y, barWidth, barHeight);
                    g.drawString(pid, x + (i * barWidth) + 5, y + 20);
                }
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SchedulerSimulatorGUI().setVisible(true));
    }
}

