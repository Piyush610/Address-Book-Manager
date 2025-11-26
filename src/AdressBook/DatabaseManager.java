package AdressBook;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Database Manager Class
 * Handles all database operations for the Address Book System
 */
public class DatabaseManager {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/addressbook_db";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "";
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    
    private Connection connection;
    private static DatabaseManager instance;
    
    // Singleton pattern
    private DatabaseManager() {
        try {
            Class.forName(DRIVER);
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            System.out.println("Database connected successfully!");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL Driver not found: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
        }
    }
    
    public static DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }
    
    // Create tables if they don't exist
    public void initializeDatabase() {
        String createContactsTable = """
            CREATE TABLE IF NOT EXISTS contacts (
                id INT AUTO_INCREMENT PRIMARY KEY,
                name VARCHAR(100) NOT NULL,
                phone VARCHAR(20) NOT NULL,
                email VARCHAR(100) NOT NULL UNIQUE,
                address TEXT,
                notes TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
            )
        """;
        
        String createUsersTable = """
            CREATE TABLE IF NOT EXISTS users (
                id INT AUTO_INCREMENT PRIMARY KEY,
                username VARCHAR(50) NOT NULL UNIQUE,
                password VARCHAR(100) NOT NULL,
                email VARCHAR(100) NOT NULL UNIQUE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        """;
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createContactsTable);
            stmt.execute(createUsersTable);
            
            // Insert default admin user if not exists
            String insertAdmin = """
                INSERT IGNORE INTO users (username, password, email) 
                VALUES ('admin', 'admin123', 'admin@addressbook.com')
            """;
            stmt.execute(insertAdmin);
            
            System.out.println("Database initialized successfully!");
        } catch (SQLException e) {
            System.err.println("Database initialization failed: " + e.getMessage());
        }
    }
    
    // Insert sample data for testing
    public void insertSampleData() {
        String checkQuery = "SELECT COUNT(*) FROM contacts";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(checkQuery)) {
            
            if (rs.next() && rs.getInt(1) == 0) {
                // Only insert if table is empty
                String[] sampleData = {
                    "('John Smith', '1234567890', 'john.smith@email.com', '123 Main St, New York, NY 10001', 'Software Engineer at Tech Corp')",
                    "('Sarah Johnson', '2345678901', 'sarah.johnson@email.com', '456 Oak Ave, Los Angeles, CA 90210', 'Marketing Manager')",
                    "('Michael Brown', '3456789012', 'michael.brown@email.com', '789 Pine Rd, Chicago, IL 60601', 'Data Analyst')",
                    "('Emily Davis', '4567890123', 'emily.davis@email.com', '321 Elm St, Houston, TX 77001', 'UX Designer')",
                    "('David Wilson', '5678901234', 'david.wilson@email.com', '654 Maple Dr, Phoenix, AZ 85001', 'Project Manager')",
                    "('Lisa Anderson', '6789012345', 'lisa.anderson@email.com', '987 Cedar Ln, Philadelphia, PA 19101', 'Financial Advisor')",
                    "('Robert Taylor', '7890123456', 'robert.taylor@email.com', '147 Birch Blvd, San Antonio, TX 78201', 'Sales Representative')",
                    "('Jennifer Martinez', '8901234567', 'jennifer.martinez@email.com', '258 Spruce Way, San Diego, CA 92101', 'HR Specialist')"
                };
                
                String insertQuery = "INSERT INTO contacts (name, phone, email, address, notes) VALUES ";
                for (int i = 0; i < sampleData.length; i++) {
                    stmt.execute(insertQuery + sampleData[i]);
                }
                
                System.out.println("Sample data inserted successfully!");
            }
        } catch (SQLException e) {
            System.err.println("Failed to insert sample data: " + e.getMessage());
        }
    }
    
    // User Authentication
    public boolean authenticateUser(String username, String password) {
        String query = "SELECT id FROM users WHERE username = ? AND password = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            System.err.println("Authentication failed: " + e.getMessage());
            return false;
        }
    }
    
    // Contact Operations
    public boolean insertContact(Contact contact) {
        String query = """
            INSERT INTO contacts (name, phone, email, address, notes) 
            VALUES (?, ?, ?, ?, ?)
        """;
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, contact.getName());
            pstmt.setString(2, contact.getPhone());
            pstmt.setString(3, contact.getEmail());
            pstmt.setString(4, contact.getAddress());
            pstmt.setString(5, contact.getNotes());
            
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Insert contact failed: " + e.getMessage());
            return false;
        }
    }
    
    public List<Contact> getAllContacts() {
        List<Contact> contacts = new ArrayList<>();
        String query = "SELECT * FROM contacts ORDER BY name";
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                Contact contact = new Contact();
                contact.setId(rs.getInt("id"));
                contact.setName(rs.getString("name"));
                contact.setPhone(rs.getString("phone"));
                contact.setEmail(rs.getString("email"));
                contact.setAddress(rs.getString("address"));
                contact.setNotes(rs.getString("notes"));
                
                Timestamp createdAt = rs.getTimestamp("created_at");
                Timestamp updatedAt = rs.getTimestamp("updated_at");
                if (createdAt != null) contact.setCreatedAt(createdAt.toLocalDateTime());
                if (updatedAt != null) contact.setUpdatedAt(updatedAt.toLocalDateTime());
                
                contacts.add(contact);
            }
        } catch (SQLException e) {
            System.err.println("Get all contacts failed: " + e.getMessage());
        }
        return contacts;
    }
    
    public List<Contact> searchContacts(String searchTerm) {
        List<Contact> contacts = new ArrayList<>();
        String query = """
            SELECT * FROM contacts 
            WHERE name LIKE ? OR phone LIKE ? OR email LIKE ? OR address LIKE ?
            ORDER BY name
        """;
        
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            String searchPattern = "%" + searchTerm + "%";
            pstmt.setString(1, searchPattern);
            pstmt.setString(2, searchPattern);
            pstmt.setString(3, searchPattern);
            pstmt.setString(4, searchPattern);
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Contact contact = new Contact();
                contact.setId(rs.getInt("id"));
                contact.setName(rs.getString("name"));
                contact.setPhone(rs.getString("phone"));
                contact.setEmail(rs.getString("email"));
                contact.setAddress(rs.getString("address"));
                contact.setNotes(rs.getString("notes"));
                
                Timestamp createdAt = rs.getTimestamp("created_at");
                Timestamp updatedAt = rs.getTimestamp("updated_at");
                if (createdAt != null) contact.setCreatedAt(createdAt.toLocalDateTime());
                if (updatedAt != null) contact.setUpdatedAt(updatedAt.toLocalDateTime());
                
                contacts.add(contact);
            }
        } catch (SQLException e) {
            System.err.println("Search contacts failed: " + e.getMessage());
        }
        return contacts;
    }
    
    public boolean updateContact(Contact contact) {
        String query = """
            UPDATE contacts 
            SET name = ?, phone = ?, email = ?, address = ?, notes = ?, updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
        """;
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, contact.getName());
            pstmt.setString(2, contact.getPhone());
            pstmt.setString(3, contact.getEmail());
            pstmt.setString(4, contact.getAddress());
            pstmt.setString(5, contact.getNotes());
            pstmt.setInt(6, contact.getId());
            
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Update contact failed: " + e.getMessage());
            return false;
        }
    }
    
    public boolean deleteContact(int contactId) {
        String query = "DELETE FROM contacts WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setInt(1, contactId);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Delete contact failed: " + e.getMessage());
            return false;
        }
    }
    
    // Get contact by ID
    public Contact getContactById(int id) {
        String query = "SELECT * FROM contacts WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                Contact contact = new Contact();
                contact.setId(rs.getInt("id"));
                contact.setName(rs.getString("name"));
                contact.setPhone(rs.getString("phone"));
                contact.setEmail(rs.getString("email"));
                contact.setAddress(rs.getString("address"));
                contact.setNotes(rs.getString("notes"));
                
                Timestamp createdAt = rs.getTimestamp("created_at");
                Timestamp updatedAt = rs.getTimestamp("updated_at");
                if (createdAt != null) contact.setCreatedAt(createdAt.toLocalDateTime());
                if (updatedAt != null) contact.setUpdatedAt(updatedAt.toLocalDateTime());
                
                return contact;
            }
        } catch (SQLException e) {
            System.err.println("Get contact by ID failed: " + e.getMessage());
        }
        return null;
    }
    
    // Backup database
    public boolean backupDatabase(String backupPath) {
        try {
            String command = String.format(
                "mysqldump -u%s -p%s addressbook_db > %s", 
                DB_USER, DB_PASSWORD, backupPath
            );
            Process process = Runtime.getRuntime().exec(command);
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            System.err.println("Database backup failed: " + e.getMessage());
            return false;
        }
    }
    
    // Get connection for other operations
    public Connection getConnection() {
        return connection;
    }
    
    // Close connection
    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("Database connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }
}