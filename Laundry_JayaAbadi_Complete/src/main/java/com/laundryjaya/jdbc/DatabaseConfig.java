package com.laundryjaya.jdbc;

import com.laundryjaya.exception.DatabaseConnectionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Component
public class DatabaseConfig {

    @Value("${db.url:jdbc:mysql://localhost:3306/db_laundry_jaya?useSSL=false&serverTimezone=Asia/Jakarta}")
    private String url;

    @Value("${db.username:root}")
    private String username;

    @Value("${db.password:}")
    private String password;

    public Connection getConnection() {
        try {
            return DriverManager.getConnection(url, username, password);
        } catch (SQLException e) {
            throw new DatabaseConnectionException("Gagal koneksi ke MySQL: " + e.getMessage());
        }
    }
}
