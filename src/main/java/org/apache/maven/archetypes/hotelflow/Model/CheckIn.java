package org.apache.maven.archetypes.hotelflow.Model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * FR-15: Check-in records entity mapped to 'check_ins' table.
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

    public CheckIn() {
        this.status = CheckInStatus.CHECKED_IN;
    }

    public CheckIn(Long checkInId, Long bookingId, LocalDateTime actualCheckInTime, LocalDateTime actualCheckOutTime, CheckInStatus status) {
        this.checkInId = checkInId;
        this.bookingId = bookingId;
        this.actualCheckInTime = actualCheckInTime;
        this.actualCheckOutTime = actualCheckOutTime;
        this.status = status;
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
}
