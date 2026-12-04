package org.apache.maven.archetypes.hotelflow.Util;

import org.apache.maven.archetypes.hotelflow.Model.*;
import org.apache.maven.archetypes.hotelflow.dao.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * FR-24: Database Initializer.
 * Seeds initial database tables and sample data upon first run,
 * and maintains data persistence across application restarts (Acceptance Criteria 15).
 */
public class DatabaseInitializer {

    private static final UserDao userDao = new UserDao();
    private static final HotelDao hotelDao = new HotelDao();
    private static final RoomCategoryDao categoryDao = new RoomCategoryDao();
    private static final RoomDao roomDao = new RoomDao();
    private static final ClientDao clientDao = new ClientDao();
    private static final BookingDao bookingDao = new BookingDao();
    private static final CheckInDao checkInDao = new CheckInDao();
    private static final ServiceDao serviceDao = new ServiceDao();
    private static final ServiceUsageDao usageDao = new ServiceUsageDao();
    private static final ClientRatingDao clientRatingDao = new ClientRatingDao();
    private static final RoomRatingDao roomRatingDao = new RoomRatingDao();

    public static synchronized void seedInitialDataIfEmpty() {
        try {
            if (userDao.count() > 0) {
                System.out.println("[DatabaseInitializer] Database already contains records. Skipping initial seeding.");
                return;
            }

            System.out.println("[DatabaseInitializer] Empty database detected. Seeding initial baseline data...");

            // 1. Initial System Users (Admin, Owner, Manager, Receptionist) with hashed passwords
            String hash123 = PasswordUtil.hashPassword("123");
            User uAdmin = new User(null, "admin", hash123, "System Administrator", "admin@hotelflow.com", Role.ADMINISTRATOR);
            User uOwner = new User(null, "owner", hash123, "Alexander Vance (Owner)", "owner@hotelflow.com", Role.OWNER);
            User uManager = new User(null, "manager", hash123, "Viktor Stoyanov (Manager)", "manager@hotelflow.com", Role.MANAGER, 1L);
            User uReceptionist = new User(null, "receptionist", hash123, "Maria Petrova (Front Desk)", "receptionist@hotelflow.com", Role.RECEPTIONIST, 1L);

            userDao.save(uAdmin);
            userDao.save(uOwner);
            uManager.setCreatedByUserId(uOwner.getUserId());
            userDao.save(uManager);
            uReceptionist.setCreatedByUserId(uManager.getUserId());
            userDao.save(uReceptionist);

            // 2. Initial Hotels
            Hotel h1 = new Hotel(null, uOwner.getUserId(), uManager.getUserId(), "Grand Varna Palace", "14 Primorski Blvd, Varna", "+359 52 123456", "grand@hotelflow.bg");
            Hotel h2 = new Hotel(null, uOwner.getUserId(), null, "Black Sea Luxury Resort", "Golden Sands Resort, Varna", "+359 52 654321", "resort@hotelflow.bg");
            hotelDao.save(h1);
            hotelDao.save(h2);

            // 3. Room Categories
            RoomCategory standardCat = new RoomCategory(0, h1.getHotelId().intValue(), "Standard", "Comfortable standard room", 85.0, 2);
            RoomCategory deluxeCat = new RoomCategory(0, h1.getHotelId().intValue(), "Deluxe", "Spacious room with balcony", 130.0, 3);
            RoomCategory suiteCat = new RoomCategory(0, h1.getHotelId().intValue(), "Suite", "Luxury suite with panoramic view", 220.0, 4);
            categoryDao.save(standardCat);
            categoryDao.save(deluxeCat);
            categoryDao.save(suiteCat);

            // 4. Rooms
            Room r201 = new Room(null, h1.getHotelId(), standardCat, "201", 2, RoomStatus.AVAILABLE);
            Room r202 = new Room(null, h1.getHotelId(), standardCat, "202", 2, RoomStatus.AVAILABLE);
            Room r203 = new Room(null, h1.getHotelId(), standardCat, "203", 2, RoomStatus.AVAILABLE);
            Room r204 = new Room(null, h1.getHotelId(), deluxeCat, "204", 2, RoomStatus.AVAILABLE);
            Room r301 = new Room(null, h1.getHotelId(), deluxeCat, "301", 3, RoomStatus.AVAILABLE);
            Room r302 = new Room(null, h1.getHotelId(), deluxeCat, "302", 3, RoomStatus.AVAILABLE);
            Room r305 = new Room(null, h1.getHotelId(), suiteCat, "305", 3, RoomStatus.AVAILABLE);
            roomDao.save(r201);
            roomDao.save(r202);
            roomDao.save(r203);
            roomDao.save(r204);
            roomDao.save(r301);
            roomDao.save(r302);
            roomDao.save(r305);

            // 5. Clients (scoped to Hotel 1)
            Client c1 = new Client(null, "Alexander Schmidt", "alex.schmidt@gmail.com", "+49 170 1234567", "Berlin, Germany");
            c1.setHotelId(h1.getHotelId());
            Client c2 = new Client(null, "Elena Popova", "elena.popova@mail.bg", "+359 88 7654321", "Sofia, Bulgaria");
            c2.setHotelId(h1.getHotelId());
            Client c3 = new Client(null, "Marcus Vance", "marcus.vance@yahoo.com", "+44 7911 123456", "London, UK");
            c3.markAsRisky("Late cancellation fee unpaid & noise complaints");
            c3.setHotelId(h1.getHotelId());
            Client c4 = new Client(null, "Sophia Rossi", "sophia.rossi@outlook.it", "+39 06 6987123", "Rome, Italy");
            c4.setHotelId(h1.getHotelId());
            clientDao.save(c1);
            clientDao.save(c2);
            clientDao.save(c3);
            clientDao.save(c4);

            // 6. Bookings
            Booking b1 = new Booking(null, "BK-2026-001", c1.getClientId(), r201.getRoomId(), uReceptionist.getUserId(),
                    BookingType.STANDARD, CancellationType.FREE, LocalDate.now(), LocalDate.now().plusDays(3));
            b1.setStatus(BookingStatus.CONFIRMED);

            Booking b2 = new Booking(null, "BK-2026-002", c2.getClientId(), r204.getRoomId(), uReceptionist.getUserId(),
                    BookingType.VIP, CancellationType.NON_REFUNDABLE, LocalDate.now().plusDays(1), LocalDate.now().plusDays(5));
            b2.setStatus(BookingStatus.CONFIRMED);

            Booking b3 = new Booking(null, "BK-2026-003", c4.getClientId(), r305.getRoomId(), uReceptionist.getUserId(),
                    BookingType.CORPORATE, CancellationType.PARTIAL_REFUND, LocalDate.now().minusDays(2), LocalDate.now().plusDays(1));
            b3.setStatus(BookingStatus.CHECKED_IN);

            bookingDao.save(b1);
            bookingDao.save(b2);
            bookingDao.save(b3);

            // 7. CheckIn
            CheckIn chk1 = new CheckIn(null, b3.getBookingId(), LocalDateTime.now().minusDays(2), null, CheckInStatus.CHECKED_IN);
            checkInDao.save(chk1);

            // 8. Services
            Service s1 = new Service(null, h1.getHotelId(), "Thermal Spa & Massage", "Full body thermal spa and hot stone relaxation massage", new BigDecimal("45.00"), Season.ALL_YEAR);
            Service s2 = new Service(null, h1.getHotelId(), "Outdoor Infinity Pool & Bar", "Access to heated outdoor infinity pool and cocktails", new BigDecimal("25.00"), Season.SUMMER);
            Service s3 = new Service(null, h1.getHotelId(), "Ski Gear & Mountain Shuttle", "Full ski/snowboard equipment and mountain slope shuttle", new BigDecimal("60.00"), Season.WINTER);
            Service s4 = new Service(null, h1.getHotelId(), "Buffet Breakfast Premium", "Continental & English open buffet with fresh organic beverages", new BigDecimal("18.00"), Season.ALL_YEAR);
            Service s5 = new Service(null, h1.getHotelId(), "Airport VIP Transfer", "Private luxury two-way airport transfer service", new BigDecimal("50.00"), Season.ALL_YEAR);
            Service s6 = new Service(null, h1.getHotelId(), "Autumn Forest Guided Tour", "Mountain guided hiking, photography and local wine tasting", new BigDecimal("35.00"), Season.AUTUMN);
            serviceDao.save(s1);
            serviceDao.save(s2);
            serviceDao.save(s3);
            serviceDao.save(s4);
            serviceDao.save(s5);
            serviceDao.save(s6);

            // 9. Service Usages
            ServiceUsage u1 = new ServiceUsage(null, s1.getServiceId(), c1.getClientId(), 2, s1.getPrice());
            ServiceUsage u2 = new ServiceUsage(null, s4.getServiceId(), c4.getClientId(), 3, s4.getPrice());
            ServiceUsage u3 = new ServiceUsage(null, s5.getServiceId(), c2.getClientId(), 1, s5.getPrice());
            usageDao.save(u1);
            usageDao.save(u2);
            usageDao.save(u3);

            // 10. Ratings
            ClientRating cr1 = new ClientRating(null, c1.getClientId(), h1.getHotelId(), 5, "Model guest, respectful behavior and on-time checkout.");
            ClientRating cr2 = new ClientRating(null, c4.getClientId(), h1.getHotelId(), 4, "Pleasant guest, frequent user of breakfast service.");
            clientRatingDao.save(cr1);
            clientRatingDao.save(cr2);

            RoomRating rr1 = new RoomRating(null, r201.getRoomId(), 5, "Spotless standard room condition, all fixtures functional.");
            RoomRating rr2 = new RoomRating(null, r305.getRoomId(), 4, "Deluxe suite view in great shape, jacuzzi cleaned and inspected.");
            roomRatingDao.save(rr1);
            roomRatingDao.save(rr2);

            System.out.println("[DatabaseInitializer] Initial baseline data successfully persisted to database.");
        } catch (Exception e) {
            System.err.println("[DatabaseInitializer] Warning: could not seed data automatically: " + e.getMessage());
        }
    }
}
