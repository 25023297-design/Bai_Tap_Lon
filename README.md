# 🏆 Hệ Thống Đấu Giá Trực Tuyến

> BTL 2026 – LTNC – Nhóm 9  
> Kiến trúc **Client–Server** · **Java 21** · **JavaFX** · **MVC** · **MySQL**

---

## 👥 Phân công công việc

| Thành viên | Nhiệm vụ |
|------------|----------|
| Hà Linh | Logic nghiệp vụ (model, pattern, service) |
| Mạnh Nhật | Server + Network (AuctionServer, ClientHandler, DAO) |
| Ngọc Ánh | Client GUI + JavaFX (FXML, Controllers) |

📐 **UML (Logic nghiệp vụ):** [Xem trên Lucidchart](https://lucid.app/lucidchart/c5fd9e02-7d7e-4f7f-92c3-eacc05064b82/edit?viewport_loc=-1486%2C-27%2C3788%2C2114%2C0_0&invitationId=inv_993a9e5d-9a9a-4387-8ccb-f3545fc0124a)

---

## ✨ Tính năng

### Bắt buộc
- ✅ Quản lý người dùng: Bidder / Seller / Admin
- ✅ Quản lý sản phẩm đấu giá (CRUD): Electronics, Art, Vehicle
- ✅ Đặt giá realtime, kiểm tra hợp lệ, cập nhật đồng thời
- ✅ Tự động kết thúc phiên, xác định người thắng
- ✅ Xử lý lỗi & ngoại lệ toàn diện
- ✅ GUI JavaFX (Login, Register, Bidder, Seller, Admin dashboard)
- ✅ Thiết kế OOP: kế thừa, đa hình, trừu tượng, đóng gói
- ✅ Design Patterns: Singleton, Factory, Observer
- ✅ Kiến trúc Client–Server + MVC
- ✅ Xử lý đồng thời: `synchronized`, `ExecutorService`, `Collections.synchronizedList`
- ✅ Unit Test (JUnit 5) + CI/CD (GitHub Actions)

### Nâng cao
- ✅ **Auto-Bidding** – tự động đặt giá theo bước khi bị vượt
- ✅ **Anti-sniping** – gia hạn 60 giây nếu có bid trong 30 giây cuối
- ✅ **Bid History Visualization** – biểu đồ LineChart giá theo thời gian

---

## 🛠️ Yêu cầu môi trường

| Công cụ | Phiên bản |
|---------|-----------|
| Java (JDK) | 21+ |
| Maven | 3.8+ |
| MySQL | 8.0+ |

---

## ⚙️ Cài đặt & Chạy

### 1. Tạo database MySQL

```sql
CREATE DATABASE auction_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Cập nhật thông tin kết nối trong `DatabaseManager.java`:
```java
private static final String URL  = "jdbc:mysql://localhost:3306/auction_db";
private static final String USER = "root";
private static final String PASS = "your_password";
```

### 2. Build project

```bash
mvn clean compile
```

### 3. Chạy Server (bắt buộc chạy trước)

```bash
# Trong IntelliJ: chuột phải AuctionServer.java → Run 'AuctionServer.main()'
# Hoặc terminal:
mvn exec:java -Dexec.mainClass="com.auction.server.AuctionServer"
```

Đợi thấy:
```
✅ DatabaseManager sẵn sàng.
🚀 AuctionServer đang lắng nghe trên cổng 9999 ...
```

### 4. Chạy Client (sau khi server đã chạy)

```bash
# Trong IntelliJ: Run 'AuctionApplication'
mvn javafx:run
```

---

## 🧪 Chạy Unit Tests

```bash
mvn test
```

Báo cáo test tại: `target/surefire-reports/`

| Test class | Covers |
|-----------|--------|
| `AuctionTest` | placeBid, anti-sniping, finish(), refund |
| `BidderTest` | pay(), deposit(), refund(), setActive() |
| `BidTransactionTest` | constructor, status, toString |
| `ItemFactoryTest` | tạo 3 loại item, isValidBid |
| `AutoBidderTest` | phản ứng bid, dừng tại max, no-loop |
| `AutoBiddingEngineTest` | one-shot bid, registerAutoBidder, removeObserver |

---

## 📁 Cấu trúc project

```
src/
├── main/java/com/auction/
│   ├── auctionsystem/      # Controllers JavaFX + Application
│   ├── client/             # ServerClient (giao tiếp với server)
│   ├── dao/                # Data Access Objects (MySQL)
│   ├── database/           # DatabaseManager (Singleton)
│   ├── model/              # Entity, Auction, BidTransaction, User, Item
│   ├── pattern/            # AuctionManager, ItemFactory, AutoBidder, Observer
│   ├── server/             # AuctionServer, ClientHandler, Request/Response
│   └── service/            # AutoBiddingEngine
└── test/java/com/auction/  # JUnit 5 tests
```

---

## 🏗️ Kiến trúc

```
┌─────────────────────┐        TCP Socket        ┌─────────────────────┐
│   CLIENT (JavaFX)   │ ◄──── Request/Response ───► │   SERVER (Java)     │
│  Controllers + GUI  │                            │  ClientHandler      │
│  ServerClient       │                            │  AuctionManager     │
└─────────────────────┘                            │  DAO + MySQL        │
                                                   └─────────────────────┘
```
