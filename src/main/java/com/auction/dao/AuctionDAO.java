package com.auction.dao;

import com.auction.database.DatabaseManager;
import com.auction.model.Auction;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng auctions.
 */
public class AuctionDAO {

    // ──────────────────────────── CREATE ────────────────────────────
    public boolean insert(Auction auction) {
        String sql = """
            INSERT INTO auctions (id, item_id, seller_id, current_price,
                current_leader_id, start_time, end_time, status)
            VALUES (?,?,?,?,?,?,?,?)
            """;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, auction.getId());
            ps.setString(2, auction.getItemId());
            ps.setString(3, auction.getSellerId());
            ps.setDouble(4, auction.getCurrentHighestBid());
            ps.setString(5, auction.getCurrentLeaderId());
            ps.setTimestamp(6, Timestamp.valueOf(auction.getStartTime()));
            ps.setTimestamp(7, Timestamp.valueOf(auction.getEndTime()));
            ps.setString(8, auction.getStatus().name());
            ps.executeUpdate();
            System.out.println("✅ Đã thêm auction: " + auction.getId());
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────────────────────── READ ────────────────────────────
    public Auction findById(String id) {
        String sql = "SELECT * FROM auctions WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Auction> findAll() {
        List<Auction> list = new ArrayList<>();
        String sql = "SELECT * FROM auctions";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<Auction> findBySeller(String sellerId) {
        List<Auction> list = new ArrayList<>();
        String sql = "SELECT * FROM auctions WHERE seller_id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sellerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<Auction> findActive() {
        List<Auction> list = new ArrayList<>();
        String sql = "SELECT * FROM auctions WHERE status IN ('OPEN','RUNNING')";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // ──────────────────────────── UPDATE ────────────────────────────
    public boolean update(Auction auction) {
        String sql = """
            UPDATE auctions SET current_price=?, current_leader_id=?,
                end_time=?, status=?
            WHERE id=?
            """;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, auction.getCurrentHighestBid());
            ps.setString(2, auction.getCurrentLeaderId());
            ps.setTimestamp(3, Timestamp.valueOf(auction.getEndTime()));
            ps.setString(4, auction.getStatus().name());
            ps.setString(5, auction.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean updateStatus(String auctionId, Auction.AuctionStatus status) {
        String sql = "UPDATE auctions SET status=? WHERE id=?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, auctionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────────────────────── MAP ROW ────────────────────────────
    private Auction mapRow(ResultSet rs) throws SQLException {
        LocalDateTime start = rs.getTimestamp("start_time").toLocalDateTime();
        LocalDateTime end   = rs.getTimestamp("end_time").toLocalDateTime();
        double price        = rs.getDouble("current_price");

        Auction auction = new Auction(
                rs.getString("item_id"),
                rs.getString("seller_id"),
                start, end, price
        );
        auction.setId(rs.getString("id"));
        auction.setStatus(Auction.AuctionStatus.valueOf(rs.getString("status")));
        auction.setCurrentLeaderId(rs.getString("current_leader_id"));
        auction.setCurrentHighestBid(price);
        return auction;
    }
}
