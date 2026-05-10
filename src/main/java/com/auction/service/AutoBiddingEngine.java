package com.auction.service;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;

public class AutoBiddingEngine {

    public static void autoBid(
            Auction auction,
            String bidderId,
            double maxPrice,
            User user
    ) {
        Item item = AuctionManager.getInstance().findItemById(auction.getItemId());
        double increment = 100000;
        double nextBid = auction.getCurrentHighestBid() + increment;

        if (nextBid <= maxPrice) {

            boolean ok = auction.placeBid(
                    bidderId,
                    nextBid,
                    user
            );

            if (ok) {
                System.out.println(
                        "Auto bid thanh cong: "
                                + bidderId
                                + " -> "
                                + nextBid
                );
            }
        }
    }
}
