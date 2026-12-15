# REVALO Viva Technical Report

## 1. Project summary

REVALO Viva is a Java command-line prototype for exchanging reusable industrial materials between businesses. A business creates an account and chooses a role: supplier, buyer, or both. A supplier can publish a material listing. A buyer can browse listings, enter a requested quantity, quality, and destination city, compare supplier allocations with estimated transport, and submit an order request. MySQL stores account, listing, order, destination, and distance data; JDBC connects Java to MySQL.

This report describes the source code in the **REVALO-Viva** folder. It is an academic demonstration, rather than a production marketplace. It does not implement online payment, administrator approval, or laboratory validation of material quality.

## 2. Main features and user flow

1. The program starts in `Main.main` and displays a welcome menu.
2. A user selects **Sign in**, **Create a business account**, or **Exit**.
3. On signup, the program collects a business name, username, password, and account role. The password is salted and hashed before it is stored.
4. After successful sign-in, the portal shows options based on the account role. Everyone can browse. Supplier accounts can publish listings and manage incoming orders. Buyer accounts can search, request orders, view order history, and cancel pending orders. A `BOTH` account gets both role-specific sets of options.
5. For matching, the buyer selects a material, quantity, optional quality, and destination city. REVALO looks up each supplier route in its small sample distance table, estimates shipping, and allocates stock by estimated combined per-tonne cost.
6. The buyer reviews estimated distances and costs, then confirms whether to submit the order request.
7. When confirmed, the program saves the order, destination, and distance, then reduces listing stock in a database transaction. The buyer can view the order history or cancel an order while it is pending.
8. The supplier can advance the order through Accepted, Dispatched, and Delivered.

## 3. Architecture

```text
Business user
     |
     v
Main.java  -- menu, input, and application flow
     |
     +-- UserDao -------- account creation and sign-in
     +-- MaterialDao ---- material catalog lookup
     +-- ListingDao ----- listing creation and lookup
     +-- MatchService --- quality, route costs, and supplier allocation
     +-- TransportService - sample distance lookup and freight estimate
     +-- OrderDao ------- order history, status tracking, and stock reservation
     |
     v
Database.java  -- opens a JDBC connection
     |
     v
MySQL database: users, materials, listings, orders
```

The model classes (`User`, `Material`, `Listing`, and `Order`) carry data between the DAO classes and the application. `SupplierMatch` carries one supplier's proposed quantity, route distance, freight estimate, and subtotal.

## 4. Source layout and class count

The source contains **13 Java classes**:

| Group | Classes | Purpose |
|---|---|---|
| Application and database | `Main`, `Database` | Console workflow and JDBC connection |
| Matching and transport | `MatchService`, `SupplierMatch`, `TransportService` | Find supplier allocations and estimate sample route costs |
| Data access objects | `UserDao`, `MaterialDao`, `ListingDao`, `OrderDao` | SQL operations for application data |
| Models | `User`, `Material`, `Listing`, `Order` | Represent account, catalog, listing, and order data |

The number of **objects** is not fixed. For example, the program creates a `Material` object for each catalog row it reads, and a `SupplierMatch` object for each supplier used to satisfy a buyer's requested quantity.

## 5. Database design

`sql/schema.sql` creates the `revalo_viva` database and four tables. It also inserts four sample materials using `INSERT IGNORE`, so rerunning the schema does not add duplicate material names.

| Table | Main contents | Important constraints |
|---|---|---|
| `users` | Company name, unique username, password hash and salt, role, creation time | Username is unique; role is `SUPPLIER`, `BUYER`, or `BOTH` |
| `materials` | Material name and category | Material name is unique |
| `listings` | Supplier name, material, quantity, price, city, quality note, availability | Material references `materials`; quantity must be at least zero; price must be at least zero |
| `orders` | Buyer name, listing, destination city, estimated route distance, quantity, costs, status, creation time | Listing references `listings`; distance cannot be negative; status is one of `PENDING`, `ACCEPTED`, `DISPATCHED`, `DELIVERED`, or `CANCELLED` |

### Relationships

- One material can appear in many listings. Each listing references one material.
- One listing can be referenced by many orders over time. Each order references one listing.
- `users` is not connected to `listings` or `orders` by a user ID foreign key. The current application saves supplier and buyer company names as text. This is simpler for the classroom version, but does not robustly link each listing/order to a particular account.

## 6. Class-by-class and method reference

### 6.1 `Main`

`Main` is the console user interface and coordinates the other classes. Its `Scanner` reads keyboard input. It creates `MaterialDao`, `ListingDao`, `OrderDao`, and `MatchService` objects.

| Method | Function |
|---|---|
| `main(String[] args)` | Creates `Main` and starts `run()`. |
| `run()` | Repeats the welcome menu, dispatches sign-in, signup, or exit, and displays readable errors. |
| `signUp()` | Reads company, username, password, and role; checks the password length and role choice; asks `UserDao` to create the account; turns duplicate-username database errors into a friendly message. |
| `signIn()` | Reads username/password, asks `UserDao` to authenticate, reports failure or welcomes the user and opens the business portal. |
| `businessMenu(String companyName, String role)` | Builds a role-dependent menu. It always allows browsing, adds listing publication and incoming order management for suppliers, adds matching, order history, and pending cancellation for buyers, and offers the guide and sign-out. |
| `printBuyingGuide()` | Prints the basic supplier-to-buyer process and explains that transport rates are illustrative. |
| `showListings()` | Loads active listings through `ListingDao.findAllAvailable()` and prints them, or reports that none are available. |
| `addListing(String companyName)` | Displays materials, checks the chosen material ID, collects positive stock, nonnegative price, city, and quality note, then saves a new listing. |
| `findMatch(String companyName)` | Collects material, quantity, optional quality, and destination city; shows available sample routes; requests distance-aware supplier allocations; prints each route, freight estimate, and subtotal; then places order requests if the buyer confirms. |
| `showBuyerOrderHistory(String companyName)` | Retrieves the buyer's orders and displays IDs, quantities, totals, statuses, and dates. |
| `cancelBuyerOrder(String companyName)` | Displays the buyer's orders, asks for an order ID, and cancels it if it belongs to that buyer and is still pending. On success, its quantity is returned to listing stock. |
| `manageSupplierOrders(String companyName)` | Displays orders linked to the supplier's listings, asks for an order ID, and advances that order to its next valid status. |
| `printOrder(Order order, boolean showBuyer)` | Prints order details including saved destination and estimated distance; supplier screens also show the buyer name. |
| `printMaterials()` | Gets all catalog materials and prints each material's ID, name, and category. |
| `print(Listing listing)` | Formats one listing for the available-listings screen. |
| `read(String prompt)` | Prints a prompt, reads one line, and trims surrounding whitespace. |
| `required(String prompt)` | Reads text and rejects a blank value. |
| `positiveDecimal(String prompt)` | Parses a decimal and requires it to be greater than zero; used for quantities. |
| `nonNegativeDecimal(String prompt)` | Parses a decimal and requires zero or more; used for price. |
| `friendlyError(Exception e)` | Returns the exception message, or its class name if no message exists. |
| `invokeUserDao(...)` | Uses Java reflection to find and call `UserDao.create` or `UserDao.authenticate`. It unwraps the exception thrown by the called method. |
| `invokeUserGetter(Object user, String methodName)` | Uses reflection to call a getter on the returned user object, such as `getCompanyName()` or `getRole()`. |

**Implementation note:** the user DAO and user getters are called with reflection, while the other DAOs are called directly. Reflection is a way to find a class or method by its name at runtime. It is not needed for this project and makes the account flow harder to follow than a normal direct `UserDao` call. The program therefore also depends on the `UserDao` class being present at runtime under the expected package and method names.

### 6.2 `Database`

`Database` centralizes database connection setup.

| Method | Function |
|---|---|
| Private constructor `Database()` | Prevents making `Database` objects; this class is used through its static method. |
| `connect()` | Gets the URL from `REVALO_DB_URL`, or defaults to `jdbc:mysql://localhost:3306/revalo_viva?serverTimezone=UTC`. Reads `REVALO_DB_USER` and `REVALO_DB_PASSWORD`; if either is missing, throws an error. Otherwise asks JDBC `DriverManager` for a MySQL connection. |

The MySQL Connector/J JAR in `lib` provides the JDBC driver. The environment variables contain the database login settings, while the default URL chooses the local server and database.

### 6.3 DAO classes

DAO means **Data Access Object**. Each DAO groups SQL work for a part of the data model. The code uses try-with-resources so connections, statements, and result sets are closed after use.

#### `UserDao`

| Method/field | Function |
|---|---|
| `ITERATIONS` | Sets PBKDF2 to repeat its hashing work 120,000 times, making password guessing more expensive. |
| `KEY_BITS` | Sets the generated hash size to 256 bits. |
| `RANDOM` | Secure random-number generator used to create salts. |
| `create(companyName, username, password, role)` | Generates a 16-byte random salt, hashes the password with PBKDF2-HMAC-SHA-256, and inserts the account with a prepared SQL statement. Clears the provided character array afterward. |
| `authenticate(username, password)` | Selects the account by username, recomputes the hash with the saved salt, compares hashes using `MessageDigest.isEqual`, and returns a `User` when they match or `null` otherwise. Clears the password array afterward. |
| `hash(password, salt)` | Private helper that generates the PBKDF2 hash and Base64-encodes it. It clears the `PBEKeySpec` password data afterward and reports hashing errors as `SQLException`. |

The database stores a salted hash rather than the original password. The salt is random per account and is stored with the hash so the program can verify later sign-in attempts.

#### `MaterialDao`

| Method | Function |
|---|---|
| `findAll()` | Selects all catalog rows in material ID order, converts each row into a `Material`, and returns a list. |
| `findById(int id)` | Selects one material by ID and returns a `Material`, or `null` when no matching ID exists. |

Both methods only read catalog data; this DAO does not add or edit catalog materials.

#### `ListingDao`

| Method/field | Function |
|---|---|
| `SELECT_LISTINGS` | Shared SELECT query joining listings to materials so results contain both listing and material details. |
| `add(Listing listing)` | Inserts supplier, material ID, quantity, price, city, and quality note using a prepared statement. |
| `findByMaterial(int materialId)` | Gets active, positive-stock listings for one material using a parameterized prepared statement. |
| `findAllAvailable()` | Gets all active listings with positive stock, ordered by material name. Its SQL is fixed, so it uses a regular `Statement`. |
| `readListing(ResultSet r)` | Private row mapper. Reads one query row, creates its `Material`, then creates and returns a `Listing` containing that material. |

#### `OrderDao`

| Method | Function |
|---|---|
| `placeOrder(String buyer, String destinationCity, List<SupplierMatch> matches)` | Saves one order for each allocated supplier, including buyer destination and estimated route distance, and reduces stock within one transaction. It locks each listing row, rechecks stock, computes costs, inserts the order, updates stock/availability, then commits. If a step fails, it rolls back all changes. |
| `findByBuyer(String buyer)` | Reads the buyer's orders, newest first, maps each row to an `Order`, and returns a list. It supports buyer order history and cancellation. |
| `findBySupplier(String supplier)` | Joins orders to listings and returns orders for the supplier's listings, newest first. |
| `cancelPendingOrder(long orderId, String buyer)` | In one transaction, locks a pending order belonging to the buyer and its listing, restores the ordered quantity, marks the listing available, changes the status to `CANCELLED`, and commits. On failure, it rolls back. |
| `advanceStatus(long orderId, String supplier)` | Confirms the order belongs to one of the supplier's listings, then advances `PENDING` → `ACCEPTED` → `DISPATCHED` → `DELIVERED`. Cancelled or delivered orders cannot advance. |
| `readOrder(ResultSet r)` | Private helper that converts one result row into an `Order` object. |

`SELECT ... FOR UPDATE` locks the listing row until transaction completion so a second order cannot silently reserve the same stock at the same time. The order insert and stock reduction commit or roll back together.

### 6.4 Model classes

The models use private, final fields and public constructors/getters. This is an example of **encapsulation**: data is held inside an object and exposed through methods rather than being changed directly by unrelated code.

| Class | Fields represented | Constructor/getter purpose |
|---|---|---|
| `User` | ID, company name, username, password hash, salt, role | Constructor fills account data; getters expose those values. |
| `Material` | ID, name, category | Constructor fills one material; getters return its fields. |
| `Listing` | ID, supplier, `Material`, quantity, price, city, quality | Constructor fills one listing. `getMaterialId()` returns the ID through its associated `Material`. Other getters expose listing details. |
| `Order` | ID, buyer name, listing ID, destination city, estimated distance, quantity, material cost, transport cost, total cost, status, creation timestamp | Constructor fills one order; getters expose its saved order and route details. |

The model classes mainly store data; the DAOs perform SQL and the services perform matching logic.

### 6.5 Matching classes

#### `MatchService`

| Method/field | Function |
|---|---|
| `match(List<Listing>, BigDecimal required, String quality, String destinationCity)` | Uses the Stream API to filter listings by quality and sort by estimated landed price: material price plus route-based transport per tonne. It takes stock from the lowest estimated landed cost listings until the requested quantity is met. It returns an empty list if suitable stock is insufficient; otherwise it sorts allocations by subtotal. |

The matching is a simple classroom algorithm. It uses a small hard-coded table of approximate city-to-city distances and does not call a live map or transport service.

#### `SupplierMatch`

| Method | Function |
|---|---|
| Constructor | Stores a listing, allocated tonnes, route distance, and transport per tonne; calculates `(material price + transport per tonne) × allocated tonnes`. |
| `getListing()`, `getTonnes()`, `getDistanceKm()`, `getTransportPerTonne()`, `getTotal()` | Return the proposed supplier, quantity, route distance, freight rate per tonne, and subtotal. |
| `compareTo(SupplierMatch other)` | Compares allocations by total cost, allowing the allocation list to be sorted by subtotal. |

#### `TransportService`

| Method/field | Function |
|---|---|
| `COST_PER_TONNE_KM` | Fixed illustrative transport rate of 0.10 currency units per tonne per kilometre. |
| `distanceKm(String supplierCity, String destinationCity)` | Returns zero for the same city or looks up the route distance without regard to route direction. It reports an error for an unsupported sample route. |
| `transportPerTonne(BigDecimal distanceKm)` | Multiplies the route distance by the fixed rate to get the transport estimate per tonne. |
| `costPerTonneKm()` | Returns the fixed rate so the console can display it. |
| `sampleRouteDescriptions()` | Returns printable descriptions of the sample routes for the buyer's prompt. |

Sample routes include Mumbai–Pune, Mumbai–Delhi, Mumbai–Ahmedabad, Delhi–Jaipur, Delhi–Agra, Bengaluru–Chennai, and Kolkata–Patna. The values are illustrative road distances, symmetric in either direction.

## 7. Important programming concepts used

- **Object-oriented programming:** classes group data and behavior; models are created as objects.
- **Encapsulation:** model fields are private and accessed through getters.
- **JDBC:** Java Database Connectivity sends SQL commands to MySQL.
- **DAO pattern:** database operations are grouped in DAO classes rather than mixed into the model classes.
- **Prepared statements:** user-provided values are bound separately from SQL, for example when selecting by username, material ID, or buyer name. This helps avoid SQL injection and handles values safely.
- **Statement:** used for fixed SQL with no user-supplied parameters, such as listing all materials.
- **ResultSet:** holds rows returned by a SELECT query; code calls `next()` and reads columns by name.
- **Collections:** `ArrayList` and `List` hold materials, listings, matches, and orders.
- **Stream API:** filters and sorts listings before matching.
- **Exception handling:** SQL/input errors are caught and shown as messages so the menu can continue.
- **Database transaction:** order creation and stock update are committed together or rolled back together.
- **No explicit multithreading:** the program does not create threads or use concurrency APIs. The database row lock protects stock if multiple clients access the database concurrently, but that is not Java multithreading in this application.

## 8. Cost and stock calculation

For each supplier allocation:

```text
Distance       = sample route lookup (km)
Transport/t    = distance × 0.10 currency units per tonne-kilometre
Material cost  = material price per tonne × allocated tonnes
Transport cost = transport per tonne × allocated tonnes
Subtotal       = material cost + transport cost
```

The screen's combined estimate is the sum of allocation subtotals. After the buyer confirms, the program verifies that each listing still has enough stock. It inserts the order and subtracts the allocated quantity. If the remaining quantity is zero, the listing is marked unavailable. The schema allows a stock quantity of zero, but not a negative quantity.

## 9. SQL safety and resource handling

`PreparedStatement` is used whenever a SQL query includes a value supplied by a user or a model object. This keeps the SQL structure separate from the value. `Statement` is used only for fixed queries without parameters. `ResultSet` is used to read query output. Most JDBC resources are declared in try-with-resources blocks, which close them even if an error occurs.

## 10. Current limitations and points to know

1. This is a command-line interface, not a website or mobile application.
2. Supplier and buyer names are stored on listings and orders as text; those records are not tied to a user by a foreign key.
3. There is no edit/delete workflow for listings or admin approval workflow. Buyers can cancel only pending orders; suppliers advance order statuses in sequence.
4. The route table and transport rate are demonstration values, not live road distances or carrier quotes. Only listed city pairs are supported, unless the sample route table in `TransportService` is extended.
5. Quality matching is exact text matching without technical certification or lab checks.
6. Payment, physical delivery, notifications, and identity verification are outside this implementation; the delivery status is updated manually by the supplier.
7. `Main` uses reflection for user DAO calls while calling the other DAOs directly; direct calls would be easier to read and maintain.
8. The user password is read through `Scanner`, whose `nextLine()` returns a Java `String` before it is converted to `char[]`. Although the DAO clears the `char[]` and PBKDF2 specification after use, the console input is not hidden and Java `String` contents cannot be explicitly cleared.

## 11. Short viva explanation

> “REVALO is a Java and MySQL command-line prototype for exchanging reusable industrial materials. A supplier publishes a listing, and a buyer chooses a material, quantity, quality, and destination city. The transport service looks up a sample route distance and estimates freight using a fixed per-kilometre rate. The matching service compares material plus transport cost. If the buyer places an order, the system stores its destination and estimated distance and updates stock in a transaction. The project has 13 Java classes, including the models, DAOs, application, matching, and transport classes.”

## 12. Glossary

| Term | Simple meaning |
|---|---|
| Class | A code definition used to create objects. |
| Object | One runtime instance of a class, holding particular data. |
| Model | A class representing application data, often corresponding to a database row. |
| DAO | Data Access Object; a class that performs database operations. |
| JDBC | Java's standard API for connecting to relational databases. |
| Hash | A one-way result derived from a password for later verification. |
| Salt | Random data mixed into password hashing so identical passwords get different stored hashes. |
| Transaction | A group of database changes that succeed together or are rolled back together. |
| Primary key | A column that uniquely identifies a row. |
| Foreign key | A database rule connecting a row to a row in another table. |
