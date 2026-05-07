package com.auction.service;

import com.auction.model.Auction;

public class AutoBiddingEngine {

    public static void autoBid(
            Auction auction,
            String bidderId,
            double maxPrice
    ) {

        double nextBid = auction.getCurrentHighestBid() + 100;

        if (nextBid <= maxPrice) {

            boolean ok = auction.placeBid(
                    bidderId,
                    nextBid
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
