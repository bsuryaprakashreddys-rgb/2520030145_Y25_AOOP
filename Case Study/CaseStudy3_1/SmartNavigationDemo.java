import java.util.*;

interface GPSPort {
    String getCurrentLocation();
}

interface RouteRepository {
    void saveRoute(String route);
}

interface NotificationPort {
    void notifyDelivery(String message);
}

class SimulatedGPSAdapter implements GPSPort {
    public String getCurrentLocation() {
        return "Hyderabad";
    }
}

class MemoryRouteRepository implements RouteRepository {
    private final List<String> routes = new ArrayList<>();

    public void saveRoute(String route) {
        routes.add(route);
        System.out.println("Route saved: " + route);
    }
}

class ConsoleNotificationAdapter implements NotificationPort {
    public void notifyDelivery(String message) {
        System.out.println("Notification: " + message);
    }
}

class NavigationService {
    private final GPSPort gps;
    private final RouteRepository repository;
    private final NotificationPort notifier;

    NavigationService(GPSPort gps,
                      RouteRepository repository,
                      NotificationPort notifier) {
        this.gps = gps;
        this.repository = repository;
        this.notifier = notifier;
    }

    public String calculateRoute(String destination) {
        String start = gps.getCurrentLocation();
        String route = start + " -> " + destination;

        repository.saveRoute(route);
        notifier.notifyDelivery("Route created: " + route);

        return route;
    }

    
    public static int calculateDistance(int x1, int y1,
                                        int x2, int y2) {
        return (int) Math.sqrt(
            Math.pow(x2 - x1, 2) +
            Math.pow(y2 - y1, 2)
        );
    }
}


class Customer {
    private final String name;

    Customer(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}

class Delivery {
    private final Customer customer;

    Delivery(Customer customer) {
        this.customer = customer;
    }

    public String getCustomerName() {
        return customer.getName();
    }
}

class BlastRadius {
    static void calculate(int affectedClasses,
                          int dependencyDepth,
                          int dependentModules,
                          int effortHours) {
        int score = affectedClasses +
                    dependencyDepth +
                    dependentModules +
                    effortHours;

        System.out.println("\nBlast Radius Analysis");
        System.out.println("Affected classes: " + affectedClasses);
        System.out.println("Dependency depth: " + dependencyDepth);
        System.out.println("Dependent modules: " + dependentModules);
        System.out.println("Estimated effort: " + effortHours + " hours");
        System.out.println("Combined indicator: " + score);
    }
}

// COMPOSITION ROOT
public class SmartNavigationDemo {
    public static void main(String[] args) {

        
        GPSPort gps = new SimulatedGPSAdapter();
        RouteRepository repository = new MemoryRouteRepository();
        NotificationPort notification =
            new ConsoleNotificationAdapter();

        NavigationService navigation =
            new NavigationService(gps, repository, notification);

        System.out.println("SMART NAVIGATION SYSTEM");
        System.out.println(navigation.calculateRoute("Warangal"));

        System.out.println("\nInfrastructure-free calculation:");
        System.out.println("Distance: " +
            NavigationService.calculateDistance(0, 0, 3, 4));

        Delivery delivery =
            new Delivery(new Customer("Chaitanya"));

        System.out.println("\nLaw of Demeter:");
        System.out.println("Customer: " + delivery.getCustomerName());

        BlastRadius.calculate(8, 4, 5, 12);

        System.out.println("\nCohesion example:");
        System.out.println("Method-field relationship:");
        System.out.println("calculateRoute -> gps, repository, notifier");
        System.out.println("calculateDistance -> no infrastructure fields");
    }
}