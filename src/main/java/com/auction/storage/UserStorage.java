package com.auction.storage;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class UserStorage {

    private static final String FILE_NAME = "users.json";
    private static final Gson gson = new Gson();

    public static void saveUsers(List<String[]> users) {
        try (Writer writer = new FileWriter(FILE_NAME)) {
            gson.toJson(users, writer);
            System.out.println("Da luu users.json");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static List<String[]> loadUsers() {
        try (Reader reader = new FileReader(FILE_NAME)) {

            Type listType = new TypeToken<ArrayList<String[]>>(){}.getType();

            List<String[]> users = gson.fromJson(reader, listType);

            return users != null ? users : new ArrayList<>();

        } catch (IOException e) {
            return new ArrayList<>();
        }
    }
}