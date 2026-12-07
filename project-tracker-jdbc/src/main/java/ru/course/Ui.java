package ru.course;

import javax.swing.*;
import java.awt.*;

final class Ui {
    static void error(Component parent, Exception e) {
        JOptionPane.showMessageDialog(parent, e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
    }
}