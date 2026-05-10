package com.auction;

import com.auction.model.Auction;
import com.auction.model.item.Electronics;
import com.auction.model.item.Art;
import com.auction.model.item.Vehicle;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;
import com.auction.pattern.AutoBidder;
import com.auction.pattern.BidderObserver;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {

        System.out.println("=== HE THONG DAU GIA TRUC TUYEN===\n");

        AuctionManager manager = AuctionManager.getInstance();

        System.out.println("\n-- TAO NGUOI DUNG --");
        Bidder nguyen = new Bidder("nguyen_vt", "pass123",
                "nguyen@email.com", "Nguyen Van Tam", 50000000);
        Bidder tran = new Bidder("tran_thi_h", "pass456",
                "tran@email.com", "Tran Thi Hoa", 30000000);
        Seller seller = new Seller("shop_abc", "shop789",
                "shop@email.com", "Cua hang ABC");

        manager.addUser(nguyen);
        manager.addUser(tran);
        manager.addUser(seller);

        System.out.println("\nDanh sách người dùng:");
        List<User> users = new ArrayList<>();
        users.add(nguyen);
        users.add(tran);
        users.add(seller);
        for (User u : users) {
            System.out.println("  " + u.getInfo());
        }

        System.out.println("\n-- TẠO SẢN PHẨM --");
        Electronics laptop = new Electronics(
                "Laptop Dell XPS 15", "Laptop cao cấp",
                25000000, seller.getId(),
                "Dell", 12, Electronics.Condition.NEW
        );

        Art painting = new Art(
                "Hoàng hôn trên biển", "Tranh sơn dầu đẹp",
                5000000, seller.getId(),
                "Họa sĩ Minh Tuấn", 2023, "Sơn dầu", true
        );

        Vehicle car = new Vehicle(
                "Toyota Camry 2022", "Xe sedan hạng sang",
                800000000, seller.getId(),
                Vehicle.VehicleType.CAR, "Toyota", 2022, 15000
        );

        System.out.println(painting.getInfo());
        System.out.println(car.getInfo());

        System.out.println("\n-- Kiểm tra quy tắc giá --");
        System.out.println("Art (có chứng nhận, tăng ít nhất 5%):");
        System.out.println("  5,100,000 hợp lệ? " + painting.isValidBid(5100000));
        System.out.println("  5,300,000 hợp lệ? " + painting.isValidBid(5300000));

        System.out.println("Vehicle (bước tối thiểu 500,000 VNĐ):");
        System.out.println("  800,100,000 hợp lệ? " + car.isValidBid(800100000));
        System.out.println("  800,500,000 hợp lệ? " + car.isValidBid(800500000));
        manager.addItem(laptop);
        System.out.println(laptop.getInfo());

        System.out.println("\n-- TẠO PHIÊN ĐẤU GIÁ --");
        Auction auction = new Auction(
                laptop.getId(), seller.getId(),
                LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusHours(2),
                laptop.getStartingPrice()
        );
        auction.setStatus(Auction.AuctionStatus.RUNNING);
        manager.addAuction(auction);

        System.out.println("\n-- BẮT ĐẦU ĐẤU GIÁ --");
        auction.placeBid(nguyen.getId(), 26000000,nguyen);
        System.out.println();
        auction.placeBid(tran.getId(), 28000000,tran);
        System.out.println();
        auction.placeBid(nguyen.getId(), 27000000,nguyen); // lỗi
        System.out.println();
        auction.placeBid(nguyen.getId(), 30000000,nguyen);

        System.out.println();
        auction.printBidHistory();

        System.out.println("\n-- KẾT THÚC PHIÊN 1 --");
        auction.finish(laptop,seller);

        System.out.println("\n-- MENU THEO VAI TRÒ --");
        nguyen.showMenu();
        System.out.println();
        seller.showMenu();

        System.out.println();
        manager.printAllAuctions();


        System.out.println("\n=== TEST CHỨC NĂNG NÂNG CAO ===\n");

        Auction auction2 = new Auction(
                laptop.getId(), seller.getId(),
                LocalDateTime.now().minusMinutes(1),
                LocalDateTime.now().plusSeconds(35), // kết thúc sau 35 giây
                25000000
        );
        auction2.setStatus(Auction.AuctionStatus.RUNNING);


        BidderObserver tranObserver = new BidderObserver("Trần Thị Hoa");
        auction2.addObserver(tranObserver);


        AutoBidder nguyenAuto = new AutoBidder(
                nguyen.getId(), "Nguyễn Văn Tâm",
                35000000,
                1000000,
                auction2, nguyen
        );
        auction2.addObserver(nguyenAuto);

        System.out.println("-- Trần đặt giá thủ công --");
        auction2.placeBid(tran.getId(), 26000000,tran);


        System.out.println("\n-- Trần đặt tiếp --");
        auction2.placeBid(tran.getId(), 30000000,tran);

        System.out.println("\n-- Trần đặt vượt maxBid của Nguyễn --");
        auction2.placeBid(tran.getId(), 36000000,tran);

        System.out.println("\n-- Kết thúc phiên 2 --");
        auction2.finish(painting,seller);
    }
}
