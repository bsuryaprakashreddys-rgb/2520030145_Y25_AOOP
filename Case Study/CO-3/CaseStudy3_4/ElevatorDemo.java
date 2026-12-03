import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.*;


enum ElevatorState {
    IDLE,
    MOVING_UP,
    MOVING_DOWN,
    DOOR_OPEN,
    EMERGENCY,
    MAINTENANCE
}


class ElevatorEvent {
    final String type;
    final int floor;
    final String message;

    ElevatorEvent(String type, int floor, String message) {
        this.type = type;
        this.floor = floor;
        this.message = message;
    }

    public String toString() {
        return type + " at floor " + floor + ": " + message;
    }
}


interface ElevatorObserver {
    void update(ElevatorEvent event);
}

class PassengerDisplay implements ElevatorObserver {
    public void update(ElevatorEvent event) {
        System.out.println("DISPLAY: " + event);
    }
}

class MaintenanceMonitor implements ElevatorObserver {
    public void update(ElevatorEvent event) {
        if (event.type.equals("EMERGENCY")) {
            System.out.println("MAINTENANCE ALERT: " + event);
        }
    }
}


class ElevatorEventPublisher {
    private final List<ElevatorObserver> observers =
        new CopyOnWriteArrayList<>();

    public void subscribe(ElevatorObserver observer) {
        observers.add(observer);
    }

    public void unsubscribe(ElevatorObserver observer) {
        observers.remove(observer);
    }

    
    public void publish(ElevatorEvent event) {
        for (ElevatorObserver observer : observers) {
            observer.update(event);
        }
    }
}

interface MovementStrategy {
    ElevatorState nextState(int currentFloor, int targetFloor);
}

class NormalMovement implements MovementStrategy {
    public ElevatorState nextState(int currentFloor, int targetFloor) {
        if (targetFloor > currentFloor) {
            return ElevatorState.MOVING_UP;
        }

        if (targetFloor < currentFloor) {
            return ElevatorState.MOVING_DOWN;
        }

        return ElevatorState.IDLE;
    }
}

class EnergySavingMovement implements MovementStrategy {
    public ElevatorState nextState(int currentFloor, int targetFloor) {
        System.out.println("Energy-saving mode enabled");
        return new NormalMovement()
            .nextState(currentFloor, targetFloor);
    }
}


class ElevatorController {
    private ElevatorState state = ElevatorState.IDLE;
    private int currentFloor = 0;

    private MovementStrategy strategy;
    private final ElevatorEventPublisher publisher;

    ElevatorController(ElevatorEventPublisher publisher,
                       MovementStrategy strategy) {
        this.publisher = publisher;
        this.strategy = strategy;
    }

    public void setStrategy(MovementStrategy strategy) {
        this.strategy = strategy;
    }

    public ElevatorState getState() {
        return state;
    }

    public int getCurrentFloor() {
        return currentFloor;
    }

    public void requestFloor(int floor) {
        if (floor < 0 || floor > 20) {
            System.out.println("Invalid floor");
            return;
        }

        if (state == ElevatorState.EMERGENCY ||
            state == ElevatorState.MAINTENANCE) {
            System.out.println("Elevator cannot accept requests");
            return;
        }

        publisher.publish(new ElevatorEvent(
            "REQUEST", floor, "Floor requested"
        ));

        state = strategy.nextState(currentFloor, floor);

        if (state == ElevatorState.IDLE) {
            System.out.println("Already at requested floor");
            return;
        }

        System.out.println("Elevator state: " + state);

        currentFloor = floor;
        state = ElevatorState.DOOR_OPEN;

        publisher.publish(new ElevatorEvent(
            "ARRIVAL", currentFloor, "Elevator arrived; doors opened"
        ));
    }

    public void closeDoor() {
        if (state == ElevatorState.DOOR_OPEN) {
            state = ElevatorState.IDLE;
            System.out.println("Doors closed. Elevator is idle.");
        } else {
            System.out.println("Cannot close door in current state");
        }
    }

    public void emergencyStop() {
        state = ElevatorState.EMERGENCY;

        publisher.publish(new ElevatorEvent(
            "EMERGENCY", currentFloor, "Emergency stop activated"
        ));
    }

    public void startMaintenance() {
        state = ElevatorState.MAINTENANCE;
        System.out.println("Maintenance mode activated");
    }

    public void finishMaintenance() {
        if (state == ElevatorState.MAINTENANCE) {
            state = ElevatorState.IDLE;
            System.out.println("Maintenance completed");
        }
    }

    public void resetEmergency() {
        if (state == ElevatorState.EMERGENCY) {
            state = ElevatorState.IDLE;
            System.out.println("Emergency reset completed");
        }
    }
}


interface ElevatorCommand {
    void execute();
}

class RequestFloorCommand implements ElevatorCommand {
    private final ElevatorController controller;
    private final int floor;

    RequestFloorCommand(ElevatorController controller, int floor) {
        this.controller = controller;
        this.floor = floor;
    }

    public void execute() {
        controller.requestFloor(floor);
    }
}

class EmergencyCommand implements ElevatorCommand {
    private final ElevatorController controller;

    EmergencyCommand(ElevatorController controller) {
        this.controller = controller;
    }

    public void execute() {
        controller.emergencyStop();
    }
}

abstract class RequestHandler {
    protected RequestHandler next;

    public RequestHandler setNext(RequestHandler next) {
        this.next = next;
        return next;
    }

    abstract void handle(int floor);
}

class FloorValidationHandler extends RequestHandler {
    public void handle(int floor) {
        if (floor < 0 || floor > 20) {
            System.out.println("Request rejected: invalid floor");
        } else if (next != null) {
            next.handle(floor);
        }
    }
}

class MaintenanceCheckHandler extends RequestHandler {
    private final ElevatorController controller;

    MaintenanceCheckHandler(ElevatorController controller) {
        this.controller = controller;
    }

    public void handle(int floor) {
        if (controller.getState() == ElevatorState.MAINTENANCE) {
            System.out.println("Request rejected: maintenance mode");
        } else if (next != null) {
            next.handle(floor);
        }
    }
}

class RequestExecutionHandler extends RequestHandler {
    private final ElevatorController controller;

    RequestExecutionHandler(ElevatorController controller) {
        this.controller = controller;
    }

    public void handle(int floor) {
        new RequestFloorCommand(controller, floor).execute();
    }
}


class FloorRequest {
    final int floor;

    FloorRequest(int floor) {
        this.floor = floor;
    }

    public String toString() {
        return "Floor " + floor;
    }
}

public class ElevatorDemo {
    public static void main(String[] args) {

        System.out.println("SMART ELEVATOR MANAGEMENT SYSTEM");

        
        System.out.println("\nBoolean flag analysis:");
        System.out.println("4 Boolean flags produce " +
            (int) Math.pow(2, 4) + " combinations.");

        System.out.println(
            "Many combinations are invalid, such as moving and " +
            "maintenance mode simultaneously."
        );

        System.out.println("\nExample valid state model:");
        System.out.println("IDLE -> MOVING_UP -> DOOR_OPEN -> IDLE");
        System.out.println("IDLE -> MOVING_DOWN -> DOOR_OPEN -> IDLE");
        System.out.println("Any operational state -> EMERGENCY");
        System.out.println("IDLE -> MAINTENANCE -> IDLE");

        
        System.out.println("\nObserver pattern:");

        ElevatorEventPublisher publisher =
            new ElevatorEventPublisher();

        PassengerDisplay display = new PassengerDisplay();
        MaintenanceMonitor monitor = new MaintenanceMonitor();

        publisher.subscribe(display);
        publisher.subscribe(monitor);

        
        ElevatorController controller =
            new ElevatorController(publisher, new NormalMovement());

        controller.requestFloor(5);
        controller.closeDoor();

        controller.setStrategy(new EnergySavingMovement());
        controller.requestFloor(2);
        controller.closeDoor();

    
        System.out.println("\nCommand pattern:");

        ElevatorCommand emergency =
            new EmergencyCommand(controller);

        emergency.execute();
        controller.resetEmergency();

        
        System.out.println("\nChain of Responsibility:");

        RequestHandler validation = new FloorValidationHandler();
        RequestHandler maintenance = new MaintenanceCheckHandler(controller);
        RequestHandler execution = new RequestExecutionHandler(controller);

        validation.setNext(maintenance).setNext(execution);

        validation.handle(8);
        validation.handle(30);

    
        System.out.println("\nFunctional interfaces:");

        Predicate<Integer> validFloor =
            floor -> floor >= 0 && floor <= 20;

        Function<Integer, String> floorLabel =
            floor -> "Floor number: " + floor;

        Consumer<String> announcement =
            message -> System.out.println("Announcement: " + message);

        Supplier<Integer> defaultFloor =
            () -> 0;

        System.out.println("Floor 5 valid: " + validFloor.test(5));
        System.out.println(floorLabel.apply(5));

        announcement.accept("Elevator is arriving");
        System.out.println("Default floor: " + defaultFloor.get());

        
        System.out.println("\nJava Streams:");

        List<FloorRequest> requests = Arrays.asList(
            new FloorRequest(2),
            new FloorRequest(5),
            new FloorRequest(8),
            new FloorRequest(15),
            new FloorRequest(25)
        );

        
        requests.stream()
            .filter(r -> validFloor.test(r.floor))
            .map(r -> floorLabel.apply(r.floor))
            .forEach(System.out::println);

        
        System.out.println("\nStream laziness:");

        var stream = requests.stream()
            .filter(r -> {
                System.out.println("Checking " + r.floor);
                return r.floor < 10;
            });

        System.out.println("Intermediate operation created.");
        System.out.println("No filtering has occurred yet.");

        long count = stream.count();
        System.out.println("Matching requests: " + count);

        
        System.out.println("\nParallel stream demonstration:");

        requests.parallelStream()
            .filter(r -> validFloor.test(r.floor))
            .forEach(r ->
                System.out.println(
                    Thread.currentThread().getName() +
                    " processed " + r.floor
                )
            );

        System.out.println(
            "Parallel streams may change execution order and " +
            "require thread-safe operations."
        );

        publisher.unsubscribe(display);
        System.out.println("\nPassenger display unsubscribed.");
    }
}