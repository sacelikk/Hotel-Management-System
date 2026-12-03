package org.apache.maven.archetypes.hotelflow.Model;

import jakarta.persistence.*;
import org.apache.maven.archetypes.hotelflow.Util.PasswordUtil;

/**
 * FR-01, FR-02, FR-03, FR-06: System User entity mapped to 'users' table.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", length = 150)
    private String fullName;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    private Role role;

    @Column(name = "hotel_id")
    private Long hotelId;

    @Column(name = "created_by_user_id")
    private Long createdByUserId;

    public User() {
        this.active = true;
    }

    public User(Long userId, String username, String passwordHash, String fullName, String email, Role role) {
        this(userId, username, passwordHash, fullName, email, role, null);
    }

    public User(Long userId, String username, String passwordHash, String fullName, String email, Role role, Long hotelId) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.hotelId = hotelId;
        this.active = true;
    }

    public boolean authenticate(String password) {
        if (!this.active) {
            return false;
        }
        return PasswordUtil.verifyPassword(password, this.passwordHash);
    }

    public void logout() {
        System.out.println(this.username + " oturumu kapatıldı.");
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Long getHotelId() {
        return hotelId;
    }

    public void setHotelId(Long hotelId) {
        this.hotelId = hotelId;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(Long createdByUserId) {
        this.createdByUserId = createdByUserId;
    }

    @Override
    public String toString() {
        return fullName + " (" + username + " - " + role + ")";
    }
}
