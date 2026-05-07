package com.auction.database;

import com.auction.model.BidTransaction;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class BidDatabase {

    private static final String FILE_NAME =
            "C:/Users/admin/Bai_Tap_Lon/bids.json";
    public static void saveBid(BidTransaction bid) {
        try {
            System.out.println("Dang save JSON...");
            System.out.println(new File(FILE_NAME).getAbsolutePath());
            Gson gson = new Gson();

            List<BidTransaction> bids = loadBids();

            bids.add(bid);

            FileWriter writer = new FileWriter(FILE_NAME);

            gson.toJson(bids, writer);

            writer.flush();
            writer.close();

            System.out.println("Da luu bid vao JSON");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static List<BidTransaction> loadBids() {
        try {
            File file = new File(FILE_NAME);

            if (!file.exists()) {
                return new ArrayList<>();
            }

            Gson gson = new Gson();

            Reader reader = new FileReader(FILE_NAME);

            Type listType =
                    new TypeToken<List<BidTransaction>>() {}.getType();

            List<BidTransaction> bids =
                    gson.fromJson(reader, listType);

            reader.close();

            return bids != null ? bids : new ArrayList<>();

        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }
}
