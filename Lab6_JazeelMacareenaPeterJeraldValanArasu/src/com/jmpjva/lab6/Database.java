package com.jmpjva.lab6;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * @author jazeel
 * @since 2026-12-13
 * What this code does:
 * Establishes a connection to the lotto_db MySQL database and saves each completed draw into the lotto_results table.
 */

public class Database {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/lotto_db";
    private static final String USER = "root";
    private static final String PASS = "2629";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, USER, PASS);
    }

    public static int saveDraw(int min, int max, int quantity, String numbers) throws SQLException {
        String sql = "INSERT INTO lotto_results "
                + "(minimum_number, maximum_number, quantity, generated_numbers) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, min);
            ps.setInt(2, max);
            ps.setInt(3, quantity);
            ps.setString(4, numbers);

            int rows = ps.executeUpdate();
            if (rows != 1) {
                throw new SQLException("The draw was not saved.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            return -1;
        }
    }
}
