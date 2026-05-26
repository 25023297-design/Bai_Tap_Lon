package com.auction.dao;

import com.auction.database.DatabaseManager;
import com.auction.model.BidTransaction;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * DAO cho bảng bid_transactions – thay thế BidDatabase (JSON path cứng).
 */
public class BidTransactionDAO {

    public boolean insert(BidTransaction bid) {
        String sql = """
            INSERT INTO bid_transactions (id, auction_id, bidder_id, amount, status, bid_time)
            VALUES (?,?,?,?,?,?)
            """;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, UUID.randomUUID().toString());
            ps.setString(2, bid.getAuctionId());
            ps.setString(3, bid.getBidderId());
            ps.setDouble(4, bid.getAmount());
            ps.setString(5, bid.getStatus().name());
            ps.setTimestamp(6, Timestamp.valueOf(bid.getBidTime()));
            ps.executeUpdate();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public List<BidTransaction> findByAuction(String auctionId) {
        List<BidTransaction> list = new ArrayList<>();
        String sql = "SELECT * FROM bid_transactions WHERE auction_id = ? ORDER BY bid_time";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, auctionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<BidTransaction> findByBidder(String bidderId) {
        List<BidTransaction> list = new ArrayList<>();
        String sql = "SELECT * FROM bid_transactions WHERE bidder_id = ? ORDER BY bid_time DESC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bidderId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    /** Cập nhật trạng thái tất cả bid ACTIVE của một auction thành OUTBID */
    public boolean markAllOutbid(String auctionId) {
        String sql = "UPDATE bid_transactions SET status='OUTBID' WHERE auction_id=? AND status='ACTIVE'";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, auctionId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Cập nhật bid ACTIVE của winner thành WON */
    public boolean markWon(String auctionId, String bidderId) {
        String sql = """
            UPDATE bid_transactions SET status='WON'
            WHERE auction_id=? AND bidder_id=? AND status='ACTIVE'
            """;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, auctionId);
            ps.setString(2, bidderId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    private BidTransaction mapRow(ResultSet rs) throws SQLException {
        BidTransaction bid = new BidTransaction(
                rs.getString("bidder_id"),
                rs.getString("auction_id"),
                rs.getDouble("amount")
        );
        bid.setStatus(BidTransaction.BidStatus.valueOf(rs.getString("status")));

        Timestamp ts = rs.getTimestamp("bid_time");
        if (ts != null) bid.setBidTime(ts.toLocalDateTime());
        return bid;
    }
}