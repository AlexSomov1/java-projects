package ru.course;

import javax.swing.*;

public class App {
    static boolean admin;
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Database.connect();
                Auth.createUsersIfNeeded(Database.connection);
                String user = Auth.login(Database.connection);
                if (user == null) {
                    Database.connection.close();
                    return;
                }
                admin = user.equals("admin");
                MainWindow.showMain();
            } catch (Exception e) {
                if (Database.connection != null) {
                    try {
                        Database.connection.close();
                    } catch (java.sql.SQLException closeError) {
                        e.addSuppressed(closeError);
                    }
                }
                Ui.error(null, e);
            }
        });
    }


}
