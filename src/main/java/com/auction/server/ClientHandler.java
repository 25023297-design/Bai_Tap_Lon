package com.auction.server;

import java.net.*;
import java.io.*;
import java.io.ObjectInputStream;
import com.auction.model.BidTransaction;
import com.auction.database.BidDatabase;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;

public class ClientHandler implements Runnable {
    private Socket socket;
    private ObjectOutputStream out;
    public ClientHandler(Socket socket) {
        this.socket = socket;
        try {
            this.out = new ObjectOutputStream(socket.getOutputStream());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public void send(Object obj) {
        try {
            out.writeObject(obj);
            out.flush();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        try {
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

            Object obj;

            while ((obj = in.readObject()) != null) {

                if (obj instanceof BidTransaction) {
                    BidTransaction bid = (BidTransaction) obj;
                    User bidder = null;
                    for (User u : AuctionManager.getInstance().getUsers()) {
                        if (u.getId().equals(bid.getBidderId())) {
                            bidder = u;
                            break;
                        }
                    }

                    if (bidder == null) {
                        System.out.println("Lỗi: Không tìm thấy User ID: " + bid.getBidderId());
                        continue;
                    }
                    boolean ok = AuctionServer.auction.placeBid(
                            bid.getBidderId(),
                            bid.getAmount(),
                            bidder
                    );
                    System.out.println("OK = " + ok);

                    if (ok) {
                        System.out.println("TOI SAP SAVE");

                        BidDatabase.saveBid(bid);

                        System.out.println("Gia moi: " + AuctionServer.auction.getCurrentPrice());

                        for (ClientHandler client : AuctionServer.clients) {
                            client.send(AuctionServer.auction);
                        }
                    } else {
                        System.out.println("Bid thap qua, tu choi");
                    }

                    System.out.println("Nhan bid: " + bid);

                    for (ClientHandler client : AuctionServer.clients) {
                        client.send(bid);
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
