package com.auction.storage;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.User;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class AuctionDataStorage {
    private static final String DATA_FILE = "auction_data.dat";

    public static void saveData(List<Auction> auctions, List<User> users, List<Item> items) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            out.writeObject(new ArrayList<>(auctions));
            out.writeObject(new ArrayList<>(users));
            out.writeObject(new ArrayList<>(items));
            System.out.println("Da luu du lieu he thong!");
        } catch (IOException e) {
            System.out.println("Khong the luu du lieu!");
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    public static LoadedData loadData() {
        File file = new File(DATA_FILE);

        if (!file.exists()) {
            return new LoadedData(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        }

        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            List<Auction> auctions = (List<Auction>) in.readObject();
            List<User> users = (List<User>) in.readObject();
            List<Item> items = (List<Item>) in.readObject();

            System.out.println("Da tai du lieu he thong!");
            return new LoadedData(auctions, users, items);
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Khong the tai du lieu!");
            e.printStackTrace();
            return new LoadedData(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        }
    }

    public static class LoadedData {
        private final List<Auction> auctions;
        private final List<User> users;
        private final List<Item> items;

        public LoadedData(List<Auction> auctions, List<User> users, List<Item> items) {
            this.auctions = auctions;
            this.users = users;
            this.items = items;
        }

        public List<Auction> getAuctions() {
            return auctions;
        }

        public List<User> getUsers() {
            return users;
        }

        public List<Item> getItems() {
            return items;
        }
    }
}
