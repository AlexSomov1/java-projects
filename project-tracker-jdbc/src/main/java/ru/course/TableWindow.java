package ru.course;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import static ru.course.Database.connection;
import static ru.course.App.admin;
import static ru.course.Catalog.*;
import static ru.course.DataGrid.fill;
import static ru.course.Ui.error;

final class TableWindow {
    static void table(JFrame owner, Page page) {
        JDialog dialog = new JDialog(owner, page.title(), false);
        dialog.setSize(900, 520); dialog.setLocationRelativeTo(owner);
        JTable grid = new JTable(); grid.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        grid.setAutoCreateRowSorter(true);
        Runnable refresh = () -> fill(grid, page.query());
        JButton open = new JButton("Открыть запись");
        open.addActionListener(e -> {
            int row = grid.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(dialog, "Выберите строку."); return; }
            edit(dialog, page, ((Number) grid.getValueAt(row, 0)).intValue(), refresh);
        });
        JButton add = new JButton("Новая запись"); add.setEnabled(admin);
        add.addActionListener(e -> edit(dialog, page, null, refresh));
        JButton reload = new JButton("Обновить"); reload.addActionListener(e -> refresh.run());
        JButton close = new JButton("Закрыть"); close.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel();
        buttons.add(open); buttons.add(add); buttons.add(reload); buttons.add(close);
        dialog.add(new JScrollPane(grid)); dialog.add(buttons, BorderLayout.SOUTH);
        refresh.run(); dialog.setVisible(true);
    }

    private static JComboBox<Choice> choices(String sql, boolean optional) throws SQLException {
        JComboBox<Choice> box = new JComboBox<>();
        if (optional) box.addItem(new Choice(0, "— не выбран —"));
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) box.addItem(new Choice(rs.getInt(1), rs.getString(2)));
        }
        return box;
    }
    private static void edit(JDialog owner, Page page, Integer id, Runnable refresh) {
        JDialog dialog = new JDialog(owner, page.title() + (id == null ? " — новая запись" : " — ID " + id), true);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        Map<Field, JComponent> inputs = new LinkedHashMap<>();
        try {
            for (Field field : page.fields()) {
                JComponent input = switch (field.type()) {
                    case "department" -> choices("SELECT id, name FROM departments ORDER BY name", !field.required());
                    case "employee" -> choices("SELECT id, last_name || ' ' || first_name FROM employees ORDER BY last_name", false);
                    default -> new JTextField(22);
                };
                input.setEnabled(admin);
                inputs.put(field, input);
                form.add(new JLabel(field.label() + (field.required() ? " *" : ""))); form.add(input);
            }
            if (id != null) {
                try (PreparedStatement st = connection.prepareStatement("SELECT * FROM " + page.table() + " WHERE id=?")) {
                    st.setInt(1, id);
                    try (ResultSet rs = st.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Запись не найдена: " + id);
                        for (var entry : inputs.entrySet()) {
                            Object value = rs.getObject(entry.getKey().name());
                            if (entry.getValue() instanceof JTextField text) text.setText(value == null ? "" : value.toString());
                            else if (entry.getValue() instanceof JComboBox<?> box) {
                                int wanted = value == null ? 0 : ((Number) value).intValue();
                                for (int i = 0; i < box.getItemCount(); i++)
                                    if (((Choice) box.getItemAt(i)).id() == wanted) box.setSelectedIndex(i);
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) { error(owner, e); return; }
        JButton add = new JButton("ДОБАВИТЬ"), update = new JButton("ИЗМЕНИТЬ"),
                delete = new JButton("УДАЛИТЬ"), close = new JButton("ЗАКРЫТЬ");
        add.setEnabled(admin && id == null); update.setEnabled(admin && id != null); delete.setEnabled(admin && id != null);
        add.addActionListener(e -> save(dialog, page, null, inputs, refresh, false));
        update.addActionListener(e -> save(dialog, page, id, inputs, refresh, false));
        delete.addActionListener(e -> save(dialog, page, id, inputs, refresh, true));
        close.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(); buttons.add(add); buttons.add(update); buttons.add(delete); buttons.add(close);
        dialog.add(form); dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack(); dialog.setMinimumSize(new Dimension(460, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner); dialog.setVisible(true);
    }
    private static Object value(Field field, JComponent input) {
        if (input instanceof JComboBox<?> box) {
            Choice chosen = (Choice) box.getSelectedItem();
            if (chosen == null || chosen.id() == 0) {
                if (field.required()) throw new IllegalArgumentException("Выберите " + field.label());
                return null;
            }
            return chosen.id();
        }
        String text = ((JTextField) input).getText().trim();
        if (text.isEmpty()) {
            if (field.required()) throw new IllegalArgumentException("Заполните " + field.label());
            return null;
        }
        return switch (field.type()) {
            case "money" -> new BigDecimal(text.replace(',', '.'));
            case "date" -> java.sql.Date.valueOf(LocalDate.parse(text));
            default -> text;
        };
    }
    private static void save(JDialog dialog, Page page, Integer id, Map<Field, JComponent> inputs,
                             Runnable refresh, boolean remove) {
        if (!admin) return;
        try {
            if (remove) {
                if (JOptionPane.showConfirmDialog(dialog, "Удалить запись ID " + id + "?", "Подтверждение",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                try (PreparedStatement st = connection.prepareStatement("DELETE FROM " + page.table() + " WHERE id=?")) {
                    st.setInt(1, id); st.executeUpdate();
                }
            } else {
                List<Field> fields = new ArrayList<>(inputs.keySet());
                List<Object> values = new ArrayList<>();
                for (Field field : fields) values.add(value(field, inputs.get(field)));
                StringBuilder sql = new StringBuilder(id == null ? "INSERT INTO " : "UPDATE ").append(page.table());
                if (id == null) {
                    sql.append(" (");
                    for (int i = 0; i < fields.size(); i++) sql.append(i == 0 ? "" : ", ").append(fields.get(i).name());
                    sql.append(") VALUES (");
                    for (int i = 0; i < fields.size(); i++) sql.append(i == 0 ? "?" : ", ?");
                    sql.append(")");
                } else {
                    sql.append(" SET ");
                    for (int i = 0; i < fields.size(); i++) sql.append(i == 0 ? "" : ", ")
                        .append(fields.get(i).name()).append("=?");
                    sql.append(" WHERE id=?");
                }
                try (PreparedStatement st = connection.prepareStatement(sql.toString())) {
                    for (int i = 0; i < values.size(); i++) st.setObject(i + 1, values.get(i));
                    if (id != null) st.setInt(values.size() + 1, id);
                    if (st.executeUpdate() == 0) throw new SQLException("Запись не найдена: " + id);
                }
            }
            if (!remove && id != null) JOptionPane.showMessageDialog(dialog, "Изменения сохранены.");
            refresh.run(); dialog.dispose();
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(dialog, "Введите дату в формате ГГГГ-ММ-ДД.");
        } catch (SQLException | IllegalArgumentException e) { error(dialog, e); }
    }

}
