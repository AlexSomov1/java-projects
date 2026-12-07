package ru.course;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.util.Properties;

final class Database {
    static Connection connection;

    static void connect() throws IOException, SQLException {
        Properties config = new Properties();
        try (InputStream input = Files.newInputStream(Path.of("db.properties"))) {
            config.load(input);
        }
        connection = DriverManager.getConnection(config.getProperty("url"),
            config.getProperty("user"), config.getProperty("password", ""));
    }
}
