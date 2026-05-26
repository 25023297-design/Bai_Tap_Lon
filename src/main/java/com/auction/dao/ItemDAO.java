package com.auction.dao;

import com.auction.database.DatabaseManager;
import com.auction.model.item.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng items – thay thế AuctionDataStorage (.dat).
 */
public class ItemDAO {

    // ──────────────────────────── CREATE ────────────────────────────
    public boolean insert(Item item) {
        String sql = """
            INSERT INTO items (id, name, description, starting_price, current_price,
                seller_id, status, category, image_data,
                artist, year_created, medium, certified,
                brand, warranty_months, condition_type,
                vehicle_type, vehicle_brand, vehicle_year, mileage)
            VALUES (?,?,?,?,?,?,?,?,?,  ?,?,?,?,  ?,?,?,  ?,?,?,?)
            """;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, item.getId());
            ps.setString(2, item.getName());
            ps.setString(3, item.getDescription());
            ps.setDouble(4, item.getStartingPrice());
            ps.setDouble(5, item.getCurrentPrice());
            ps.setString(6, item.getSellerID());
            ps.setString(7, item.getStatus().name());
            // image_data: lưu byte[] trực tiếp, null nếu không có ảnh
            byte[] imgData = item.getImageData();
            if (imgData != null) ps.setBytes(9, imgData);
            else                 ps.setNull(9, Types.BLOB);

            // Mặc định null
            ps.setNull(10, Types.VARCHAR); ps.setNull(11, Types.INTEGER);
            ps.setNull(12, Types.VARCHAR); ps.setNull(13, Types.BOOLEAN);
            ps.setNull(14, Types.VARCHAR); ps.setNull(15, Types.INTEGER);
            ps.setNull(16, Types.VARCHAR); ps.setNull(17, Types.VARCHAR);
            ps.setNull(18, Types.VARCHAR); ps.setNull(19, Types.INTEGER);
            ps.setNull(20, Types.INTEGER);

            if (item instanceof Art a) {
                ps.setString(8, "ART");
                ps.setString(10, a.getArtist());
                ps.setInt(11, a.getYearCreated());
                ps.setString(12, a.getMedium());
                ps.setBoolean(13, a.isCertified());
            } else if (item instanceof Electronics e) {
                ps.setString(8, "ELECTRONICS");
                ps.setString(14, e.getBrand());
                ps.setInt(15, e.getWarrantyMonths());
                ps.setString(16, e.getCondition().name());
            } else if (item instanceof Vehicle v) {
                ps.setString(8, "VEHICLE");
                ps.setString(17, v.getVehicleType().name());
                ps.setString(18, v.getBrand());
                ps.setInt(19, v.getYear());
                ps.setInt(20, v.getMileage());
            }

            ps.executeUpdate();
            System.out.println("✅ Đã thêm item: " + item.getName());
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────────────────────── READ ────────────────────────────
    public Item findById(String id) {
        String sql = "SELECT * FROM items WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Item> findAll() {
        List<Item> list = new ArrayList<>();
        String sql = "SELECT * FROM items";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<Item> findBySeller(String sellerId) {
        List<Item> list = new ArrayList<>();
        String sql = "SELECT * FROM items WHERE seller_id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sellerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // ──────────────────────────── UPDATE ────────────────────────────
    public boolean updateStatus(String itemId, Item.ItemStatus status) {
        String sql = "UPDATE items SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, itemId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean updatePrice(String itemId, double currentPrice) {
        String sql = "UPDATE items SET current_price = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, currentPrice);
            ps.setString(2, itemId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean updateItem(Item item) {
        String sql = """
            UPDATE items SET name=?, description=?, starting_price=?, current_price=?,
                status=?, image_data=?,
                artist=?, year_created=?, medium=?, certified=?,
                brand=?, warranty_months=?, condition_type=?,
                vehicle_type=?, vehicle_brand=?, vehicle_year=?, mileage=?
            WHERE id=?
            """;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.getName());
            ps.setString(2, item.getDescription());
            ps.setDouble(3, item.getStartingPrice());
            ps.setDouble(4, item.getCurrentPrice());
            ps.setString(5, item.getStatus().name());
            byte[] imgData = item.getImageData();
            if (imgData != null) ps.setBytes(6, imgData);
            else                 ps.setNull(6, Types.BLOB);
            // category-specific (default null)
            for (int i = 7; i <= 17; i++) ps.setNull(i, Types.VARCHAR);
            if (item instanceof Art a) {
                ps.setString(7, a.getArtist());
                ps.setInt(8, a.getYearCreated());
                ps.setString(9, a.getMedium());
                ps.setBoolean(10, a.isCertified());
            } else if (item instanceof Electronics e) {
                ps.setString(11, e.getBrand());
                ps.setInt(12, e.getWarrantyMonths());
                ps.setString(13, e.getCondition().name());
            } else if (item instanceof Vehicle v) {
                ps.setString(14, v.getVehicleType().name());
                ps.setString(15, v.getBrand());
                ps.setInt(16, v.getYear());
                ps.setInt(17, v.getMileage());
            }
            ps.setString(18, item.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────────────────────── DELETE ────────────────────────────
    public boolean delete(String itemId) {
        String sql = "DELETE FROM items WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────────────────────── MAP ROW ────────────────────────────
    private Item mapRow(ResultSet rs) throws SQLException {
        String category = rs.getString("category");
        String id       = rs.getString("id");
        String name     = rs.getString("name");
        String desc     = rs.getString("description");
        double startP   = rs.getDouble("starting_price");
        double currP    = rs.getDouble("current_price");
        String sellerId = rs.getString("seller_id");
        String statusStr= rs.getString("status");
        byte[] imgData  = rs.getBytes("image_data");

        Item item = switch (category) {
            case "ART" -> new Art(name, desc, startP, sellerId,
                    rs.getString("artist"), rs.getInt("year_created"),
                    rs.getString("medium"), rs.getBoolean("certified"));
            case "ELECTRONICS" -> new Electronics(name, desc, startP, sellerId,
                    rs.getString("brand"), rs.getInt("warranty_months"),
                    Electronics.Condition.valueOf(rs.getString("condition_type")));
            case "VEHICLE" -> new Vehicle(name, desc, startP, sellerId,
                    Vehicle.VehicleType.valueOf(rs.getString("vehicle_type")),
                    rs.getString("vehicle_brand"), rs.getInt("vehicle_year"),
                    rs.getInt("mileage"));
            default -> throw new IllegalStateException("Unknown category: " + category);
        };

        item.setId(id);
        item.setStatus(Item.ItemStatus.valueOf(statusStr));
        item.setImageData(imgData);

        // Đồng bộ current_price nếu khác starting_price
        if (currP > startP) item.updatePrice(currP);

        return item;
    }
}