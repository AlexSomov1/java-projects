package ru.course;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import static ru.course.DataGrid.fill;
import static ru.course.Ui.error;

final class ReportWindow {
    static void report(JFrame owner, String title, String sql) {
        JDialog dialog = new JDialog(owner, title, false); dialog.setSize(900, 520); dialog.setLocationRelativeTo(owner);
        JTable grid = new JTable();
        JButton reload = new JButton("Обновить"), export = new JButton("Сохранить TXT"), close = new JButton("Закрыть");
        reload.addActionListener(e -> fill(grid, sql));
        export.addActionListener(e -> export(dialog, grid));
        close.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(); buttons.add(reload); buttons.add(export); buttons.add(close);
        dialog.add(new JScrollPane(grid)); dialog.add(buttons, BorderLayout.SOUTH);
        fill(grid, sql); dialog.setVisible(true);
    }
    private static void export(Component parent, JTable grid) {
        JFileChooser chooser = new JFileChooser(); chooser.setSelectedFile(new File("report.txt"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        StringBuilder out = new StringBuilder();
        for (int c = 0; c < grid.getColumnCount(); c++) out.append(c == 0 ? "" : "\t").append(grid.getColumnName(c));
        out.append('\n');
        for (int r = 0; r < grid.getRowCount(); r++) {
            for (int c = 0; c < grid.getColumnCount(); c++) {
                Object cell = grid.getValueAt(r, c);
                out.append(c == 0 ? "" : "\t").append(cell == null ? "" : cell.toString().replace('\t', ' '));
            }
            out.append('\n');
        }
        try {
            Files.writeString(chooser.getSelectedFile().toPath(), out, StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(parent, "Отчёт сохранён.");
        } catch (IOException e) { error(parent, e); }
    }

}