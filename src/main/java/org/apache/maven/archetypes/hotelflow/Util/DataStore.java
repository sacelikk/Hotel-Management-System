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
 * Maintains responsive JavaFX ObservableLists while persisting modifications
 * into PostgreSQL across application restarts.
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

    private DataStore() {
        loadData();
    }

    public static synchronized DataStore getInstance() {
        if (instance == null) {
            instance = new DataStore();
        }
        return instance;
    }

    public synchronized void resetToDefault() {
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
                return;
            }
        } catch (Exception e) {
            System.err.println("[DataStore] Could not load from database, initializing sample data: " + e.getMessage());
        }

        // Fallback: in-memory sample initialization
        clearAllLists();
        initSampleData();
    }

    private void initSampleData() {
        // 1. Ortak Müşteriler
        Client c1 = new Client(101L, "Alexander Schmidt", "alex.schmidt@gmail.com", "+49 170 1234567", "Berlin, Germany");
        Client c2 = new Client(102L, "Elena Popova", "elena.popova@mail.bg", "+359 88 7654321", "Sofia, Bulgaria");
        Client c3 = new Client(103L, "Marcus Vance", "marcus.vance@yahoo.com", "+44 7911 123456", "London, UK");
        c3.markAsRisky("Late cancellation fee unpaid & noise complaints");
        Client c4 = new Client(104L, "Sophia Rossi", "sophia.rossi@outlook.it", "+39 06 6987123", "Rome, Italy");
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
        User uReceptionist = new User(4L, "receptionist", "123", "Maria Petrova (Front Desk)", "receptionist@hotelflow.com", Role.RECEPTIONIST, 1L);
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

    public void addClient(Client client) {
        if (client != null) {
            try {
                if (client.getClientId() == null || client.getClientId() == 0L) {
                    clientDao.save(client);
                }
            } catch (Exception ignored) {}
            if (!this.clients.contains(client)) {
                this.clients.add(client);
            }
        }
    }

    public void addBooking(Booking booking) {
        if (booking != null) {
            try {
                if (booking.getBookingId() == null || booking.getBookingId() == 0L) {
                    bookingDao.save(booking);
                }
            } catch (Exception ignored) {}
            if (!this.bookings.contains(booking)) {
                this.bookings.add(booking);
            }
            syncRoomStatuses();
        }
    }

    public void addCheckIn(CheckIn checkIn) {
        if (checkIn != null) {
            try {
                if (checkIn.getCheckInId() == null || checkIn.getCheckInId() == 0L) {
                    checkInDao.save(checkIn);
                }
            } catch (Exception ignored) {}
            if (!this.checkIns.contains(checkIn)) {
                this.checkIns.add(checkIn);
            }
            syncRoomStatuses();
        }
    }

    public synchronized void syncRoomStatuses() {
        for (Room room : rooms) {
            if (room.getRoomStatus() == RoomStatus.MAINTENANCE) {
                continue;
            }

            boolean isOccupied = bookings.stream()
                    .filter(b -> b.getRoomId() != null &&
                            (b.getRoomId().equals(room.getRoomId()) ||
                             (room.getRoomNumber() != null && room.getRoomNumber().equals(String.valueOf(b.getRoomId())))))
                    .anyMatch(b -> b.getStatus() == BookingStatus.CHECKED_IN || b.getStatus() == BookingStatus.CONFIRMED);

            if (isOccupied) {
                room.updateStatus(RoomStatus.OCCUPIED);
            } else {
                room.updateStatus(RoomStatus.AVAILABLE);
            }
        }
    }

    public CheckIn performCheckIn(Long bookingId) {
        if (bookingId == null) return null;
        Booking booking = findBookingById(bookingId);
        if (booking == null || booking.getStatus() == BookingStatus.CANCELLED) {
            return null;
        }

        boolean alreadyActive = checkIns.stream()
                .anyMatch(c -> c.getBookingId() != null && c.getBookingId().equals(bookingId)
                        && c.getStatus() == CheckInStatus.CHECKED_IN);
        if (alreadyActive) {
            return null;
        }

        booking.setStatus(BookingStatus.CHECKED_IN);
        try {
            bookingDao.update(booking);
        } catch (Exception ignored) {}

        long maxId = checkIns.stream()
                .mapToLong(c -> c.getCheckInId() != null ? c.getCheckInId() : 0L)
                .max()
                .orElse(0L);
        long newId = maxId + 1;

        CheckIn checkIn = new CheckIn(newId, bookingId, LocalDateTime.now(), null, CheckInStatus.CHECKED_IN);
        try {
            checkInDao.save(checkIn);
        } catch (Exception ignored) {}

        checkIns.add(checkIn);
        syncRoomStatuses();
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
        try {
            checkInDao.update(checkIn);
        } catch (Exception ignored) {}

        Booking booking = findBookingById(checkIn.getBookingId());
        if (booking != null) {
            booking.setStatus(BookingStatus.COMPLETED);
            try {
                bookingDao.update(booking);
            } catch (Exception ignored) {}
        }
        syncRoomStatuses();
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
        if (service != null) {
            try {
                if (service.getServiceId() == null || service.getServiceId() == 0L) {
                    serviceDao.save(service);
                }
            } catch (Exception ignored) {}
            this.services.add(service);
        }
    }

    public void addServiceUsage(ServiceUsage usage) {
        if (usage != null) {
            try {
                if (usage.getUsageId() == null || usage.getUsageId() == 0L) {
                    usageDao.save(usage);
                }
            } catch (Exception ignored) {}
            this.serviceUsages.add(usage);
        }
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
            return null;
        }

        long maxId = serviceUsages.stream()
                .mapToLong(u -> u.getUsageId() != null ? u.getUsageId() : 0L)
                .max()
                .orElse(0L);
        long newId = maxId + 1;

        ServiceUsage usage = new ServiceUsage(newId, serviceId, clientId, quantity, service.getPrice());
        try {
            usageDao.save(usage);
        } catch (Exception ignored) {}

        serviceUsages.add(usage);
        return usage;
    }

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
        if (user != null) {
            try {
                if (user.getUserId() == null || user.getUserId() == 0L) {
                    userDao.save(user);
                }
            } catch (Exception ignored) {}
            this.users.add(user);
        }
    }

    public void addHotel(Hotel hotel) {
        if (hotel != null) {
            try {
                if (hotel.getHotelId() == null || hotel.getHotelId() == 0L) {
                    hotelDao.save(hotel);
                }
            } catch (Exception ignored) {}
            this.hotels.add(hotel);
        }
    }

    public boolean assignManagerToHotel(Long hotelId, Long managerId) {
        Hotel hotel = findHotelById(hotelId);
        if (hotel == null) return false;
        hotel.setManagerId(managerId);

        try {
            hotelDao.update(hotel);
        } catch (Exception ignored) {}

        if (managerId != null) {
            User manager = findUserById(managerId);
            if (manager != null) {
                manager.setHotelId(hotelId);
                try {
                    userDao.update(manager);
                } catch (Exception ignored) {}
            }
        }
        return true;
    }

    public boolean updateRoomCategoryPrice(int categoryId, double newPrice) {
        RoomCategory cat = findRoomCategoryById(categoryId);
        if (cat == null || newPrice < 0) return false;

        cat.updatePrice(newPrice);
        try {
            categoryDao.update(cat);
        } catch (Exception ignored) {}

        for (Room r : rooms) {
            if (r.getRoomCategory() != null && r.getRoomCategory().getRoomCategoryId() == categoryId) {
                r.getRoomCategory().updatePrice(newPrice);
                try {
                    roomDao.update(r);
                } catch (Exception ignored) {}
            }
        }
        return true;
    }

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
        long maxId = clientRatings.stream().mapToLong(r -> r.getRatingId() != null ? r.getRatingId() : 0L).max().orElse(0L);
        ClientRating cr = new ClientRating(maxId + 1, clientId, hotelId != null ? hotelId : 1L, score, comment);
        try {
            clientRatingDao.save(cr);
        } catch (Exception ignored) {}
        clientRatings.add(cr);
        return cr;
    }

    public RoomRating addRoomRating(Long roomId, int score, String comment) {
        if (roomId == null || score < 1 || score > 5) return null;
        long maxId = roomRatings.stream().mapToLong(r -> r.getRatingId() != null ? r.getRatingId() : 0L).max().orElse(0L);
        RoomRating rr = new RoomRating(maxId + 1, roomId, score, comment);
        try {
            roomRatingDao.save(rr);
        } catch (Exception ignored) {}
        roomRatings.add(rr);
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
        LocalDate today = LocalDate.now();
        List<Booking> expiring = getExpiringBookings(2);

        for (Booking b : expiring) {
            String tag = "Booking #" + b.getBookingNumber();
            boolean exists = notifications.stream().anyMatch(n -> n.getMessage() != null && n.getMessage().contains(tag));
            if (!exists) {
                Client c = findClientById(b.getClientId());
                String guestName = c != null ? c.getFullName() : "Client #" + b.getClientId();
                String msg = "Checkout Approaching: " + tag + " (" + guestName + ", Room #" + b.getRoomId() + ") ends on " + b.getEndDate();
                long maxId = notifications.stream().mapToLong(n -> n.getNotificationId() != null ? n.getNotificationId() : 0L).max().orElse(0L);
                Notification notif = new Notification(maxId + 1, 4L, msg, NotificationType.EXPIRING_RESERVATION);
                try {
                    notificationDao.save(notif);
                } catch (Exception ignored) {}
                notifications.add(notif);
            }
        }
    }
}
