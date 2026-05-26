package com.auction.dao;

import com.auction.database.DatabaseManager;
import java.sql.*;
import java.util.UUID;

/**
 * AutoBidDAO – CRUD cho bảng auto_bids.
 *
 * Autobid được lưu vào DB thay vì RAM server,
 * để hoạt động đúng khi nhiều máy cùng chạy app với cùng 1 MySQL.
 */
public class AutoBidDAO {

    /** Đăng ký hoặc cập nhật autobid (UPSERT). */
    public boolean upsert(String auctionId, String bidderId, double maxBid, double increment) {
        String sql = """
            INSERT INTO auto_bids (id, auction_id, bidder_id, max_bid, increment, is_active, created_at)
            VALUES (?, ?, ?, ?, ?, 1, NOW())
            ON DUPLICATE KEY UPDATE
                max_bid   = VALUES(max_bid),
                increment = VALUES(increment),
                is_active = 1,
                created_at = NOW()
            """;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, UUID.randomUUID().toString());
            ps.setString(2, auctionId);
            ps.setString(3, bidderId);
            ps.setDouble(4, maxBid);
            ps.setDouble(5, increment);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Hủy autobid của bidder trong phiên. */
    public boolean deactivate(String auctionId, String bidderId) {
        String sql = "UPDATE auto_bids SET is_active=0 WHERE auction_id=? AND bidder_id=?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, auctionId);
            ps.setString(2, bidderId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Kiểm tra bidder có autobid active không. */
    public boolean isActive(String auctionId, String bidderId) {
        String sql = "SELECT is_active FROM auto_bids WHERE auction_id=? AND bidder_id=? AND is_active=1";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, auctionId);
            ps.setString(2, bidderId);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Lấy config autobid của bidder trong phiên. Trả về double[]{maxBid, increment} hoặc null. */
    public double[] getConfig(String auctionId, String bidderId) {
        String sql = "SELECT max_bid, increment FROM auto_bids WHERE auction_id=? AND bidder_id=? AND is_active=1";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, auctionId);
            ps.setString(2, bidderId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return new double[]{ rs.getDouble("max_bid"), rs.getDouble("increment") };
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
}
