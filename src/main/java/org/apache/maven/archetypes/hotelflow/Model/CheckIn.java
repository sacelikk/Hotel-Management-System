package org.apache.maven.archetypes.hotelflow.Model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * FR-15 & FR-18: Check-in records entity mapped to 'check_ins' table.
 * Stores arrival/departure timestamps, status, and registration form content.
 */
@Entity
@Table(name = "check_ins")
public class CheckIn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "check_in_id")
    private Long checkInId;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "actual_check_in_time")
    private LocalDateTime actualCheckInTime;

    @Column(name = "actual_check_out_time")
    private LocalDateTime actualCheckOutTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private CheckInStatus status;

    @Column(name = "form_content", length = 500)
    private String formContent;

    public CheckIn() {
        this.status = CheckInStatus.CHECKED_IN;
        this.formContent = "ID Verified | Guest Registration Form Signed | Keycard Issued";
    }

    public CheckIn(Long checkInId, Long bookingId, LocalDateTime actualCheckInTime, LocalDateTime actualCheckOutTime, CheckInStatus status) {
        this(checkInId, bookingId, actualCheckInTime, actualCheckOutTime, status,
                "ID Verified | Guest Registration Form Signed | Keycard Issued");
    }

    public CheckIn(Long checkInId, Long bookingId, LocalDateTime actualCheckInTime, LocalDateTime actualCheckOutTime,
                   CheckInStatus status, String formContent) {
        this.checkInId = checkInId;
        this.bookingId = bookingId;
        this.actualCheckInTime = actualCheckInTime;
        this.actualCheckOutTime = actualCheckOutTime;
        this.status = status;
        this.formContent = (formContent != null && !formContent.isBlank())
                ? formContent
                : "ID Verified | Guest Registration Form Signed | Keycard Issued";
    }

    public void registerCheckIn() {
        this.actualCheckInTime = LocalDateTime.now();
        this.status = CheckInStatus.CHECKED_IN;
    }

    public void registerCheckOut() {
        this.actualCheckOutTime = LocalDateTime.now();
        this.status = CheckInStatus.CHECKED_OUT;
    }

    public Long getCheckInId() {
        return checkInId;
    }

    public void setCheckInId(Long checkInId) {
        this.checkInId = checkInId;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public LocalDateTime getActualCheckInTime() {
        return actualCheckInTime;
    }

    public void setActualCheckInTime(LocalDateTime actualCheckInTime) {
        this.actualCheckInTime = actualCheckInTime;
    }

    public LocalDateTime getActualCheckOutTime() {
        return actualCheckOutTime;
    }

    public void setActualCheckOutTime(LocalDateTime actualCheckOutTime) {
        this.actualCheckOutTime = actualCheckOutTime;
    }

    public CheckInStatus getStatus() {
        return status;
    }

    public void setStatus(CheckInStatus status) {
        this.status = status;
    }

    public String getFormContent() {
        return formContent;
    }

    public void setFormContent(String formContent) {
        this.formContent = formContent;
    }
}
