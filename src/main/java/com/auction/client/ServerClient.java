package com.auction.client;

import com.auction.server.AuctionServer;
import com.auction.server.Request;
import com.auction.server.Response;

import java.io.*;
import java.net.Socket;

/**
 * ServerClient – Singleton phía Client.
 *
 * Tất cả Controller gọi ServerClient.getInstance().send(action, params...)
 * thay vì gọi thẳng DAO.  ServerClient mở 1 kết nối socket đến AuctionServer
 * và tái sử dụng kết nối đó trong suốt phiên làm việc.
 *
 * Nếu kết nối bị mất, reconnect() sẽ tự động thiết lập lại.
 */
public class ServerClient {

    private static ServerClient instance;

    private Socket             socket;
    private ObjectOutputStream out;
    private ObjectInputStream  in;

    private ServerClient() {
        connect();
    }

    public static synchronized ServerClient getInstance() {
        if (instance == null) instance = new ServerClient();
        return instance;
    }

    // ─────────────────────────────────────────────────────────────
    // Kết nối / Tái kết nối
    // ─────────────────────────────────────────────────────────────
    private void connect() {
        try {
            socket = new Socket(AuctionServer.HOST, AuctionServer.PORT);
            out    = new ObjectOutputStream(socket.getOutputStream());
            in     = new ObjectInputStream(socket.getInputStream());
            System.out.println("✅ [Client] Kết nối server thành công.");
        } catch (IOException e) {
            System.err.println("❌ [Client] Không thể kết nối server: " + e.getMessage());
            System.err.println("   Hãy chắc chắn AuctionServer đang chạy trên cổng " + AuctionServer.PORT);
        }
    }

    private synchronized void reconnect() {
        System.out.println("[Client] Thử kết nối lại server...");
        close();
        connect();
    }

    // ─────────────────────────────────────────────────────────────
    // Gửi request – nhận response (thread-safe)
    // ─────────────────────────────────────────────────────────────
    public synchronized Response send(String action, Object... params) {
        Request req = new Request(action, params);
        try {
            out.writeObject(req);
            out.flush();
            out.reset();
            Object obj = in.readObject();
            if (obj instanceof Response resp) return resp;
            return Response.fail("Phản hồi không hợp lệ từ server.");
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[Client] Mất kết nối, đang reconnect: " + e.getMessage());
            reconnect();
            // Thử lại 1 lần sau reconnect
            try {
                out.writeObject(req);
                out.flush();
                out.reset();
                Object obj = in.readObject();
                if (obj instanceof Response resp) return resp;
            } catch (Exception ex) {
                System.err.println("[Client] Reconnect thất bại: " + ex.getMessage());
            }
            return Response.fail("Mất kết nối đến server. Vui lòng thử lại.");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Helper – lấy data đã cast sẵn
    // ─────────────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    public <T> T getData(Response resp) {
        return (T) resp.getData();
    }

    public void close() {
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }
}
