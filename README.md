# HotelFlow — Hotel Information System

Desktop Hotel Management Information System developed for **Advanced Object-Oriented Programming (OOP-2)** at **Technical University of Varna**.

---

## Technology Stack

- **Language & Runtime:** Java 17+ (compatible with Java 21 LTS; Maven compiler target `17`)
- **Desktop UI:** JavaFX 17.0.14 (`javafx-controls`, `javafx-fxml`)
- **ORM / Persistence:** Hibernate ORM 6.4.4.Final + Jakarta Persistence (JPA 3.1)
- **Event Logging:** Apache Log4j 2 (`log4j-api` & `log4j-core` 2.23.1, configured via `src/main/resources/log4j2.xml`)
- **Database:** PostgreSQL (`org.postgresql:postgresql:42.7.3`) with automatic persistent local H2 fallback (PostgreSQL compatibility mode) when PostgreSQL is offline
- **Build & Dependency Management:** Apache Maven 3.9+
- **Testing:** JUnit 5 (`junit-jupiter-api` / `junit-jupiter-engine` 5.12.1)

---

## Architecture (Layered Design — NFR-03)

```
HotelFlow/
├── pom.xml                             # Maven dependencies & plugins
├── schema.sql                          # PostgreSQL DDL schema with PKs, FKs, constraints & indexes
├── src/main/
│   ├── java/
│   │   ├── module-info.java            # JPMS module descriptor
│   │   └── org/apache/maven/archetypes/hotelflow/
│   │       ├── HelloApplication.java   # JavaFX application entry point & lifecycle hooks
│   │       ├── Controller/             # Presentation layer (JavaFX FXML controllers)
│   │       ├── Service/                # Business logic & role-scoped reporting (ReportService)
│   │       ├── Model/                  # JPA @Entity domain classes & enums
│   │       ├── dao/                    # Data Access Layer (GenericDao + 12 entity DAOs)
│   │       └── Util/                   # HibernateUtil, DatabaseInitializer, DataStore,
│   │                                   # PasswordUtil (Salted SHA-256), ActivityLogger, UserSession
│   └── resources/
│       ├── hibernate.cfg.xml           # Hibernate/PostgreSQL configuration
│       ├── schema.sql                  # Packaged SQL DDL reference
│       └── org/apache/maven/archetypes/hotelflow/*.fxml
└── src/test/java/                      # Automated unit & persistence integration tests
```

---

## Prerequisites & Setup (NFR-07)

### 1. Required Software
- **JDK 17 or JDK 21** (`java -version`)
- **Apache Maven 3.9+** (or use the included Maven Wrapper `./mvnw` / `mvnw.cmd`)
- **PostgreSQL 14+** (optional for local demos; see database configuration below)

### 2. PostgreSQL Database Configuration (FR-24)
Create the database and load the schema (Hibernate also auto-synchronizes tables via `hibernate.hbm2ddl.auto=update`):

```sql
CREATE DATABASE hotelflow;
```

Optional manual DDL execution:
```bash
psql -U postgres -d hotelflow -f schema.sql
```

Default connection properties in `src/main/resources/hibernate.cfg.xml`:
- **URL:** `jdbc:postgresql://localhost:5432/hotelflow`
- **Username:** `postgres`
- **Password:** `postgres`

You can override connection parameters at runtime via environment variables or JVM properties:
```bash
# Environment variables
HOTELFLOW_DB_URL=jdbc:postgresql://localhost:5432/hotelflow
HOTELFLOW_DB_USER=postgres
HOTELFLOW_DB_PASSWORD=your_password

# Or JVM system properties
mvn javafx:run -Dhotelflow.db.url=jdbc:postgresql://localhost:5432/hotelflow -Dhotelflow.db.user=postgres -Dhotelflow.db.password=your_password
```

> **Automatic Persistent Fallback:** If PostgreSQL is not running locally, `HibernateUtil` automatically falls back to a disk-persisted H2 database (`./data/hotelflow` in `MODE=PostgreSQL`), ensuring data still persists across application restarts.

---

## Running & Testing

### Compile & Run the Desktop Application
```bash
mvn clean javafx:run
```

### Run All Automated Tests
```bash
mvn test
```

### Activity & Error Logs (FR-23)
Application events (logins, reservations, cancellations, check-ins, report generation, and errors) are recorded to:
```
logs/hotelflow.log
```

---

## Default Demo Accounts (Seeded on First Launch)

All seeded and newly created passwords are stored using salted **SHA-256** hashes (`NFR-01`).

| Role | Username | Password | Capabilities |
| :--- | :--- | :--- | :--- |
| **Administrator** | `admin` | `123` | Create/manage Owners, full system visibility & reports |
| **Owner** | `owner` | `123` | Register Hotels, assign Managers, reports for owned hotels |
| **Manager** | `manager` | `123` | Manage Receptionists, room category pricing, seasonal services, reports for assigned hotel |
| **Receptionist** | `receptionist` | `123` | Register/edit Clients, create/cancel Reservations (conflict & risky checks), Check-In/Out, Ratings, Occupancy Reports |

---

## Requirements Coverage

- **FR-01 – FR-06:** Authentication, role-based authorization, Owner/Hotel/Manager/Receptionist management
- **FR-07 – FR-12:** Client records, rooms & categories, reservations, cancellations, room availability conflict check, risky client warnings
- **FR-13 – FR-15:** Seasonal additional services & usage billing, 1–5 star client ratings, check-in/check-out workflow
- **FR-16 – FR-21:** Client, Receptionist, Check-In, Room Quality, Room Occupancy, and Seasonal Services reports with role-based hotel access & `.txt` export
- **FR-22 – FR-25:** Expiring reservation alerts, file-based activity/error logging, PostgreSQL & Hibernate/JPA persistence, input validation
- **NFR-01 – NFR-07:** Salted SHA-256 password hashing, JavaFX desktop usability, layered architecture, error reliability, relational schema constraints, automated test suites, Maven portability
