package revalo;

import java.math.BigDecimal;
import java.lang.reflect.InvocationTargetException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

import revalo.dao.ListingDao;
import revalo.dao.MaterialDao;
import revalo.dao.OrderDao;
import revalo.model.*;

/** Menu-driven REVALO classroom application with account signup and login. */
public class Main {
    private final Scanner input = new Scanner(System.in);
    private final MaterialDao materialDao = new MaterialDao();
    private final ListingDao listingDao = new ListingDao();
    private final OrderDao orderDao = new OrderDao();
    private final MatchService matching = new MatchService();

    public static void main(String[] args) { new Main().run(); }

    private void run() {
        while (true) {
            System.out.println("\n====================================================");
            System.out.println("       REVALO | INDUSTRIAL MATERIAL EXCHANGE");
            System.out.println("====================================================");
            System.out.println("1. Sign in");
            System.out.println("2. Create a business account");
            System.out.println("3. How to use REVALO");
            System.out.println("0. Exit");
            String choice = read("Select an option: ");
            try {
                switch (choice) {
                    case "1" -> signIn();
                    case "2" -> signUp();
                    case "3" -> printBuyingGuide();
                    case "0" -> { System.out.println("Thank you for using REVALO."); return; }
                    default -> System.out.println("Please select 1, 2, 3, or 0.");
                }
            } catch (Exception e) {
                System.out.println("Unable to complete that action: " + friendlyError(e));
            }
        }
    }

    private void signUp() throws Exception {
        System.out.println("\n--- CREATE BUSINESS ACCOUNT ---");
        String company = required("Business name: ");
        String email = emailAddress();
        String contactNumber = tenDigitContactNumber();
        String location = required("Business location (city/state): ");
        String username = required("Choose a username: ");
        char[] password = read("Choose a password (at least 8 characters): ").toCharArray();
        if (password.length < 8) {
            Arrays.fill(password, '\0');
            throw new IllegalArgumentException("Password must contain at least 8 characters.");
        }
        System.out.println("Account type: 1. Supplier  2. Buyer  3. Supplier and buyer");
        String roleChoice = read("Select account type: ");
        String role = switch (roleChoice) {
            case "1" -> "SUPPLIER";
            case "2" -> "BUYER";
            case "3" -> "BOTH";
            default -> { Arrays.fill(password, '\0'); throw new IllegalArgumentException("Choose account type 1, 2, or 3."); }
        };
        try {
                invokeUserDao("create", new Class<?>[] { String.class, String.class, String.class,
                        String.class, String.class, char[].class, String.class },
                    company, username, email, contactNumber, location, password, role);
            System.out.println("Account created. You can now sign in with your username and password.");
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) throw new IllegalArgumentException("That username or email address is already registered. Use different account details.");
            throw e;
        }
    }

    private void signIn() throws Exception {
        System.out.println("\n--- SIGN IN ---");
        String username = required("Username: ");
        char[] password = read("Password: ").toCharArray();
        Object user = invokeUserDao("authenticate", new Class<?>[] { String.class, char[].class },
            username, password);
        if (user == null) {
            System.out.println("Sign-in failed. Check your username and password.");
            return;
        }
        String companyName = (String) invokeUserGetter(user, "getCompanyName");
        String role = (String) invokeUserGetter(user, "getRole");
        System.out.println("Business location: " + invokeUserGetter(user, "getLocation")
                + " | Email: " + invokeUserGetter(user, "getEmail")
                + " | Contact: " + invokeUserGetter(user, "getContactNumber"));
        System.out.println("Welcome, " + companyName + ".");
        businessMenu(companyName, role);
    }

    private void businessMenu(String companyName, String role) {
        while (true) {
            System.out.println("\n--- REVALO BUSINESS PORTAL | " + companyName + " ---");
            int nextOption = 1;
            int browseOption = nextOption++;
            System.out.println(browseOption + ". Browse available material listings");
            Integer supplierOption = null;
            if (role.equals("SUPPLIER") || role.equals("BOTH"))
            {
                supplierOption = nextOption++;
                System.out.println(supplierOption + ". Publish a supplier listing");
            }
            Integer buyerOption = null;
            if (role.equals("BUYER") || role.equals("BOTH"))
            {
                buyerOption = nextOption++;
                System.out.println(buyerOption + ". Find suppliers and request an order");
            }
            Integer historyOption = null;
            Integer cancelOrderOption = null;
            if (role.equals("BUYER") || role.equals("BOTH")) {
                historyOption = nextOption++;
                System.out.println(historyOption + ". View my order history");
                cancelOrderOption = nextOption++;
                System.out.println(cancelOrderOption + ". Cancel a pending order");
            }
            Integer supplierOrdersOption = null;
            if (role.equals("SUPPLIER") || role.equals("BOTH")) {
                supplierOrdersOption = nextOption++;
                System.out.println(supplierOrdersOption + ". View and update incoming orders");
            }
            int guideOption = nextOption++;
            System.out.println(guideOption + ". Learn how REVALO works");
            System.out.println("0. Sign out");
            String choice = read("Select an option: ");
            try {
                int selected = Integer.parseInt(choice);
                if (selected == 0) { System.out.println("You have signed out."); return; }
                if (selected == browseOption) showListings();
                else if (supplierOption != null && selected == supplierOption) addListing(companyName);
                else if (buyerOption != null && selected == buyerOption) findMatch(companyName);
                else if (historyOption != null && selected == historyOption) showBuyerOrderHistory(companyName);
                else if (cancelOrderOption != null && selected == cancelOrderOption) cancelBuyerOrder(companyName);
                else if (supplierOrdersOption != null && selected == supplierOrdersOption) manageSupplierOrders(companyName);
                else if (selected == guideOption) printBuyingGuide();
                else System.out.println("Please choose an option shown in the menu.");
            } catch (Exception e) {
                System.out.println("Unable to complete that action: " + friendlyError(e));
            }
        }
    }

    private void printBuyingGuide() {
        System.out.println("\n--- HOW BUSINESSES USE REVALO ---");
        System.out.println("1. A supplier publishes a material, quantity, price, location and quality note.");
        System.out.println("2. A buyer searches by material, quantity, quality and destination city.");
        System.out.println("3. REVALO looks up sample route distances and estimates transport cost.");
        System.out.println("4. The buyer compares supplier totals and requests an order.");
        System.out.println("5. The buyer can view order history and cancel an order while it is pending.");
        System.out.println("6. The supplier updates order status from accepted to dispatched to delivered.");
        System.out.println("7. REVALO records the order and updates available stock in MySQL.");
        System.out.println("Sample route distances and the per-kilometre rate are illustrative, not live shipping quotes.");
    }

    private void showListings() throws SQLException {
        List<Listing> listings = listingDao.findAllAvailable();
        if (listings.isEmpty()) { System.out.println("No active listings are available yet."); return; }
        System.out.println("\n--- AVAILABLE MATERIAL LISTINGS ---");
        for (Listing listing : listings) print(listing);
    }

    private void addListing(String companyName) throws Exception {
        printMaterials();
        int materialId = Integer.parseInt(read("Material ID: "));
        Material material = materialDao.findById(materialId);
        if (material == null) throw new IllegalArgumentException("That material ID is not in the catalog.");
        BigDecimal tonnes = positiveDecimal("Available quantity (tonnes): ");
        BigDecimal price = nonNegativeDecimal("Price per tonne: ");
        String city = required("Supplier city: ");
        String quality = required("Quality note (for example, standard grade): ");
        listingDao.add(new Listing(0, companyName, material, tonnes, price, city, quality));
        System.out.println("Your supplier listing has been published.");
    }

    private void findMatch(String companyName) throws Exception {
        printMaterials();
        int materialId = Integer.parseInt(read("Material ID: "));
        if (materialDao.findById(materialId) == null) throw new IllegalArgumentException("That material ID is not in the catalog.");
        BigDecimal required = positiveDecimal("Required quantity (tonnes): ");
        String quality = read("Required quality (leave blank for any): ");
        System.out.println("\n--- SAMPLE TRANSPORT ROUTES (APPROXIMATE) ---");
        for (String route : TransportService.sampleRouteDescriptions()) System.out.println(route);
        System.out.println("Transport rate: " + TransportService.costPerTonneKm() + " currency units per tonne per km.");
        String destinationCity = required("Buyer delivery destination city: ");
        List<Listing> listings = listingDao.findByMaterial(materialId);
        List<SupplierMatch> matches = matching.match(listings, required, quality, destinationCity);
        if (matches.isEmpty()) { System.out.println("No compatible supplier combination can meet that quantity."); return; }
        BigDecimal total = BigDecimal.ZERO;
        System.out.println("\n--- SUGGESTED SUPPLIER ALLOCATION ---");
        int number = 1;
        for (SupplierMatch match : matches) {
            System.out.printf("%d. %s (%s to %s): %.2f tonnes | distance %.0f km | material %.2f/t + estimated transport %.2f/t | subtotal %.2f%n",
                    number++, match.getListing().getSupplier(), match.getListing().getCity(), destinationCity,
                    match.getTonnes(), match.getDistanceKm(), match.getListing().getPrice(),
                    match.getTransportPerTonne(), match.getTotal());
            total = total.add(match.getTotal());
        }
        System.out.println("Estimated combined total: " + total);
        if (read("Submit order request? (y/N): ").equalsIgnoreCase("y")) {
            List<Order> orders = orderDao.placeOrder(companyName, destinationCity, matches);
            System.out.print("Order request submitted. Reference ID(s): ");
            for (int i = 0; i < orders.size(); i++) System.out.print((i == 0 ? "" : ", ") + orders.get(i).getId());
            System.out.println();
        }
    }

    private void showBuyerOrderHistory(String companyName) throws SQLException {
        List<Order> orders = orderDao.findByBuyer(companyName);
        if (orders.isEmpty()) {
            System.out.println("You do not have any orders yet.");
            return;
        }
        System.out.println("\n--- YOUR ORDER HISTORY ---");
        for (Order order : orders) printOrder(order, false);
    }

    private void cancelBuyerOrder(String companyName) throws Exception {
        List<Order> orders = orderDao.findByBuyer(companyName);
        if (orders.isEmpty()) {
            System.out.println("You do not have any orders to cancel.");
            return;
        }
        System.out.println("\n--- YOUR ORDERS ---");
        for (Order order : orders) printOrder(order, false);
        long orderId = positiveLong("Enter the ID of the pending order to cancel, or 0 to return: ");
        if (orderId == 0) return;
        if (orderDao.cancelPendingOrder(orderId, companyName))
            System.out.println("Order cancelled. The reserved quantity has been returned to the supplier listing.");
        else
            System.out.println("That order was not found under your account or is no longer pending.");
    }

    private void manageSupplierOrders(String companyName) throws Exception {
        List<Order> orders = orderDao.findBySupplier(companyName);
        if (orders.isEmpty()) {
            System.out.println("There are no orders for your listings yet.");
            return;
        }
        System.out.println("\n--- INCOMING ORDERS ---");
        for (Order order : orders) printOrder(order, true);
        long orderId = positiveLong("Enter an order ID to advance its status, or 0 to return: ");
        if (orderId == 0) return;
        String nextStatus = orderDao.advanceStatus(orderId, companyName);
        System.out.println("Order #" + orderId + " status updated to " + nextStatus + ".");
    }

    private void printOrder(Order order, boolean showBuyer) {
        String buyerText = showBuyer ? " | Buyer: " + order.getBuyerName() : "";
        System.out.printf("Order #%d | Listing #%d%s | %.2f tonnes | Destination: %s (%.0f km) | Total: %.2f | Status: %s | Created: %s%n",
                order.getId(), order.getListingId(), buyerText, order.getQuantityTonnes(), order.getDestinationCity(),
                order.getDistanceKm(),
                order.getTotalCost(), order.getStatus(), order.getCreatedAt());
    }

    private void printMaterials() throws SQLException {
        System.out.println("\n--- MATERIAL CATALOG ---");
        for (Material material : materialDao.findAll())
            System.out.printf("%d. %s (%s)%n", material.getId(), material.getName(), material.getCategory());
    }

    private void print(Listing listing) {
        System.out.printf("Listing #%d | %s | Supplier: %s | %.2f tonnes | %.2f per tonne | %s | Quality: %s%n",
                listing.getId(), listing.getMaterial().getName(), listing.getSupplier(), listing.getQuantity(),
                listing.getPrice(), listing.getCity(), listing.getQuality());
    }

    private String read(String prompt) { System.out.print(prompt); return input.nextLine().trim(); }
    private String required(String prompt) {
        String value = read(prompt);
        if (value.isBlank()) throw new IllegalArgumentException("This field cannot be blank.");
        return value;
    }
    private String emailAddress() {
        while (true) {
            String email = required("Business email address: ");
            if (email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) return email;
            System.out.println("Enter a valid email address, for example name@example.com.");
        }
    }
    private String tenDigitContactNumber() {
        while (true) {
            String number = required("Contact number (exactly 10 digits): ");
            if (number.matches("[0-9]{10}")) return number;
            System.out.println("Contact number must contain exactly 10 digits, with no spaces or symbols.");
        }
    }
    private BigDecimal positiveDecimal(String prompt) {
        BigDecimal value = new BigDecimal(read(prompt));
        if (value.signum() <= 0) throw new IllegalArgumentException("Enter a number greater than zero.");
        return value;
    }
    private BigDecimal nonNegativeDecimal(String prompt) {
        BigDecimal value = new BigDecimal(read(prompt));
        if (value.signum() < 0) throw new IllegalArgumentException("Enter zero or a positive number.");
        return value;
    }
    private long positiveLong(String prompt) {
        long value = Long.parseLong(read(prompt));
        if (value < 0) throw new IllegalArgumentException("Enter a positive order ID or zero to return.");
        return value;
    }
    private String friendlyError(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private Object invokeUserDao(String methodName, Class<?>[] parameterTypes, Object... arguments) throws Exception {
        try {
            Class<?> daoClass = Class.forName("revalo.dao.UserDao");
            Object dao = daoClass.getDeclaredConstructor().newInstance();
            return daoClass.getMethod(methodName, parameterTypes).invoke(dao, arguments);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception exception) throw exception;
            throw new RuntimeException(cause);
        }
    }

    private Object invokeUserGetter(Object user, String methodName) throws Exception {
        try {
            return user.getClass().getMethod(methodName).invoke(user);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception exception) throw exception;
            throw new RuntimeException(cause);
        }
    }
}
