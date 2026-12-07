package ru.course;

import javax.swing.*;
import static ru.course.App.admin;
import static ru.course.Catalog.*;

final class MainWindow {
    static void showMain() {
        JFrame frame = new JFrame("Проекты — " + (admin ? "admin" : "viewer"));
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(1000, 650); frame.setLocationRelativeTo(null);
        JMenuBar bar = new JMenuBar();
        JMenu directories = new JMenu("СПРАВОЧНИКИ"), journals = new JMenu("ЖУРНАЛЫ"), reports = new JMenu("ОТЧЁТЫ");
        menu(directories, "Отделы", () -> TableWindow.table(frame, DEPARTMENTS));
        menu(directories, "Сотрудники", () -> TableWindow.table(frame, EMPLOYEES));
        menu(journals, "Проекты", () -> TableWindow.table(frame, PROJECTS));
        menu(journals, "Состав отделов", () -> TableWindow.table(frame, MEMBERS));
        menu(reports, "Проекты", () -> ReportWindow.report(frame, "Отчёт по проектам", PROJECT_REPORT));
        menu(reports, "Отделы", () -> ReportWindow.report(frame, "Отчёт по отделам", DEPARTMENT_REPORT));
        bar.add(directories); bar.add(journals); bar.add(reports); frame.setJMenuBar(bar);
        frame.add(new JLabel("Выберите раздел в меню", SwingConstants.CENTER));
        frame.setVisible(true);
    }
    private static void menu(JMenu group, String name, Runnable action) {
        JMenuItem item = new JMenuItem(name); item.addActionListener(e -> action.run()); group.add(item);
    }

}