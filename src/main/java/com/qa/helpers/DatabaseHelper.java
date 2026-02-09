package com.qa.helpers;

import com.qa.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Database helper for executing queries and validations
 */
public class DatabaseHelper {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseHelper.class);
    private static final ConfigManager config = ConfigManager.getInstance();
    private Connection connection;

    public DatabaseHelper() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            logger.error("MySQL Driver not found", e);
        }
    }

    /**
     * Establish database connection
     */
    public void connect() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(
                    config.getDbUrl(),
                    config.getDbUsername(),
                    config.getDbPassword()
            );
            logger.info("Database connection established");
        }
    }

    /**
     * Close database connection
     */
    public void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Database connection closed");
            }
        } catch (SQLException e) {
            logger.error("Error closing database connection", e);
        }
    }

    /**
     * Execute SELECT query and return results as list of maps
     */
    public List<Map<String, Object>> executeQuery(String query) throws SQLException {
        List<Map<String, Object>> results = new ArrayList<>();
        
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(query)) {
            
            ResultSetMetaData metaData = resultSet.getMetaData();
            int columnCount = metaData.getColumnCount();
            
            while (resultSet.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    row.put(metaData.getColumnName(i), resultSet.getObject(i));
                }
                results.add(row);
            }
        }
        
        logger.info("Query executed successfully. Results: {}", results.size());
        return results;
    }

    /**
     * Execute UPDATE, INSERT, or DELETE query
     */
    public int executeUpdate(String query) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            int rowsAffected = statement.executeUpdate(query);
            logger.info("Update executed. Rows affected: {}", rowsAffected);
            return rowsAffected;
        }
    }

    /**
     * Check if record exists in database
     */
    public boolean recordExists(String tableName, String condition) throws SQLException {
        String query = String.format("SELECT COUNT(*) as count FROM %s WHERE %s", tableName, condition);
        List<Map<String, Object>> results = executeQuery(query);
        
        if (!results.isEmpty()) {
            long count = (Long) results.get(0).get("count");
            return count > 0;
        }
        return false;
    }

    /**
     * Get single record from database
     */
    public Map<String, Object> getRecord(String tableName, String condition) throws SQLException {
        String query = String.format("SELECT * FROM %s WHERE %s LIMIT 1", tableName, condition);
        List<Map<String, Object>> results = executeQuery(query);
        
        return results.isEmpty() ? null : results.get(0);
    }

    /**
     * Clean up test data from database
     */
    public void cleanupTestData(String tableName, String condition) throws SQLException {
        String query = String.format("DELETE FROM %s WHERE %s", tableName, condition);
        executeUpdate(query);
        logger.info("Test data cleaned up from table: {}", tableName);
    }
}
