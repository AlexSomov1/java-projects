package ru.course;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.*;
import static ru.course.Database.connection;
import static ru.course.Ui.error;

final class DataGrid {
    static void fill(JTable grid, String sql) {
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            ResultSetMetaData meta = rs.getMetaData();
            String[] headers = new String[meta.getColumnCount()];
            for (int i = 0; i < headers.length; i++) headers[i] = meta.getColumnLabel(i + 1);
            DefaultTableModel model = new DefaultTableModel(headers, 0) {
                public boolean isCellEditable(int row, int col) { return false; }
            };
            while (rs.next()) {
                Object[] row = new Object[headers.length];
                for (int i = 0; i < row.length; i++) row[i] = rs.getObject(i + 1);
                model.addRow(row);
            }
            grid.setModel(model);
        } catch (SQLException e) { error(grid, e); }
    }

}
