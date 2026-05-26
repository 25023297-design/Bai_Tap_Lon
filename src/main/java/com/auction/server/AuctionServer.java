package com.auction.server;

import com.auction.database.DatabaseManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AuctionServer – điểm khởi động phía Server.
 *
 * Chạy độc lập: java -cp ... com.auction.server.AuctionServer
 * (hoặc chạy main() này trước, sau đó mới chạy AuctionApplication)
 *
 * Server lắng nghe trên cổng PORT, mỗi client mới được phục vụ
 * bởi 1 thread trong thread pool (tối đa MAX_CLIENTS).
 */
public class AuctionServer {

    public static final int    PORT        = 9999;
    public static final String HOST        = "localhost";
    private static final int   MAX_CLIENTS = 50;

    public static void main(String[] args) {
        // Khởi tạo DB schema trước (Singleton)
        try {
            DatabaseManager.getInstance();
            System.out.println("✅ DatabaseManager sẵn sàng.");
        } catch (Exception e) {
            System.err.println("❌ Không thể kết nối DB: " + e.getMessage());
            return;
        }

        // Khởi động scheduler tự động finish auction hết giờ
        new AuctionScheduler().start();

        ExecutorService pool = Executors.newFixedThreadPool(MAX_CLIENTS);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("🚀 AuctionServer đang lắng nghe trên cổng " + PORT + " ...");

            System.out.println("   Nhấn Ctrl+C để dừng server.");

            //noinspection InfiniteLoopStatement
            while (true) {
                Socket clientSocket = serverSocket.accept();
                pool.submit(new ClientHandler(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("❌ Lỗi ServerSocket: " + e.getMessage());
        } finally {
            pool.shutdown();
        }
    }
}
