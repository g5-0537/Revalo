# REVALO Viva Edition

A smaller, easier-to-explain REVALO CLI. It demonstrates account signup and login, supplier listings, material and quality filtering, distance-based transport estimates, lowest-cost matching, partial quantity allocation, buyer order history, pending-order cancellation with stock restoration, supplier order-status tracking, and JDBC transaction-based order placement.

## Run from VS Code

### One-time setup on each computer

1. Install a JDK and the VS Code **Extension Pack for Java**.
2. Install and start MySQL Server.
3. In MySQL Workbench, open and run `sql/schema.sql`. This creates the `revalo_viva` database, its tables, and four sample materials. A new database already includes the latest order and account fields. For an existing database, run `sql/migrate_add_user_contact_details.sql` once to add email, contact number, and location to existing accounts. Also run `sql/migrate_add_dispatched_status.sql` if the database does not yet have the `DISPATCHED` status, and `sql/migrate_add_transport_distance.sql` if it does not yet have the destination and distance columns. Run each needed migration once only. If the database also rejects a listing quantity of zero, run `sql/migrate_allow_zero_stock.sql` once.
4. Add these as Windows **User variables**:
   - `REVALO_DB_USER` = your MySQL username (often `root`)
   - `REVALO_DB_PASSWORD` = your MySQL password
   - `REVALO_DB_URL` is optional; the application defaults to `jdbc:mysql://localhost:3306/revalo_viva?serverTimezone=UTC`.
5. Close and reopen VS Code after adding or changing the variables.

### Start the application

1. In VS Code, choose **File → Open Folder** and open the `REVALO-Viva` project folder.
2. If prompted, allow the Java extension to import/configure the project and use **Standard** mode.
3. In Explorer, open `src/revalo/Main.java`.
4. Click **Run** above the `main` method. The Java extension compiles and runs the source code. The `lib` folder contains the MySQL JDBC connector used by the application.

The **Run** button does not need `run.bat` or `REVALO-Viva-Fixed.jar`; those are only for the packaged-JAR workflow. Database tables must still be initialized in MySQL before the app can sign up accounts or read listings.

## Demo assumptions

- Create an account from the start menu, then sign in. Choose Supplier, Buyer, or Supplier and buyer. Passwords are saved as salted PBKDF2 hashes.
- Signup collects a business email, contact number, and business location. The email must have a valid format, and the contact number must contain exactly 10 digits. Email addresses must be unique.
- Select **3. How to use REVALO** on the start menu to see the buying, transport-estimation, ordering, and delivery-status workflow before signing in.
- The company name on the signed-in account is used on its listings and orders.
- Transportation uses a small sample route list and an illustrative rate of 0.10 currency units per tonne-kilometre. Route distances are approximate demonstration values, not live map or carrier data.
- Quality is a short exact-match note for the demo, not a laboratory specification validator.
- Order stock reservation and order row inserts are committed together in one MySQL transaction.

## Models and DAOs

Each database table has one matching model and DAO:

| Table | Model | DAO |
|---|---|---|
| `materials` | `Material` | `MaterialDao` |
| `listings` | `Listing` | `ListingDao` |
| `orders` | `Order` | `OrderDao` |
| `users` | `User` | `UserDao` |

`OrderDao` also updates listing stock inside order and cancellation transactions. A buyer can cancel only a pending order; a successful cancellation returns that quantity to available stock. Suppliers advance an order through `PENDING` → `ACCEPTED` → `DISPATCHED` → `DELIVERED`.

## Viva explanation

- `Main`: Scanner menus and input validation.
- `Material`, `Listing`, `Order`, and `User`: encapsulated data for their database tables.
- `User` and `UserDao`: account details, signup, and password-checked sign-in.
- Their matching DAO classes keep SQL operations grouped by table.
- `MatchService`: filters quality, estimates route-based transport, allocates partial stock, and sorts by estimated total cost.
- `TransportService`: looks up approximate distances for the built-in sample city routes and calculates transport cost per tonne.
- Buyers can view their order history and cancel orders that are still pending; cancelled quantities return to listing stock.
- Suppliers can view incoming orders and advance each order through Accepted, Dispatched, and Delivered.
- `SupplierMatch`: Comparable uses total procurement cost for default ordering.
- `ArrayList` stores listings/allocations; Stream API filters quality; Comparator sorts by estimated landed price.
- MySQL transaction and `SELECT ... FOR UPDATE` prevent stock from being allocated twice.

Distance is looked up from the supplier city to the buyer's destination. Transport per tonne is **distance in km × 0.10**. The order total is **(material price per tonne + transport per tonne) × allocated tonnes**.
