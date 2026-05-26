package com.auction.server;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.Seller;
import com.auction.pattern.AuctionManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * AuctionScheduler – background thread chạy trên server.
 *
 * Mỗi 10 giây tự động kiểm tra tất cả auction RUNNING có endTime
 * đã qua hay chưa. Nếu hết giờ → gọi finish() ngay trên server,
 * không cần chờ client nào trigger.
 *
 * Khởi động 1 lần duy nhất khi server start.
 */
public class AuctionScheduler {

    private static final int CHECK_INTERVAL_SECONDS = 10;
    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "auction-scheduler");
                t.setDaemon(true);
                return t;
            });

    public void start() {
        scheduler.scheduleAtFixedRate(
                this::checkAndFinishExpiredAuctions,
                5,                          // delay ban đầu 5s
                CHECK_INTERVAL_SECONDS,
                TimeUnit.SECONDS
        );
        System.out.println("⏰ AuctionScheduler khởi động — kiểm tra mỗi "
                + CHECK_INTERVAL_SECONDS + "s.");
    }

    public void stop() {
        scheduler.shutdownNow();
    }

    private void checkAndFinishExpiredAuctions() {
        try {
            AuctionManager mgr = AuctionManager.getInstance();
            List<Auction> auctions = mgr.getAuctions();

            // Snapshot để tránh ConcurrentModificationException
            List<Auction> snapshot = List.copyOf(auctions);
            LocalDateTime now = LocalDateTime.now();

            for (Auction auction : snapshot) {
                if (auction.getStatus() != Auction.AuctionStatus.RUNNING) continue;
                if (auction.getEndTime() == null) continue;
                if (!now.isAfter(auction.getEndTime())) continue;

                // Auction hết giờ — finish ngay
                Item   item   = mgr.getItems().stream()
                        .filter(i -> i.getId().equals(auction.getItemId()))
                        .findFirst().orElse(null);
                Seller seller = mgr.getUsers().stream()
                        .filter(u -> u.getId().equals(
                                item != null ? item.getSellerID() : ""))
                        .filter(u -> u instanceof Seller)
                        .map(u -> (Seller) u)
                        .findFirst().orElse(null);

                System.out.printf("⏰ [Scheduler] Tự động kết thúc phiên: %s (item=%s)%n",
                        auction.getId(),
                        item != null ? item.getName() : "?");

                auction.finish(item, seller);
            }
        } catch (Exception e) {
            System.err.println("[Scheduler] Lỗi khi check auction: " + e.getMessage());
        }
    }
}
