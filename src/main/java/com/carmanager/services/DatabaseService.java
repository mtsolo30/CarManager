package com.carmanager.services;

import com.carmanager.models.Car;
import com.carmanager.models.Owner;

import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DatabaseService {

    private static final String DB_URL = PathService.getDbUrl();

    public static void initialize() {
        try (Connection conn = DriverManager.getConnection(DB_URL);
                Statement stmt = conn.createStatement()) {

            // Enable WAL mode for reliability
            stmt.execute("PRAGMA journal_mode=WAL;");

            // Create Cars table
            String sql = "CREATE TABLE IF NOT EXISTS cars (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "serial_number TEXT UNIQUE NOT NULL," +
                    "make TEXT NOT NULL," +
                    "seller_name TEXT NOT NULL," +
                    "entry_date TEXT NOT NULL," +
                    "customer_name TEXT," +
                    "customer_id_pdf_path TEXT," +
                    "sale_date TEXT," +
                    "is_agency INTEGER DEFAULT 0," + // 0: No, 1: Yes
                    "agency_status TEXT," +
                    "pdf_path TEXT" +
                    ")";
            stmt.execute(sql);

            // Create Owners table for tracking ownership transfers
            String ownersSql = "CREATE TABLE IF NOT EXISTS owners (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "car_id INTEGER NOT NULL," +
                    "owner_name TEXT NOT NULL," +
                    "id_pdf_path TEXT," +
                    "transfer_date TEXT NOT NULL," +
                    "owner_order INTEGER NOT NULL," +
                    "FOREIGN KEY(car_id) REFERENCES cars(id) ON DELETE CASCADE" +
                    ")";
            stmt.execute(ownersSql);

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Failed to initialize database: " + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    // Add Car
    public static boolean addCar(Car car) {
        String sql = "INSERT INTO cars(serial_number, make, seller_name, entry_date, pdf_path) VALUES(?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, car.getSerialNumber());
            pstmt.setString(2, car.getMake());
            pstmt.setString(3, car.getSellerName());
            pstmt.setString(4, car.getEntryDate().toString());
            pstmt.setString(5, car.getPdfPath());

            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Error adding car: " + e.getMessage());
            return false;
        }
    }

    // Update Car (Sale)
    public static boolean sellCar(Car car) {
        String sql = "UPDATE cars SET customer_name = ?, customer_id_pdf_path = ?, sale_date = ?, is_agency = ?, agency_status = ?, pdf_path = ? WHERE serial_number = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, car.getCustomerName());
            pstmt.setString(2, car.getCustomerIdPdfPath());
            pstmt.setString(3, car.getSaleDate() != null ? car.getSaleDate().toString() : null);
            pstmt.setInt(4, car.isAgency() ? 1 : 0);
            pstmt.setString(5, car.getAgencyStatus());
            pstmt.setString(6, car.getPdfPath()); // Update PDF path as it might be re-merged
            pstmt.setString(7, car.getSerialNumber());

            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Error selling car: " + e.getMessage());
            return false;
        }
    }

    // Search/Get Cars
    public static List<Car> searchCars(String query) {
        List<Car> cars = new ArrayList<>();
        String sql = "SELECT * FROM cars WHERE serial_number LIKE ? OR customer_name LIKE ? OR make LIKE ? OR seller_name LIKE ?";

        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String searchPattern = "%" + query + "%";
            pstmt.setString(1, searchPattern);
            pstmt.setString(2, searchPattern);
            pstmt.setString(3, searchPattern);
            pstmt.setString(4, searchPattern);

            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Car car = new Car();
                car.setId(rs.getInt("id"));
                car.setSerialNumber(rs.getString("serial_number"));
                car.setMake(rs.getString("make"));
                car.setSellerName(rs.getString("seller_name"));
                car.setEntryDate(LocalDate.parse(rs.getString("entry_date")));

                String sDate = rs.getString("sale_date");
                if (sDate != null)
                    car.setSaleDate(LocalDate.parse(sDate));

                car.setCustomerName(rs.getString("customer_name"));
                car.setCustomerIdPdfPath(rs.getString("customer_id_pdf_path"));
                car.setAgency(rs.getInt("is_agency") == 1);
                car.setAgencyStatus(rs.getString("agency_status"));
                car.setPdfPath(rs.getString("pdf_path"));

                cars.add(car);
            }
        } catch (SQLException e) {
            System.err.println("Error searching cars: " + e.getMessage());
        }
        return cars;
    }

    // Auto-complete suggestions
    public static List<String> getSuggestions(String colName, String query) {
        List<String> suggestions = new ArrayList<>();
        // Validate colName to prevent injection (basic check)
        if (!colName.matches("make|seller_name|customer_name"))
            return suggestions;

        String sql = "SELECT DISTINCT " + colName + " FROM cars WHERE " + colName + " LIKE ? LIMIT 10";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + query + "%");
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                suggestions.add(rs.getString(1));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return suggestions;
    }

    // Update Car Info (Edit Mode)
    public static boolean updateCarInfo(Car car) {
        // We use ID because Serial Number might be what we are editing
        String sql = "UPDATE cars SET serial_number = ?, make = ?, seller_name = ?, entry_date = ?, pdf_path = ? WHERE id = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, car.getSerialNumber());
            pstmt.setString(2, car.getMake());
            pstmt.setString(3, car.getSellerName());
            pstmt.setString(4, car.getEntryDate().toString());
            pstmt.setString(5, car.getPdfPath());
            pstmt.setInt(6, car.getId());

            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Error updating car info: " + e.getMessage());
            return false;
        }
    }

    // Delete Car
    public static boolean deleteCar(Car car) {
        String sql = "DELETE FROM cars WHERE id = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, car.getId());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Error deleting car: " + e.getMessage());
            return false;
        }
    }

    // Cancel Sale
    public static boolean cancelSale(Car car) {
        // First delete owner history
        deleteAllOwners(car.getId());

        String sql = "UPDATE cars SET customer_name = NULL, customer_id_pdf_path = NULL, sale_date = NULL, is_agency = 0, agency_status = NULL WHERE id = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, car.getId());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Error cancelling sale: " + e.getMessage());
            return false;
        }
    }

    // ===== OWNERSHIP TRANSFER METHODS =====

    // Add owner to chain
    public static boolean addOwner(int carId, String ownerName, String idPdfPath, LocalDate transferDate, int order) {
        String sql = "INSERT INTO owners(car_id, owner_name, id_pdf_path, transfer_date, owner_order) VALUES(?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, carId);
            pstmt.setString(2, ownerName);
            pstmt.setString(3, idPdfPath);
            pstmt.setString(4, transferDate.toString());
            pstmt.setInt(5, order);

            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Error adding owner: " + e.getMessage());
            return false;
        }
    }

    // Get all owners for a car (ordered by owner_order)
    public static List<Owner> getOwners(int carId) {
        List<Owner> owners = new ArrayList<>();
        String sql = "SELECT * FROM owners WHERE car_id = ? ORDER BY owner_order ASC";

        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, carId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Owner owner = new Owner();
                owner.setId(rs.getInt("id"));
                owner.setCarId(rs.getInt("car_id"));
                owner.setOwnerName(rs.getString("owner_name"));
                owner.setIdPdfPath(rs.getString("id_pdf_path"));
                owner.setTransferDate(LocalDate.parse(rs.getString("transfer_date")));
                owner.setOwnerOrder(rs.getInt("owner_order"));
                owners.add(owner);
            }
        } catch (SQLException e) {
            System.err.println("Error getting owners: " + e.getMessage());
        }
        return owners;
    }

    // Get owner chain as display string
    public static String getOwnerChain(int carId) {
        List<Owner> owners = getOwners(carId);
        if (owners.isEmpty())
            return "";

        StringBuilder chain = new StringBuilder();
        for (int i = 0; i < owners.size(); i++) {
            chain.append(owners.get(i).getOwnerName());
            if (i < owners.size() - 1) {
                chain.append(" -> ");
            }
        }
        return chain.toString();
    }

    // Delete all owners for a car (when cancelling sale entirely)
    public static boolean deleteAllOwners(int carId) {
        String sql = "DELETE FROM owners WHERE car_id = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, carId);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Error deleting owners: " + e.getMessage());
            return false;
        }
    }

    // Get count of owners for a car
    public static int getOwnerCount(int carId) {
        String sql = "SELECT COUNT(*) FROM owners WHERE car_id = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, carId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("Error counting owners: " + e.getMessage());
        }
        return 0;
    }
}
