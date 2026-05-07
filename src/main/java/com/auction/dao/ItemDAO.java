package com.auction.dao;

import java.util.ArrayList;
import java.util.List;

public class ItemDAO {

    private static List<String> items =
            new ArrayList<>();

    public void addItem(String itemName) {

        items.add(itemName);

        System.out.println(
                "Da them item: " + itemName
        );
    }

    public List<String> getAllItems() {
        return items;
    }
}
