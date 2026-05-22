package com.auction.dao;

import com.auction.database.DatabaseManager;
import com.auction.model.user.Admin;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng users – thay thế UserStorage (JSON) và RegisterController.userList.
 */
public class UserDAO {

    // ──────────────────────────── CREATE ────────────────────────────
    public boolean insert(User user) {
        String sql = """
            INSERT INTO users (id, username, password, email, full_name, role,
                               is_active, balance, total_revenue, total_items)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, user.getId());
            ps.setString(2, user.getUsername());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getFullName());
            ps.setString(6, user.getRole().name());
            ps.setBoolean(7, user.isActive());

            double balance      = (user instanceof Bidder b)  ? b.getBalance()        : 0;
            double totalRevenue = (user instanceof Seller s)  ? s.getTotalRevenue()   : 0;
            int    totalItems   = (user instanceof Seller s2) ? s2.getTotalItemListed(): 0;

            ps.setDouble(8,  balance);
            ps.setDouble(9,  totalRevenue);
            ps.setInt(10,    totalItems);

            ps.executeUpdate();
            System.out.println("✅ Đã thêm user: " + user.getEmail());
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("⚠️ Email đã tồn tại: " + user.getEmail());
            return false;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ──────────────────────────── READ ────────────────────────────
    public User findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public User findById(String id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    /** Kiểm tra login: email + password đúng và isActive = true */
    public User login(String email, String password) {
        String sql = "SELECT * FROM users WHERE email = ? AND password = ? AND is_active = 1";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    /** Kiểm tra email tồn tại (dùng cho Register) */
    public boolean emailExists(String email) {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // ──────────────────────────── UPDATE ────────────────────────────
    public boolean updateStatus(String userId, boolean isActive) {
        String sql = "UPDATE users SET is_active = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, isActive);
            ps.setString(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean updateBalance(String userId, double newBalance) {
        String sql = "UPDATE users SET balance = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, newBalance);
            ps.setString(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean updateRevenue(String userId, double newRevenue, int newItems) {
        String sql = "UPDATE users SET total_revenue = ?, total_items = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, newRevenue);
            ps.setInt(2, newItems);
            ps.setString(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────────────────────── DELETE ────────────────────────────
    public boolean delete(String userId) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────────────────────── MAP ROW ────────────────────────────
    private User mapRow(ResultSet rs) throws SQLException {
        String id          = rs.getString("id");
        String username    = rs.getString("username");
        String password    = rs.getString("password");
        String email       = rs.getString("email");
        String fullName    = rs.getString("full_name");
        String roleStr     = rs.getString("role");
        boolean isActive   = rs.getBoolean("is_active");
        double balance     = rs.getDouble("balance");
        double revenue     = rs.getDouble("total_revenue");
        int    items       = rs.getInt("total_items");

        User user = switch (roleStr) {
            case "ADMIN"  -> new Admin(username, password, email, fullName);
            case "SELLER" -> new Seller(username, password, email, fullName);
            default       -> new Bidder(username, password, email, fullName, balance);
        };

        // Restore ID từ DB (ghi đè UUID mới sinh trong constructor)
        user.setId(id);
        user.setActive(isActive);

        if (user instanceof Seller s) {
            s.setTotalRevenue(revenue);
            s.setTotalItemListed(items);
        }

        return user;
    }
}
