package com.auction.dao;

import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    private static List<String> users =
            new ArrayList<>();

    public void addUser(String username) {

        users.add(username);

        System.out.println(
                "Da them user: " + username
        );
    }

    public List<String> getAllUsers() {
        return users;
    }
}
