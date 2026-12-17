package org.apache.maven.archetypes.hotelflow.Util;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.apache.maven.archetypes.hotelflow.Model.*;
import org.apache.maven.archetypes.hotelflow.dao.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * FR-24: DataStore backed by Hibernate/JPA Data Access Objects.
 * Maintains responsive JavaFX ObservableLists while persisting creations,
 * updates, cancellations, and deletions into the database across restarts.
 */
public class DataStore {

    private static DataStore instance;

    private final ObservableList<Booking> bookings = FXCollections.observableArrayList();
    private final ObservableList<CheckIn> checkIns = FXCollections.observableArrayList();
    private final ObservableList<Client> clients = FXCollections.observableArrayList();
    private final ObservableList<Room> rooms = FXCollections.observableArrayList();
    private final ObservableList<Service> services = FXCollections.observableArrayList();
    private final ObservableList<ServiceUsage> serviceUsages = FXCollections.observableArrayList();
    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final ObservableList<Hotel> hotels = FXCollections.observableArrayList();
    private final ObservableList<RoomCategory> roomCategories = FXCollections.observableArrayList();
    private final ObservableList<ClientRating> clientRatings = FXCollections.observableArrayList();
    private final ObservableList<RoomRating> roomRatings = FXCollections.observableArrayList();
    private final ObservableList<Notification> notifications = FXCollections.observableArrayList();

    private final UserDao userDao = new UserDao();
    private final HotelDao hotelDao = new HotelDao();
    private final RoomCategoryDao categoryDao = new RoomCategoryDao();
    private final RoomDao roomDao = new RoomDao();
    private final ClientDao clientDao = new ClientDao();
    private final BookingDao bookingDao = new BookingDao();
    private final CheckInDao checkInDao = new CheckInDao();
    private final ServiceDao serviceDao = new ServiceDao();
    private final ServiceUsageDao usageDao = new ServiceUsageDao();
    private final ClientRatingDao clientRatingDao = new ClientRatingDao();
    private final RoomRatingDao roomRatingDao = new RoomRatingDao();
    private final NotificationDao notificationDao = new NotificationDao();

    /**
     * When true, mutations synchronize directly with Hibernate/JPA DAOs.
     * Set to false during resetToDefault() for fast isolated in-memory unit tests.
     */
    private boolean persistenceEnabled = true;

    private DataStore() {
        loadData();
    }

    public static synchronized DataStore getInstance() {
        if (instance == null) {
            instance = new DataStore();
        }
        return instance;
    }

    public boolean isPersistenceEnabled() {
        return persistenceEnabled;
    }

    public void setPersistenceEnabled(boolean persistenceEnabled) {
        this.persistenceEnabled = persistenceEnabled;
    }

    public synchronized void resetToDefault() {
        this.persistenceEnabled = false;
        clearAllLists();
        initSampleData();
    }

    private void clearAllLists() {
        bookings.clear();
        checkIns.clear();
        clients.clear();
        rooms.clear();
        services.clear();
        serviceUsages.clear();
        users.clear();
        hotels.clear();
        roomCategories.clear();
        clientRatings.clear();
        roomRatings.clear();
        notifications.clear();
    }

    public synchronized void loadData() {
        this.persistenceEnabled = true;
        try {
            DatabaseInitializer.seedInitialDataIfEmpty();

            List<User> dbUsers = userDao.findAll();
            List<Hotel> dbHotels = hotelDao.findAll();
            List<RoomCategory> dbCats = categoryDao.findAll();
            List<Room> dbRooms = roomDao.findAll();
            List<Client> dbClients = clientDao.findAll();
            List<Booking> dbBookings = bookingDao.findAll();
            List<CheckIn> dbCheckIns = checkInDao.findAll();
            List<Service> dbServices = serviceDao.findAll();
            List<ServiceUsage> dbUsages = usageDao.findAll();
            List<ClientRating> dbClientRatings = clientRatingDao.findAll();
            List<RoomRating> dbRoomRatings = roomRatingDao.findAll();
            List<Notification> dbNotifs = notificationDao.findAll();

            if (!dbUsers.isEmpty()) {
                clearAllLists();
                users.addAll(dbUsers);
                hotels.addAll(dbHotels);
                roomCategories.addAll(dbCats);
                rooms.addAll(dbRooms);
                clients.addAll(dbClients);
                bookings.addAll(dbBookings);
                checkIns.addAll(dbCheckIns);
                services.addAll(dbServices);
                serviceUsages.addAll(dbUsages);
                clientRatings.addAll(dbClientRatings);
                roomRatings.addAll(dbRoomRatings);
                notifications.addAll(dbNotifs);
                syncRoomStatuses();
                refreshExpiringNotifications();
                ActivityLogger.logInfo("DATASTORE_LOAD", "Loaded database state (" + users.size() + " users, "
                        + hotels.size() + " hotels, " + rooms.size() + " rooms, " + bookings.size() + " bookings).");
                return;
            }
        } catch (Exception e) {
            ActivityLogger.logError("DATASTORE_LOAD", "Could not load from database, initializing sample data", e);
        }

        // Fallback: in-memory sample initialization
        this.persistenceEnabled = false;
        clearAllLists();
        initSampleData();
    }

    private void initSampleData() {
        // 1. Ortak Müşteriler (Hotel 1'e ait başlangıç kayıtları)
        Client c1 = new Client(101L, "Alexander Schmidt", "alex.schmidt@gmail.com", "+49 170 1234567", "Berlin, Germany");
        c1.setHotelId(1L);
        Client c2 = new Client(102L, "Elena Popova", "elena.popova@mail.bg", "+359 88 7654321", "Sofia, Bulgaria");
        c2.setHotelId(1L);
        Client c3 = new Client(103L, "Marcus Vance", "marcus.vance@yahoo.com", "+44 7911 123456", "London, UK");
        c3.markAsRisky("Late cancellation fee unpaid & noise complaints");
        c3.setHotelId(1L);
        Client c4 = new Client(104L, "Sophia Rossi", "sophia.rossi@outlook.it", "+39 06 6987123", "Rome, Italy");
        c4.setHotelId(1L);
        clients.addAll(c1, c2, c3, c4);

        // 2. Ortak Oda Kategorileri ve Odalar
        RoomCategory standardCat = new RoomCategory(1, 1, "Standard", "Comfortable standard room", 85.0, 2);
        RoomCategory deluxeCat = new RoomCategory(2, 1, "Deluxe", "Spacious room with balcony", 130.0, 3);
        RoomCategory suiteCat = new RoomCategory(3, 1, "Suite", "Luxury suite with panoramic view", 220.0, 4);
        roomCategories.addAll(standardCat, deluxeCat, suiteCat);

        Room r201 = new Room(201L, 1L, standardCat, "201", 2, RoomStatus.AVAILABLE);
        Room r202 = new Room(202L, 1L, standardCat, "202", 2, RoomStatus.AVAILABLE);
        Room r203 = new Room(203L, 1L, standardCat, "203", 2, RoomStatus.AVAILABLE);
        Room r204 = new Room(204L, 1L, deluxeCat, "204", 2, RoomStatus.AVAILABLE);
        Room r301 = new Room(301L, 1L, deluxeCat, "301", 3, RoomStatus.AVAILABLE);
        Room r302 = new Room(302L, 1L, deluxeCat, "302", 3, RoomStatus.AVAILABLE);
        Room r305 = new Room(305L, 1L, suiteCat, "305", 3, RoomStatus.AVAILABLE);
        rooms.addAll(r201, r202, r203, r204, r301, r302, r305);

        // 3. Ortak Rezervasyonlar
        Booking b1 = new Booking(1L, "BK-2026-001", 101L, 201L, 4L, BookingType.STANDARD, CancellationType.FREE, LocalDate.now(), LocalDate.now().plusDays(3));
        b1.setStatus(BookingStatus.CONFIRMED);

        Booking b2 = new Booking(2L, "BK-2026-002", 102L, 204L, 4L, BookingType.VIP, CancellationType.NON_REFUNDABLE, LocalDate.now().plusDays(1), LocalDate.now().plusDays(5));
        b2.setStatus(BookingStatus.CONFIRMED);

        Booking b3 = new Booking(3L, "BK-2026-003", 104L, 305L, 4L, BookingType.CORPORATE, CancellationType.PARTIAL_REFUND, LocalDate.now().minusDays(2), LocalDate.now().plusDays(1));
        b3.setStatus(BookingStatus.CHECKED_IN);
        bookings.addAll(b1, b2, b3);

        // 4. Ortak Fiili Check-In Kaydı
        CheckIn chk1 = new CheckIn(1L, 3L, LocalDateTime.now().minusDays(2), null, CheckInStatus.CHECKED_IN);
        checkIns.add(chk1);

        // 5. Odaların doluluk durumlarını senkronize et
        syncRoomStatuses();

        // 6. Ortak Sezonluk Ek Hizmetler (FR-13)
        Service s1 = new Service(1L, 1L, "Thermal Spa & Massage", "Full body thermal spa and hot stone relaxation massage", new java.math.BigDecimal("45.00"), Season.ALL_YEAR);
        Service s2 = new Service(2L, 1L, "Outdoor Infinity Pool & Bar", "Access to heated outdoor infinity pool and cocktails", new java.math.BigDecimal("25.00"), Season.SUMMER);
        Service s3 = new Service(3L, 1L, "Ski Gear & Mountain Shuttle", "Full ski/snowboard equipment and mountain slope shuttle", new java.math.BigDecimal("60.00"), Season.WINTER);
        Service s4 = new Service(4L, 1L, "Buffet Breakfast Premium", "Continental & English open buffet with fresh organic beverages", new java.math.BigDecimal("18.00"), Season.ALL_YEAR);
        Service s5 = new Service(5L, 1L, "Airport VIP Transfer", "Private luxury two-way airport transfer service", new java.math.BigDecimal("50.00"), Season.ALL_YEAR);
        Service s6 = new Service(6L, 1L, "Autumn Forest Guided Tour", "Mountain guided hiking, photography and local wine tasting", new java.math.BigDecimal("35.00"), Season.AUTUMN);
        services.addAll(s1, s2, s3, s4, s5, s6);

        // 7. Ortak Hizmet Kullanımları
        ServiceUsage u1 = new ServiceUsage(1L, 1L, 101L, 2, new java.math.BigDecimal("45.00"));
        ServiceUsage u2 = new ServiceUsage(2L, 4L, 104L, 3, new java.math.BigDecimal("18.00"));
        ServiceUsage u3 = new ServiceUsage(3L, 5L, 102L, 1, new java.math.BigDecimal("50.00"));
        serviceUsages.addAll(u1, u2, u3);

        // 8. Sistem Kullanıcıları
        User uAdmin = new User(1L, "admin", "123", "System Administrator", "admin@hotelflow.com", Role.ADMINISTRATOR);
        User uOwner = new User(2L, "owner", "123", "Alexander Vance (Owner)", "owner@hotelflow.com", Role.OWNER);
        User uManager = new User(3L, "manager", "123", "Viktor Stoyanov (Manager)", "manager@hotelflow.com", Role.MANAGER, 1L);
        uManager.setCreatedByUserId(2L);
        User uReceptionist = new User(4L, "receptionist", "123", "Maria Petrova (Front Desk)", "receptionist@hotelflow.com", Role.RECEPTIONIST, 1L);
        uReceptionist.setCreatedByUserId(3L);
        users.addAll(uAdmin, uOwner, uManager, uReceptionist);

        // 9. Sistem Otelleri
        Hotel h1 = new Hotel(1L, 2L, 3L, "Grand Varna Palace", "14 Primorski Blvd, Varna", "+359 52 123456", "grand@hotelflow.bg");
        Hotel h2 = new Hotel(2L, 2L, null, "Black Sea Luxury Resort", "Golden Sands Resort, Varna", "+359 52 654321", "resort@hotelflow.bg");
        hotels.addAll(h1, h2);

        // 10. Müşteri & Oda Puanları
        ClientRating cr1 = new ClientRating(1L, 101L, 1L, 5, "Model guest, respectful behavior and on-time checkout.");
        ClientRating cr2 = new ClientRating(2L, 104L, 1L, 4, "Pleasant guest, frequent user of breakfast service.");
        clientRatings.addAll(cr1, cr2);

        RoomRating rr1 = new RoomRating(1L, 201L, 5, "Spotless standard room condition, all fixtures functional.");
        RoomRating rr2 = new RoomRating(2L, 305L, 4, "Deluxe suite view in great shape, jacuzzi cleaned and inspected.");
        roomRatings.addAll(rr1, rr2);

        // 11. Bildirimler
        refreshExpiringNotifications();
    }

    public ObservableList<Booking> getBookings() {
        return bookings;
    }

    public ObservableList<CheckIn> getCheckIns() {
        return checkIns;
    }

    public ObservableList<Client> getClients() {
        return clients;
    }

    public ObservableList<Room> getRooms() {
        return rooms;
    }

    public Booking findBookingById(Long id) {
        if (id == null) return null;
        return bookings.stream()
                .filter(b -> b.getBookingId() != null && b.getBookingId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public Client findClientById(Long id) {
        if (id == null) return null;
        return clients.stream()
                .filter(c -> c.getClientId() != null && c.getClientId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public Room findRoomById(Long id) {
        if (id == null) return null;
        return rooms.stream()
                .filter(r -> r.getRoomId() != null && r.getRoomId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public Room findRoomByNumber(String roomNumber) {
        if (roomNumber == null) return null;
        return rooms.stream()
                .filter(r -> r.getRoomNumber() != null && r.getRoomNumber().equalsIgnoreCase(roomNumber.trim()))
                .findFirst()
                .orElse(null);
    }

    // ==========================================
    // Clients CRUD
    // ==========================================

    public void addClient(Client client) {
        if (client == null) return;
        if (persistenceEnabled) {
            try {
                if (client.getClientId() != null) {
                    client.setClientId(null);
                }
                clientDao.save(client);
            } catch (Exception e) {
                ActivityLogger.logError("CLIENT_CREATE", "Failed to persist client " + client.getFullName(), e);
            }
        } else if (client.getClientId() == null) {
            long maxId = clients.stream().mapToLong(c -> c.getClientId() != null ? c.getClientId() : 0L).max().orElse(100L);
            client.setClientId(Math.max(100L, maxId) + 1);
        }
        if (!this.clients.contains(client)) {
            this.clients.add(client);
        }
        ActivityLogger.logInfo("CLIENT_CREATE", "Registered client #" + client.getClientId() + " (" + client.getFullName() + ")");
    }

    public void updateClient(Client client) {
        if (client == null) return;
        if (persistenceEnabled && client.getClientId() != null) {
            try {
                clientDao.update(client);
            } catch (Exception e) {
                ActivityLogger.logError("CLIENT_UPDATE", "Failed to update client #" + client.getClientId(), e);
            }
        }
        ActivityLogger.logInfo("CLIENT_UPDATE", "Updated client #" + client.getClientId() + " (" + client.getFullName() + ", risky=" + client.isRisky() + ")");
    }

    // ==========================================
    // Rooms CRUD
    // ==========================================

    public void addRoom(Room room) {
        if (room == null) return;
        if (persistenceEnabled) {
            try {
                if (room.getRoomId() != null) {
                    room.setRoomId(null);
                }
                roomDao.save(room);
            } catch (Exception e) {
                ActivityLogger.logError("ROOM_CREATE", "Failed to persist room #" + room.getRoomNumber(), e);
            }
        } else if (room.getRoomId() == null) {
            long maxId = rooms.stream().mapToLong(r -> r.getRoomId() != null ? r.getRoomId() : 0L).max().orElse(100L);
            room.setRoomId(maxId + 1);
        }
        if (!this.rooms.contains(room)) {
            this.rooms.add(room);
        }
        ActivityLogger.logInfo("ROOM_CREATE", "Added room #" + room.getRoomNumber() + " (ID=" + room.getRoomId() + ")");
    }

    public void updateRoom(Room room) {
        if (room == null) return;
        if (persistenceEnabled && room.getRoomId() != null) {
            try {
                roomDao.update(room);
            } catch (Exception e) {
                ActivityLogger.logError("ROOM_UPDATE", "Failed to update room #" + room.getRoomNumber(), e);
            }
        }
        ActivityLogger.logInfo("ROOM_UPDATE", "Updated room #" + room.getRoomNumber() + " status=" + room.getRoomStatus());
    }

    // ==========================================
    // Bookings & Check-Ins CRUD
    // ==========================================

    public void addBooking(Booking booking) {
        if (booking == null) return;
        if (booking.getBookingNumber() == null || booking.getBookingNumber().isBlank()) {
            long nextSeq = bookings.size() + 1;
            String candidate = String.format("BK-%d-%03d", LocalDate.now().getYear(), nextSeq);
            while (isBookingNumberTaken(candidate)) {
                nextSeq++;
                candidate = String.format("BK-%d-%03d", LocalDate.now().getYear(), nextSeq);
            }
            booking.setBookingNumber(candidate);
        }

        if (persistenceEnabled) {
            try {
                if (booking.getBookingId() != null) {
                    booking.setBookingId(null);
                }
                bookingDao.save(booking);
            } catch (Exception e) {
                ActivityLogger.logError("BOOKING_CREATE", "Failed to persist booking " + booking.getBookingNumber(), e);
            }
        } else if (booking.getBookingId() == null) {
            long maxId = bookings.stream().mapToLong(b -> b.getBookingId() != null ? b.getBookingId() : 0L).max().orElse(0L);
            booking.setBookingId(maxId + 1);
        }

        if (!this.bookings.contains(booking)) {
            this.bookings.add(booking);
        }
        syncRoomStatuses();
        refreshExpiringNotifications();
        ActivityLogger.logInfo("BOOKING_CREATE", "Created booking " + booking.getBookingNumber()
                + " for client #" + booking.getClientId() + ", room #" + booking.getRoomId());
    }

    private boolean isBookingNumberTaken(String bookingNumber) {
        return bookings.stream().anyMatch(b -> bookingNumber.equalsIgnoreCase(b.getBookingNumber()));
    }

    public boolean cancelBooking(Booking booking, CancellationType cancellationType) {
        if (booking == null || booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            return false;
        }
        booking.cancel(cancellationType != null ? cancellationType : CancellationType.FREE);
        if (persistenceEnabled && booking.getBookingId() != null) {
            try {
                bookingDao.update(booking);
            } catch (Exception e) {
                ActivityLogger.logError("BOOKING_CANCEL", "Failed to persist cancellation for " + booking.getBookingNumber(), e);
            }
        }

        checkIns.stream()
                .filter(c -> c.getBookingId() != null && c.getBookingId().equals(booking.getBookingId())
                        && c.getStatus() == CheckInStatus.CHECKED_IN)
                .findFirst()
                .ifPresent(c -> {
                    c.setStatus(CheckInStatus.CHECKED_OUT);
                    c.setActualCheckOutTime(LocalDateTime.now());
                    if (persistenceEnabled && c.getCheckInId() != null) {
                        try {
                            checkInDao.update(c);
                        } catch (Exception e) {
                            ActivityLogger.logError("CHECKIN_UPDATE", "Failed to update check-in on cancel", e);
                        }
                    }
                });

        syncRoomStatuses();
        ActivityLogger.logInfo("BOOKING_CANCEL", "Cancelled booking " + booking.getBookingNumber() + " (" + booking.getCancellationType() + ")");
        return true;
    }

    public void addCheckIn(CheckIn checkIn) {
        if (checkIn == null) return;
        if (persistenceEnabled) {
            try {
                if (checkIn.getCheckInId() != null) {
                    checkIn.setCheckInId(null);
                }
                checkInDao.save(checkIn);
            } catch (Exception e) {
                ActivityLogger.logError("CHECKIN_CREATE", "Failed to persist check-in", e);
            }
        }
        if (!this.checkIns.contains(checkIn)) {
            this.checkIns.add(checkIn);
        }
        syncRoomStatuses();
    }

    public synchronized void syncRoomStatuses() {
        for (Room room : rooms) {
            if (room.getRoomStatus() == RoomStatus.MAINTENANCE) {
                continue;
            }

            boolean isOccupied = bookings.stream()
                    .filter(b -> b.getRoomId() != null && b.getRoomId().equals(room.getRoomId()))
                    .anyMatch(b -> b.getStatus() == BookingStatus.CHECKED_IN || b.getStatus() == BookingStatus.CONFIRMED);

            RoomStatus target = isOccupied ? RoomStatus.OCCUPIED : RoomStatus.AVAILABLE;
            if (room.getRoomStatus() != target) {
                room.updateStatus(target);
                if (persistenceEnabled && room.getRoomId() != null) {
                    try {
                        roomDao.update(room);
                    } catch (Exception ignored) {}
                }
            }
        }
    }

    public CheckIn performCheckIn(Long bookingId) {
        return performCheckIn(bookingId, null);
    }

    public CheckIn performCheckIn(Long bookingId, String formContent) {
        if (bookingId == null) return null;
        Booking booking = findBookingById(bookingId);
        if (booking == null || booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            return null;
        }

        boolean alreadyActive = checkIns.stream()
                .anyMatch(c -> c.getBookingId() != null && c.getBookingId().equals(bookingId)
                        && c.getStatus() == CheckInStatus.CHECKED_IN);
        if (alreadyActive) {
            return null;
        }

        booking.setStatus(BookingStatus.CHECKED_IN);
        if (persistenceEnabled && booking.getBookingId() != null) {
            try {
                bookingDao.update(booking);
            } catch (Exception e) {
                ActivityLogger.logError("CHECKIN_PERFORM", "Failed to update booking status", e);
            }
        }

        CheckIn checkIn;
        if (persistenceEnabled) {
            checkIn = new CheckIn(null, bookingId, LocalDateTime.now(), null, CheckInStatus.CHECKED_IN, formContent);
            try {
                checkInDao.save(checkIn);
            } catch (Exception e) {
                ActivityLogger.logError("CHECKIN_PERFORM", "Failed to persist CheckIn record", e);
            }
        } else {
            long maxId = checkIns.stream()
                    .mapToLong(c -> c.getCheckInId() != null ? c.getCheckInId() : 0L)
                    .max()
                    .orElse(0L);
            checkIn = new CheckIn(maxId + 1, bookingId, LocalDateTime.now(), null, CheckInStatus.CHECKED_IN, formContent);
        }

        checkIns.add(checkIn);
        syncRoomStatuses();
        ActivityLogger.logInfo("CHECKIN_PERFORM", "Check-in #" + checkIn.getCheckInId() + " completed for booking " + booking.getBookingNumber());
        return checkIn;
    }

    public boolean performCheckOut(Long checkInId) {
        if (checkInId == null) return false;
        CheckIn checkIn = checkIns.stream()
                .filter(c -> c.getCheckInId() != null && c.getCheckInId().equals(checkInId))
                .findFirst()
                .orElse(null);
        if (checkIn == null || checkIn.getStatus() == CheckInStatus.CHECKED_OUT) {
            return false;
        }

        checkIn.setActualCheckOutTime(LocalDateTime.now());
        checkIn.setStatus(CheckInStatus.CHECKED_OUT);
        if (persistenceEnabled && checkIn.getCheckInId() != null) {
            try {
                checkInDao.update(checkIn);
            } catch (Exception e) {
                ActivityLogger.logError("CHECKOUT_PERFORM", "Failed to persist CheckOut record", e);
            }
        }

        Booking booking = findBookingById(checkIn.getBookingId());
        if (booking != null) {
            booking.setStatus(BookingStatus.COMPLETED);
            if (persistenceEnabled && booking.getBookingId() != null) {
                try {
                    bookingDao.update(booking);
                } catch (Exception e) {
                    ActivityLogger.logError("CHECKOUT_PERFORM", "Failed to update booking to COMPLETED", e);
                }
            }
        }
        syncRoomStatuses();
        ActivityLogger.logInfo("CHECKOUT_PERFORM", "Check-out completed for CheckIn #" + checkInId);
        return true;
    }

    public Booking findConflictingBooking(Long roomId, LocalDate checkIn, LocalDate checkOut, Long excludeBookingId) {
        if (roomId == null || checkIn == null || checkOut == null) {
            return null;
        }
        if (!checkOut.isAfter(checkIn)) {
            return null;
        }
        for (Booking b : bookings) {
            if (excludeBookingId != null && b.getBookingId() != null && b.getBookingId().equals(excludeBookingId)) {
                continue;
            }
            if (b.conflictsWith(roomId, checkIn, checkOut)) {
                return b;
            }
        }
        return null;
    }

    public boolean isRoomAvailable(Long roomId, LocalDate checkIn, LocalDate checkOut) {
        return isRoomAvailable(roomId, checkIn, checkOut, null);
    }

    public boolean isRoomAvailable(Long roomId, LocalDate checkIn, LocalDate checkOut, Long excludeBookingId) {
        if (roomId == null || checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            return false;
        }
        return findConflictingBooking(roomId, checkIn, checkOut, excludeBookingId) == null;
    }

    // ==========================================
    // FR-13: Seasonal Additional Services & Usages
    // ==========================================

    public ObservableList<Service> getServices() {
        return services;
    }

    public ObservableList<ServiceUsage> getServiceUsages() {
        return serviceUsages;
    }

    public Service findServiceById(Long id) {
        if (id == null) return null;
        return services.stream()
                .filter(s -> s.getServiceId() != null && s.getServiceId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public void addService(Service service) {
        if (service == null) return;
        if (persistenceEnabled) {
            try {
                if (service.getServiceId() != null) {
                    service.setServiceId(null);
                }
                serviceDao.save(service);
            } catch (Exception e) {
                ActivityLogger.logError("SERVICE_CREATE", "Failed to persist service " + service.getName(), e);
            }
        } else if (service.getServiceId() == null) {
            long maxId = services.stream().mapToLong(s -> s.getServiceId() != null ? s.getServiceId() : 0L).max().orElse(0L);
            service.setServiceId(maxId + 1);
        }
        this.services.add(service);
        ActivityLogger.logInfo("SERVICE_CREATE", "Created service '" + service.getName() + "' (" + service.getSeason() + ")");
    }

    public void addServiceUsage(ServiceUsage usage) {
        if (usage == null) return;
        if (persistenceEnabled) {
            try {
                if (usage.getUsageId() != null) {
                    usage.setUsageId(null);
                }
                usageDao.save(usage);
            } catch (Exception e) {
                ActivityLogger.logError("SERVICE_USAGE_CREATE", "Failed to persist service usage", e);
            }
        }
        this.serviceUsages.add(usage);
    }

    public boolean deleteServiceUsage(ServiceUsage usage) {
        if (usage == null) return false;
        if (persistenceEnabled && usage.getUsageId() != null) {
            try {
                usageDao.delete(usage);
            } catch (Exception e) {
                ActivityLogger.logError("SERVICE_USAGE_DELETE", "Failed to delete service usage #" + usage.getUsageId(), e);
            }
        }
        boolean removed = this.serviceUsages.remove(usage);
        if (removed) {
            ActivityLogger.logInfo("SERVICE_USAGE_DELETE", "Deleted service usage #" + usage.getUsageId());
        }
        return removed;
    }

    public ServiceUsage recordServiceUsage(Long serviceId, Long clientId, int quantity, boolean allowOutOfSeason) {
        if (serviceId == null || clientId == null || quantity <= 0) {
            return null;
        }

        Service service = findServiceById(serviceId);
        Client client = findClientById(clientId);
        if (service == null || client == null || !service.isActive()) {
            return null;
        }

        if (!allowOutOfSeason && !service.isAvailableNow()) {
            ActivityLogger.logWarning("SERVICE_USAGE_BLOCKED", "Out-of-season usage blocked for service '" + service.getName() + "'");
            return null;
        }

        ServiceUsage usage;
        if (persistenceEnabled) {
            usage = new ServiceUsage(null, serviceId, clientId, quantity, service.getPrice());
            try {
                usageDao.save(usage);
            } catch (Exception e) {
                ActivityLogger.logError("SERVICE_USAGE_CREATE", "Failed to persist service usage", e);
            }
        } else {
            long maxId = serviceUsages.stream()
                    .mapToLong(u -> u.getUsageId() != null ? u.getUsageId() : 0L)
                    .max()
                    .orElse(0L);
            usage = new ServiceUsage(maxId + 1, serviceId, clientId, quantity, service.getPrice());
        }

        serviceUsages.add(usage);
        ActivityLogger.logInfo("SERVICE_USAGE_CREATE", "Recorded usage #" + usage.getUsageId()
                + " (" + service.getName() + " x" + quantity + ") for client #" + clientId);
        return usage;
    }

    // ==========================================
    // FR-03..FR-06: Users, Hotels, Categories
    // ==========================================

    public ObservableList<User> getUsers() {
        return users;
    }

    public ObservableList<Hotel> getHotels() {
        return hotels;
    }

    public ObservableList<RoomCategory> getRoomCategories() {
        return roomCategories;
    }

    public User findUserById(Long id) {
        if (id == null) return null;
        return users.stream()
                .filter(u -> u.getUserId() != null && u.getUserId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public User findUserByUsername(String username) {
        if (username == null) return null;
        return users.stream()
                .filter(u -> u.getUsername() != null && u.getUsername().equalsIgnoreCase(username.trim()))
                .findFirst()
                .orElse(null);
    }

    public Hotel findHotelById(Long id) {
        if (id == null) return null;
        return hotels.stream()
                .filter(h -> h.getHotelId() != null && h.getHotelId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public RoomCategory findRoomCategoryById(int id) {
        return roomCategories.stream()
                .filter(rc -> rc.getRoomCategoryId() == id)
                .findFirst()
                .orElse(null);
    }

    public void addUser(User user) {
        if (user == null) return;
        // NFR-01: Ensure password is stored using secure salted SHA-256 hash when persisted
        if (user.getPasswordHash() != null && !user.getPasswordHash().contains(":")) {
            user.setPasswordHash(PasswordUtil.hashPassword(user.getPasswordHash()));
        }
        if (persistenceEnabled) {
            try {
                if (user.getUserId() != null) {
                    user.setUserId(null);
                }
                userDao.save(user);
            } catch (Exception e) {
                ActivityLogger.logError("USER_CREATE", "Failed to persist user " + user.getUsername(), e);
            }
        } else if (user.getUserId() == null) {
            long maxId = users.stream().mapToLong(u -> u.getUserId() != null ? u.getUserId() : 0L).max().orElse(0L);
            user.setUserId(maxId + 1);
        }
        this.users.add(user);
        ActivityLogger.logInfo("USER_CREATE", "Registered user '" + user.getUsername() + "' with role " + user.getRole());
    }

    public void updateUser(User user) {
        if (user == null) return;
        if (persistenceEnabled && user.getUserId() != null) {
            try {
                userDao.update(user);
            } catch (Exception e) {
                ActivityLogger.logError("USER_UPDATE", "Failed to update user " + user.getUsername(), e);
            }
        }
        ActivityLogger.logInfo("USER_UPDATE", "Updated user '" + user.getUsername() + "' (active=" + user.isActive() + ", hotelId=" + user.getHotelId() + ")");
    }

    public void addHotel(Hotel hotel) {
        if (hotel == null) return;
        if (persistenceEnabled) {
            try {
                if (hotel.getHotelId() != null) {
                    hotel.setHotelId(null);
                }
                hotelDao.save(hotel);
            } catch (Exception e) {
                ActivityLogger.logError("HOTEL_CREATE", "Failed to persist hotel " + hotel.getName(), e);
            }
        } else if (hotel.getHotelId() == null) {
            long maxId = hotels.stream().mapToLong(h -> h.getHotelId() != null ? h.getHotelId() : 0L).max().orElse(0L);
            hotel.setHotelId(maxId + 1);
        }
        this.hotels.add(hotel);
        if (hotel.getManagerId() != null) {
            assignManagerToHotel(hotel.getHotelId(), hotel.getManagerId());
        }
        ActivityLogger.logInfo("HOTEL_CREATE", "Registered hotel #" + hotel.getHotelId() + " '" + hotel.getName() + "'");
    }

    public boolean assignManagerToHotel(Long hotelId, Long managerId) {
        Hotel hotel = findHotelById(hotelId);
        if (hotel == null) return false;
        hotel.setManagerId(managerId);

        if (persistenceEnabled && hotel.getHotelId() != null) {
            try {
                hotelDao.update(hotel);
            } catch (Exception e) {
                ActivityLogger.logError("MANAGER_ASSIGN", "Failed to update hotel manager assignment", e);
            }
        }

        if (managerId != null) {
            User manager = findUserById(managerId);
            if (manager != null) {
                manager.setHotelId(hotelId);
                if (persistenceEnabled && manager.getUserId() != null) {
                    try {
                        userDao.update(manager);
                    } catch (Exception e) {
                        ActivityLogger.logError("MANAGER_ASSIGN", "Failed to update manager hotelId", e);
                    }
                }
            }
        }
        ActivityLogger.logInfo("MANAGER_ASSIGN", "Assigned manager #" + managerId + " to hotel #" + hotelId);
        return true;
    }

    public boolean updateRoomCategoryPrice(int categoryId, double newPrice) {
        RoomCategory cat = findRoomCategoryById(categoryId);
        if (cat == null || newPrice < 0) return false;

        cat.updatePrice(newPrice);
        if (persistenceEnabled) {
            try {
                categoryDao.update(cat);
            } catch (Exception e) {
                ActivityLogger.logError("PRICE_UPDATE", "Failed to update category price", e);
            }
        }

        for (Room r : rooms) {
            if (r.getRoomCategory() != null && r.getRoomCategory().getRoomCategoryId() == categoryId) {
                r.getRoomCategory().updatePrice(newPrice);
            }
        }
        ActivityLogger.logInfo("PRICE_UPDATE", "Updated room category '" + cat.getName() + "' base price to " + newPrice);
        return true;
    }

    // ==========================================
    // FR-14, FR-19, FR-22: Ratings & Notifications
    // ==========================================

    public ObservableList<ClientRating> getClientRatings() {
        return clientRatings;
    }

    public ObservableList<RoomRating> getRoomRatings() {
        return roomRatings;
    }

    public ObservableList<Notification> getNotifications() {
        return notifications;
    }

    public ClientRating addClientRating(Long clientId, Long hotelId, int score, String comment) {
        if (clientId == null || score < 1 || score > 5) return null;
        ClientRating cr;
        if (persistenceEnabled) {
            cr = new ClientRating(null, clientId, hotelId != null ? hotelId : 1L, score, comment);
            try {
                clientRatingDao.save(cr);
            } catch (Exception e) {
                ActivityLogger.logError("CLIENT_RATING", "Failed to persist client rating", e);
            }
        } else {
            long maxId = clientRatings.stream().mapToLong(r -> r.getRatingId() != null ? r.getRatingId() : 0L).max().orElse(0L);
            cr = new ClientRating(maxId + 1, clientId, hotelId != null ? hotelId : 1L, score, comment);
        }
        clientRatings.add(cr);
        ActivityLogger.logInfo("CLIENT_RATING", "Rated client #" + clientId + " with " + score + "/5");
        return cr;
    }

    public RoomRating addRoomRating(Long roomId, int score, String comment) {
        if (roomId == null || score < 1 || score > 5) return null;
        RoomRating rr;
        if (persistenceEnabled) {
            rr = new RoomRating(null, roomId, score, comment);
            try {
                roomRatingDao.save(rr);
            } catch (Exception e) {
                ActivityLogger.logError("ROOM_RATING", "Failed to persist room rating", e);
            }
        } else {
            long maxId = roomRatings.stream().mapToLong(r -> r.getRatingId() != null ? r.getRatingId() : 0L).max().orElse(0L);
            rr = new RoomRating(maxId + 1, roomId, score, comment);
        }
        roomRatings.add(rr);
        ActivityLogger.logInfo("ROOM_RATING", "Rated room #" + roomId + " with " + score + "/5");
        return rr;
    }

    public double getClientAverageRating(Long clientId) {
        if (clientId == null) return 0.0;
        return clientRatings.stream()
                .filter(r -> r.getClientId() != null && r.getClientId().equals(clientId))
                .mapToInt(ClientRating::getScore)
                .average()
                .orElse(0.0);
    }

    public double getRoomAverageRating(Long roomId) {
        if (roomId == null) return 0.0;
        return roomRatings.stream()
                .filter(r -> r.getRoomId() != null && r.getRoomId().equals(roomId))
                .mapToInt(RoomRating::getScore)
                .average()
                .orElse(0.0);
    }

    public List<Booking> getExpiringBookings(int daysThreshold) {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(daysThreshold);

        return bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.CHECKED_IN)
                .filter(b -> b.getEndDate() != null && !b.getEndDate().isBefore(today) && !b.getEndDate().isAfter(limit))
                .collect(Collectors.toList());
    }

    public void refreshExpiringNotifications() {
        List<Booking> expiring = getExpiringBookings(2);

        for (Booking b : expiring) {
            String tag = "Booking #" + b.getBookingNumber();
            boolean exists = notifications.stream().anyMatch(n -> n.getMessage() != null && n.getMessage().contains(tag));
            if (!exists) {
                Client c = findClientById(b.getClientId());
                String guestName = c != null ? c.getFullName() : "Client #" + b.getClientId();
                Room room = findRoomById(b.getRoomId());
                String roomLabel = (room != null && room.getRoomNumber() != null && !room.getRoomNumber().isBlank())
                        ? room.getRoomNumber()
                        : String.valueOf(b.getRoomId());
                String msg = "Checkout Approaching: " + tag + " (" + guestName + ", Room #" + roomLabel + ") ends on " + b.getEndDate();
                Long targetUserId = resolveNotificationUserId(b, room);
                Notification notif;
                if (persistenceEnabled) {
                    notif = new Notification(null, targetUserId, msg, NotificationType.EXPIRING_RESERVATION);
                    try {
                        notificationDao.save(notif);
                    } catch (Exception e) {
                        ActivityLogger.logError("NOTIFICATION_CREATE", "Failed to persist notification", e);
                    }
                } else {
                    long maxId = notifications.stream().mapToLong(n -> n.getNotificationId() != null ? n.getNotificationId() : 0L).max().orElse(0L);
                    notif = new Notification(maxId + 1, targetUserId != null ? targetUserId : 4L, msg, NotificationType.EXPIRING_RESERVATION);
                }
                notifications.add(notif);
            }
        }
    }

    private Long resolveNotificationUserId(Booking booking, Room room) {
        if (booking != null && booking.getReceptionistId() != null && findUserById(booking.getReceptionistId()) != null) {
            return booking.getReceptionistId();
        }
        if (room != null && room.getHotelId() != null) {
            Long hotelId = room.getHotelId();
            User hotelStaff = users.stream()
                    .filter(u -> hotelId.equals(u.getHotelId()) && (u.getRole() == Role.RECEPTIONIST || u.getRole() == Role.MANAGER))
                    .findFirst()
                    .orElse(null);
            if (hotelStaff != null) {
                return hotelStaff.getUserId();
            }
        }
        return users.stream()
                .map(User::getUserId)
                .filter(id -> id != null)
                .findFirst()
                .orElse(null);
    }

    public List<Notification> getNotificationsForUser(User currentUser) {
        if (currentUser == null || currentUser.getRole() == Role.ADMINISTRATOR) {
            return List.copyOf(notifications);
        }
        return notifications.stream()
                .filter(n -> isNotificationVisibleToUser(n, currentUser))
                .collect(Collectors.toList());
    }

    private boolean isNotificationVisibleToUser(Notification n, User currentUser) {
        if (n == null || currentUser == null) return false;
        if (currentUser.getRole() == Role.ADMINISTRATOR) return true;

        Long notifHotelId = resolveHotelIdFromNotification(n);
        if (currentUser.getRole() == Role.OWNER) {
            if (notifHotelId != null) {
                Hotel h = findHotelById(notifHotelId);
                return h != null && currentUser.getUserId() != null && currentUser.getUserId().equals(h.getOwnerId());
            }
            return currentUser.getUserId() != null && currentUser.getUserId().equals(n.getUserId());
        }

        // MANAGER and RECEPTIONIST see only their assigned hotel's notifications
        if (notifHotelId != null) {
            return currentUser.getHotelId() != null && currentUser.getHotelId().equals(notifHotelId);
        }
        return currentUser.getUserId() != null && currentUser.getUserId().equals(n.getUserId());
    }

    private Long resolveHotelIdFromNotification(Notification n) {
        if (n.getMessage() != null) {
            for (Booking b : bookings) {
                if (b.getBookingNumber() != null && n.getMessage().contains("Booking #" + b.getBookingNumber())) {
                    Room r = findRoomById(b.getRoomId());
                    if (r != null && r.getHotelId() != null) {
                        return r.getHotelId();
                    }
                }
            }
        }
        if (n.getUserId() != null) {
            User target = findUserById(n.getUserId());
            if (target != null && target.getHotelId() != null) {
                return target.getHotelId();
            }
        }
        return null;
    }

    public void markNotificationAsRead(Notification notification) {
        if (notification == null) return;
        notification.markAsRead();
        if (persistenceEnabled && notification.getNotificationId() != null) {
            try {
                notificationDao.update(notification);
            } catch (Exception e) {
                ActivityLogger.logError("NOTIFICATION_READ", "Failed to update notification #" + notification.getNotificationId(), e);
            }
        }
    }
}
