package com.auction.client;

import com.auction.server.Response;

/**
 * ServerClient – giờ chỉ là wrapper delegate sang DirectClient.
 * Mọi controller gọi ServerClient.getInstance().send(...) vẫn hoạt động bình thường,
 * nhưng thực ra đang gọi thẳng DAO vào Railway MySQL — không cần AuctionServer socket nữa.
 * Hoạt động đúng với nhiều máy khác mạng vì đều cùng 1 DB.
 */
public class ServerClient {

    private static ServerClient instance;

    private ServerClient() {}

    public static synchronized ServerClient getInstance() {
        if (instance == null) instance = new ServerClient();
        return instance;
    }

    public Response send(String action, Object... params) {
        return DirectClient.getInstance().send(action, params);
    }

    public void close() {} // no-op, không còn socket
}
