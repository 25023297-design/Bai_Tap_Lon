package com.auction.client;

import java.net.*;
import java.io.*;
import com.auction.model.BidTransaction;

public class TestClient {
    public static void main(String[] args) throws Exception {
        Socket socket = new Socket("localhost", 1234);

        ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
        ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

        new Thread(() -> {
            try {
                while (true) {
                    Object obj = in.readObject();
                    System.out.println("Server gui: " + obj);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();

        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

        while (true) {
            System.out.print("Nhap gia: ");
            double price = Double.parseDouble(reader.readLine());

            out.writeObject(new BidTransaction("user1", "auction1", price));
            out.flush();
        }
    }
}