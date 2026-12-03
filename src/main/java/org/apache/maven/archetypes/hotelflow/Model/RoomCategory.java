package org.apache.maven.archetypes.hotelflow.Model;

import jakarta.persistence.*;

/**
 * FR-08: Room Category entity mapped to 'room_categories' table.
 */
@Entity
@Table(name = "room_categories")
public class RoomCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "category_id")
    private int RoomCategoryId;

    @Column(name = "hotel_id")
    private int HotelId;

    @Column(name = "description", length = 255)
    private String Description;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "base_price", nullable = false)
    private double basePrice;

    @Column(name = "capacity", nullable = false)
    private int capacity;

    public RoomCategory() {}

    public RoomCategory(int roomCategoryId, int hotelId, String name, String description, double basePrice, int capacity) {
        this.RoomCategoryId = roomCategoryId;
        this.HotelId = hotelId;
        this.name = name;
        this.Description = description;
        this.basePrice = basePrice;
        this.capacity = capacity;
    }

    public void updatePrice(double newPrice) {
        this.basePrice = newPrice;
    }

    public String getName() {
        return name;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public int getRoomCategoryId() {
        return RoomCategoryId;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getHotelId() {
        return HotelId;
    }

    public String getDescription() {
        return Description;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setRoomCategoryId(int roomCategoryId) {
        RoomCategoryId = roomCategoryId;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public void setDescription(String description) {
        Description = description;
    }

    public void setHotelId(int hotelId) {
        HotelId = hotelId;
    }

    @Override
    public String toString() {
        return (name != null ? name : "Category") + String.format(java.util.Locale.US, " (€%.2f / night)", basePrice);
    }
}
