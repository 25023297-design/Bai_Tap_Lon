# Hệ thống đấu giá trực tuyến

Ứng dụng desktop đấu giá trực tuyến cho phép nhiều người dùng cùng tham gia đặt giá theo thời gian thực, được xây dựng bằng Java + JavaFX và lưu trữ dữ liệu trên MySQL (Railway cloud).

---

## Công nghệ sử dụng

| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ | Java 21 |
| Giao diện | JavaFX 21 + FXML |
| Cơ sở dữ liệu | MySQL 8 (Railway cloud) |
| Kết nối DB | HikariCP 5.1.0 (connection pool) |
| Build tool | Maven 3 |
| Testing | JUnit 5 |

**Môi trường chạy:** Java 21+, JavaFX SDK 21, kết nối Internet (để truy cập MySQL Railway)

---

## Cấu trúc thư mục

```
src/main/java/com/auction/
├── auctionsystem/       # JavaFX Controllers + entry point
│   ├── Launcher.java
│   ├── AuctionApplication.java
│   ├── LoginController.java
│   ├── RegisterController.java
│   ├── AdminController.java
│   ├── SellerController.java
│   ├── BidderDashboardController.java
│   ├── AuctionListController.java
│   └── AuctionDetailController.java
├── client/              # Tầng giao tiếp với DB
│   ├── DirectClient.java    # Singleton xử lý toàn bộ nghiệp vụ
│   └── ServerConfig.java    # Đọc/ghi server.properties
├── dao/                 # Data Access Objects
│   ├── UserDAO.java
│   ├── ItemDAO.java
│   ├── AuctionDAO.java
│   ├── BidTransactionDAO.java
│   └── AutoBidDAO.java
├── database/
│   └── DatabaseManager.java # Singleton HikariCP pool + DDL khởi tạo schema
├── model/               # Domain models
│   ├── Entity.java
│   ├── Auction.java
│   ├── BidTransaction.java
│   └── item/
│       ├── Item.java        # Abstract base class
│       ├── Art.java
│       ├── Electronics.java
│       └── Vehicle.java
└── pattern/             # Design patterns
    ├── ItemFactory.java     # Factory Pattern
    └── AuctionManager.java  # Observer Pattern
```

---

## Vị trí file JAR

Sau khi build, file JAR nằm tại:

```
target/AuctionSystem.jar
```

---

## Hướng dẫn build

```bash
mvn clean package -DskipTests
```

---

## Hướng dẫn chạy

> **Lưu ý:** App kết nối thẳng đến MySQL Railway cloud — không cần chạy server riêng. Nhiều máy có thể chạy cùng lúc vì đều đọc/ghi cùng một database.

**Yêu cầu:** Máy cần có **JavaFX SDK 21** đã cài sẵn.

```bash
java --module-path <đường_dẫn_javafx_sdk>/lib \
     --add-modules javafx.controls,javafx.fxml \
     -jar target/AuctionSystem.jar
```

**Ví dụ trên Windows:**
```bash
java -jar target/AuctionSystem.jar
```

**Chạy nhiều client cùng lúc:** Mở thêm terminal và chạy lại lệnh trên — mỗi terminal là một client độc lập.

**Tài khoản Admin mặc định:**
```
Email:    admin@demo.com
Password: admin123
```

---

## Chức năng đã hoàn thành

### Xác thực
- Đăng nhập / Đăng ký tài khoản (Admin, Seller, Bidder)
- Phân quyền theo role

### Admin
- Xem danh sách toàn bộ người dùng
- Khoá / mở khoá tài khoản
- Duyệt item của Seller

### Seller
- Thêm, sửa, xoá item (Art / Electronics / Vehicle)
- Upload ảnh sản phẩm
- Tạo và quản lý phiên đấu giá
- Theo dõi trạng thái phiên và kết quả

### Bidder
- Xem danh sách phiên đấu giá đang diễn ra
- Đặt giá thủ công
- Đặt giá tự động (Auto-bid) với giá tối đa và bước tăng tuỳ chỉnh
- Xem lịch sử đấu giá và biểu đồ giá
- Nạp số dư

### Tính năng kỹ thuật
- **Auto-bidding:** Cấu hình lưu vào DB, client tự thực hiện khi có bid mới
- **Refund tự động:** Hoàn tiền người dẫn đầu cũ khi bị vượt giá
- **Real-time polling:** Giao diện tự refresh để cập nhật giá mới nhất
- **HikariCP connection pool:** Tối đa 10 connection đồng thời, giảm latency
- **Schema tự khởi tạo:** DB tự tạo bảng khi chạy lần đầu
- **Migration tự động:** Xử lý schema cũ khi nâng cấp

---

## Link báo cáo & Demo

- 📄 Báo cáo PDF: https://drive.google.com/file/d/1Q-izlDvnWNa3f_nhI-wcj5VR9zjFWrS-/view?usp=sharing
- 🎥 Video demo: https://drive.google.com/file/d/13e05_QyWm7KtVlA7V1zh6Qu_jVpD_4sB/view?usp=drivesdk