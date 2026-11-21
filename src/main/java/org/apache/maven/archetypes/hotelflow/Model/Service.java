package org.apache.maven.archetypes.hotelflow.Model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * FR-13: Seasonal Additional Services entity mapped to 'services' table.
 */
@Entity
@Table(name = "services")
public class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "service_id")
    private Long serviceId;

    @Column(name = "hotel_id")
    private Long hotelId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "price", precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(name = "season", nullable = false, length = 50)
    private Season season;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    public Service() {
        this.active = true;
        this.season = Season.ALL_YEAR;
    }

    public Service(Long serviceId, Long hotelId, String name, String description, BigDecimal price, Season season) {
        this.serviceId = serviceId;
        this.hotelId = hotelId;
        this.name = name;
        this.description = description;
        this.price = price;
        this.season = season != null ? season : Season.ALL_YEAR;
        this.active = true;
    }

    public void updateDetails(String name, String description, BigDecimal price, Season season) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.season = season;
    }

    public boolean isAvailableInSeason(Season currentSeason) {
        if (!this.active) return false;
        return this.season == Season.ALL_YEAR || this.season == currentSeason;
    }

    public boolean isAvailableNow() {
        return isAvailableInSeason(Season.getCurrentSeason());
    }

    public String getFormattedPrice() {
        if (price == null) return "€0.00";
        return String.format(java.util.Locale.US, "€%.2f", price);
    }

    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }

    public Long getHotelId() { return hotelId; }
    public void setHotelId(Long hotelId) { this.hotelId = hotelId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Season getSeason() { return season; }
    public void setSeason(Season season) { this.season = season; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return name + " (" + getFormattedPrice() + " - " + season + ")";
    }
}
