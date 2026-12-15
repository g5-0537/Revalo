package revalo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Calculates illustrative transport estimates from a small set of sample routes. */
public final class TransportService {
    private static final BigDecimal COST_PER_TONNE_KM = new BigDecimal("0.10");
    private static final Map<String, BigDecimal> SAMPLE_ROUTES_KM = createRoutes();

    private TransportService() { }

    public static BigDecimal distanceKm(String supplierCity, String destinationCity) {
        String supplier = normalize(supplierCity);
        String destination = normalize(destinationCity);
        if (supplier.equals(destination)) return BigDecimal.ZERO;

        BigDecimal distance = SAMPLE_ROUTES_KM.get(routeKey(supplier, destination));
        if (distance == null) {
            throw new IllegalArgumentException("No sample distance is available from " + supplierCity
                    + " to " + destinationCity + ". Choose a route listed above.");
        }
        return distance;
    }

    public static BigDecimal transportPerTonne(BigDecimal distanceKm) {
        return distanceKm.multiply(COST_PER_TONNE_KM);
    }

    public static BigDecimal costPerTonneKm() {
        return COST_PER_TONNE_KM;
    }

    public static List<String> sampleRouteDescriptions() {
        List<String> routes = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> route : SAMPLE_ROUTES_KM.entrySet()) {
            String[] cities = route.getKey().split("\\|", 2);
            routes.add(displayCity(cities[0]) + " to " + displayCity(cities[1]) + ": "
                    + route.getValue().stripTrailingZeros().toPlainString() + " km");
        }
        return routes;
    }

    private static Map<String, BigDecimal> createRoutes() {
        Map<String, BigDecimal> routes = new LinkedHashMap<>();
        addRoute(routes, "Mumbai", "Pune", "150");
        addRoute(routes, "Mumbai", "Delhi", "1400");
        addRoute(routes, "Mumbai", "Ahmedabad", "530");
        addRoute(routes, "Delhi", "Jaipur", "280");
        addRoute(routes, "Delhi", "Agra", "230");
        addRoute(routes, "Bengaluru", "Chennai", "350");
        addRoute(routes, "Kolkata", "Patna", "600");
        return Collections.unmodifiableMap(routes);
    }

    private static void addRoute(Map<String, BigDecimal> routes, String cityA, String cityB, String km) {
        routes.put(routeKey(cityA, cityB), new BigDecimal(km));
    }

    private static String routeKey(String cityA, String cityB) {
        String a = normalize(cityA);
        String b = normalize(cityB);
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }

    private static String normalize(String city) {
        return city.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static String displayCity(String city) {
        return city.isEmpty() ? city : city.substring(0, 1).toUpperCase(Locale.ROOT) + city.substring(1);
    }
}
