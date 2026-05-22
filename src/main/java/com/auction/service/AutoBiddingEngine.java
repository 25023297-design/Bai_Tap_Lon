package com.auction.service;

import com.auction.model.Auction;
import com.auction.model.user.Bidder;
import com.auction.model.user.User;
import com.auction.pattern.AutoBidder;

/**
 * AutoBiddingEngine – Factory / helper để kích hoạt Auto-Bid theo yêu cầu.
 *
 * Có 2 cách dùng Auto-Bid trong hệ thống:
 *  1. Observer-based (ưu tiên): AutoBidder implements BidObserver, đăng ký vào
 *     Auction.addObserver() và tự phản ứng mỗi khi có bid mới.
 *     → Được dùng trong AuctionDetailController.handleEnableAutoBid()
 *
 *  2. One-shot (dùng khi cần trigger thủ công một lần):
 *     AutoBiddingEngine.autoBid(...) đặt giá ngay lập tức nếu thoả điều kiện.
 *     → Hữu ích trong testing hoặc batch processing.
 */
public class AutoBiddingEngine {

    private AutoBiddingEngine() { /* utility class */ }

    /**
     * Thực hiện một lượt đặt giá tự động (one-shot).
     *
     * @param auction   Phiên đấu giá mục tiêu
     * @param bidderId  ID của người dùng kích hoạt auto-bid
     * @param maxPrice  Giá tối đa không được vượt qua
     * @param increment Mức tăng mỗi lần đặt tự động
     * @param user      Object User thực sự (phải là Bidder)
     * @return true nếu đặt giá thành công, false nếu đã vượt maxPrice hoặc bị từ chối
     */
    public static boolean autoBid(Auction auction, String bidderId,
                                   double maxPrice, double increment, User user) {
        double nextBid = auction.getCurrentHighestBid() + increment;
        if (nextBid > maxPrice) {
            System.out.printf("[AutoBiddingEngine] %s đã đạt giá tối đa %.0f VND%n",
                    bidderId, maxPrice);
            return false;
        }
        boolean ok = auction.placeBid(bidderId, nextBid, user);
        if (ok) {
            System.out.printf("[AutoBiddingEngine] Auto-bid thành công: %s → %.0f VND%n",
                    bidderId, nextBid);
        }
        return ok;
    }

    /**
     * Tiện ích tạo AutoBidder Observer và đăng ký vào phiên đấu giá.
     * Trả về AutoBidder đã được đăng ký để caller có thể removeObserver() sau.
     */
    public static AutoBidder registerAutoBidder(Auction auction, Bidder bidder,
                                                 double maxPrice, double increment) {
        AutoBidder ab = new AutoBidder(
                bidder.getId(), bidder.getFullName(),
                maxPrice, increment, auction, bidder);
        auction.addObserver(ab);
        System.out.printf("[AutoBiddingEngine] Đã đăng ký Auto-Bid cho %s (max=%.0f, bước=%.0f)%n",
                bidder.getFullName(), maxPrice, increment);
        return ab;
    }
}
