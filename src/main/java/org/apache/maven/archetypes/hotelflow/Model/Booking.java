package org.apache.maven.archetypes.hotelflow.Model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * FR-09, FR-10, FR-11: Booking entity mapped to 'bookings' table.
 */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "booking_number", nullable = false, unique = true, length = 50)
    private String bookingNumber;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "receptionist_id")
    private Long receptionistId;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_type", length = 50)
    private BookingType bookingType;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancellation_type", length = 50)
    private CancellationType cancellationType;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BookingStatus status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public Booking() {
        this.status = BookingStatus.CONFIRMED;
        this.bookingType = BookingType.STANDARD;
        this.cancellationType = CancellationType.FREE;
        this.createdAt = LocalDateTime.now();
    }

    public Booking(Long bookingId, String bookingNumber, Long clientId, Long roomId,
                   Long receptionistId, BookingType bookingType, CancellationType cancellationType,
                   LocalDate startDate, LocalDate endDate) {
        this.bookingId = bookingId;
        this.bookingNumber = bookingNumber;
        this.clientId = clientId;
        this.roomId = roomId;
        this.receptionistId = receptionistId;
        this.bookingType = bookingType;
        this.cancellationType = cancellationType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = BookingStatus.CONFIRMED;
        this.createdAt = LocalDateTime.now();
    }

    public boolean checkAvailability() {
        return this.startDate != null && this.endDate != null && this.endDate.isAfter(this.startDate);
    }

    public boolean conflictsWith(Long targetRoomId, LocalDate targetStart, LocalDate targetEnd) {
        if (this.status == BookingStatus.CANCELLED) {
            return false;
        }
        if (this.roomId == null || !this.roomId.equals(targetRoomId)) {
            return false;
        }
        if (this.startDate == null || this.endDate == null || targetStart == null || targetEnd == null) {
            return false;
        }
        return targetStart.isBefore(this.endDate) && targetEnd.isAfter(this.startDate);
    }

    public void cancel(CancellationType type) {
        this.status = BookingStatus.CANCELLED;
        this.cancellationType = type;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public String getBookingNumber() {
        return bookingNumber;
    }

    public void setBookingNumber(String bookingNumber) {
        this.bookingNumber = bookingNumber;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public Long getReceptionistId() {
        return receptionistId;
    }

    public void setReceptionistId(Long receptionistId) {
        this.receptionistId = receptionistId;
    }

    public BookingType getBookingType() {
        return bookingType;
    }

    public void setBookingType(BookingType bookingType) {
        this.bookingType = bookingType;
    }

    public CancellationType getCancellationType() {
        return cancellationType;
    }

    public void setCancellationType(CancellationType cancellationType) {
        this.cancellationType = cancellationType;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
