package com.auction.model.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Admin - Kiểm tra quản trị viên")
public class AdminTest {

    private Admin admin;
    private Bidder targetUser;

    @BeforeEach
    void setUp() {
        admin = new Admin("admin", "adminpass",
                "admin@system.com", "Quản trị viên");
        targetUser = new Bidder("nguyen_vt", "pass123",
                "nguyen@email.com", "Nguyễn Văn Tâm", 50000000);
    }

    @Test
    @DisplayName("banUser() → tài khoản bị khóa")
    void banUser_setsActiveToFalse() {
        admin.banUser(targetUser);
        assertFalse(targetUser.isActive());
    }

    @Test
    @DisplayName("unbanUser() → tài khoản được mở khóa")
    void unbanUser_setsActiveToTrue() {
        targetUser.setActive(false);
        admin.unbanUser(targetUser);
        assertTrue(targetUser.isActive());
    }

    @Test
    @DisplayName("Ban rồi unban → tài khoản hoạt động lại")
    void banThenUnban_accountIsActiveAgain() {
        admin.banUser(targetUser);
        assertFalse(targetUser.isActive());
        admin.unbanUser(targetUser);
        assertTrue(targetUser.isActive());
    }

    @Test
    @DisplayName("Sau khi bị ban → đăng nhập thất bại")
    void afterBan_loginFails() {
        admin.banUser(targetUser);
        assertFalse(targetUser.login("pass123"));
    }

    @Test
    @DisplayName("Role của Admin phải là ADMIN")
    void admin_hasCorrectRole() {
        assertEquals(User.Role.ADMIN, admin.getRole());
    }
}
