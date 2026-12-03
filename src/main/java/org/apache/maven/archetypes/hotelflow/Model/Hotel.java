package org.apache.maven.archetypes.hotelflow.Model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * FR-04, FR-05: Hotel entity mapped to 'hotels' table.
 */
@Entity
@Table(name = "hotels")
public class Hotel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hotel_id")
    private Long hotelId;

    @Column(name = "owner_id")
    private Long ownerId;

    @Column(name = "manager_id")
    private Long managerId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "phone", length = 50)
    private String phone;

    @Column(name = "email", length = 150)
    private String email;

    @Transient
    private List<Room> rooms;

    public Hotel() {
        this.rooms = new ArrayList<>();
    }

    public Hotel(Long hotelId, Long ownerId, Long managerId, String name, String address, String phone, String email) {
        this.hotelId = hotelId;
        this.ownerId = ownerId;
        this.managerId = managerId;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.email = email;
        this.rooms = new ArrayList<>();
    }

    public void addRoom(Room room) {
        if (room != null) {
            this.rooms.add(room);
        }
    }

    public void updateDetails(String name, String address, String phone, String email) {
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.email = email;
    }

    public Report getOccupancyReport() {
        return null;
    }

    public Long getHotelId() {
        return hotelId;
    }

    public void setHotelId(Long hotelId) {
        this.hotelId = hotelId;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public Long getManagerId() {
        return managerId;
    }

    public void setManagerId(Long managerId) {
        this.managerId = managerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<Room> getRooms() {
        return rooms;
    }

    public void setRooms(List<Room> rooms) {
        this.rooms = rooms;
    }

    @Override
    public String toString() {
        return (name != null ? name : "Hotel") + (hotelId != null ? " (#" + hotelId + ")" : "");
    }
}
