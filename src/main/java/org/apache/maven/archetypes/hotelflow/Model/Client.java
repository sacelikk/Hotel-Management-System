package org.apache.maven.archetypes.hotelflow.Model;

import jakarta.persistence.*;

/**
 * FR-07, FR-12: Client entity mapped to 'clients' table.
 */
@Entity
@Table(name = "clients")
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "client_id")
    private Long clientId;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "phone", length = 50)
    private String phone;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "is_risky", nullable = false)
    private boolean isRisky;

    @Column(name = "risk_reason", length = 255)
    private String riskReason;

    @Column(name = "hotel_id")
    private Long hotelId;

    public Client() {
        this.isRisky = false;
    }

    public Client(Long clientId, String fullName, String email, String phone, String address) {
        this.clientId = clientId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.isRisky = false;
    }

    public void markAsRisky() {
        this.isRisky = true;
        this.riskReason = "Marked as risky by staff";
    }

    public void markAsRisky(String reason) {
        this.isRisky = true;
        this.riskReason = reason;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public boolean isRisky() {
        return isRisky;
    }

    public void setRisky(boolean risky) {
        isRisky = risky;
    }

    public String getRiskReason() {
        return riskReason;
    }

    public void setRiskReason(String riskReason) {
        this.riskReason = riskReason;
    }

    public Long getHotelId() {
        return hotelId;
    }

    public void setHotelId(Long hotelId) {
        this.hotelId = hotelId;
    }

    @Override
    public String toString() {
        String idPart = clientId != null ? "#" + clientId + " - " : "";
        String riskPart = isRisky ? " [RISKY]" : "";
        return idPart + (fullName != null ? fullName : "Client") + riskPart;
    }
}
