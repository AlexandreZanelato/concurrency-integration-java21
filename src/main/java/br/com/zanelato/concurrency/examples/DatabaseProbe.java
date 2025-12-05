package br.com.zanelato.concurrency.examples;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseProbe {

    public static void init(DataSource dataSource) throws SQLException {
        try (
                Connection conn = dataSource.getConnection();
                Statement statement = conn.createStatement()

        ) {
            statement.execute(
                    "CREATE TABLE IF NOT EXISTS probe(id BIGINT PRIMARY KEY, payload VARCHAR(100))"
            );
        }
    }

    public static void insert(DataSource dataSource, long id, String payload) throws SQLException {
        try (
                var conn = dataSource.getConnection();
                PreparedStatement ps = conn.prepareStatement("MERGE INTO probe(id,payload) KEY(id) VALUES (?,?)")
        ) {
            ps.setLong(1, id);
            ps.setString(2, payload);
            ps.executeUpdate();
        }
    }

}
