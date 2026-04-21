package com.auction.server;

import java.net.*;
import java.io.*;
import java.util.*;
import com.auction.model.Auction;
import java.time.LocalDateTime;

public class AuctionServer {
    public static Auction auction = new Auction(
            "item1",
            "seller1",
            LocalDateTime.now(),
            LocalDateTime.now().plusMinutes(10),
            1000
    );
    public static List<ClientHandler> clients = new ArrayList<>();
    public static void main(String[] args) {
        try {
            ServerSocket server = new ServerSocket(1234);
            System.out.println("Server đang chạy...");

            while (true) {
                Socket socket = server.accept();

                ClientHandler client = new ClientHandler(socket);
                clients.add(client);

                new Thread(client).start();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}