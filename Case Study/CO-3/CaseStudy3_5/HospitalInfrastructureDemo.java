import java.lang.annotation.*;
import java.lang.reflect.*;
import java.util.*;


@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface SingleResponsibility {
    int maxPublicMethods() default 5;
}


class Patient {
    private final String name;
    private final int age;
    private boolean admitted;

    Patient(String name, int age) {
        if (name == null || name.isBlank() || age < 0) {
            throw new IllegalArgumentException("Invalid patient details");
        }

        this.name = name;
        this.age = age;
        this.admitted = false;
    }

    public void admit() {
        if (admitted) {
            throw new IllegalStateException("Patient already admitted");
        }

        admitted = true;
        System.out.println(name + " admitted successfully");
    }

    public void discharge() {
        if (!admitted) {
            throw new IllegalStateException("Patient is not admitted");
        }

        admitted = false;
        System.out.println(name + " discharged successfully");
    }

    public String getName() {
        return name;
    }

    public boolean isAdmitted() {
        return admitted;
    }
}


@SingleResponsibility
class PatientRegistrationService {
    public Patient register(String name, int age) {
        Patient patient = new Patient(name, age);
        System.out.println("Patient registered: " + patient.getName());
        return patient;
    }
}

@SingleResponsibility
class BillingService {
    public double calculateBill(double consultation,
                                double equipment,
                                double room) {
        if (consultation < 0 || equipment < 0 || room < 0) {
            throw new IllegalArgumentException("Invalid bill amount");
        }

        return consultation + equipment + room;
    }
}

@SingleResponsibility
class MaintenanceService {
    public void scheduleMaintenance(String equipment) {
        System.out.println(
            "Maintenance scheduled for " + equipment
        );
    }
}


interface Facility {
    void display(int level);
}

class HospitalRoom implements Facility {
    private final String name;

    HospitalRoom(String name) {
        this.name = name;
    }

    public void display(int level) {
        System.out.println("  ".repeat(level) + "Room: " + name);
    }
}

class HospitalDepartment implements Facility {
    private final String name;
    private final List<Facility> facilities = new ArrayList<>();

    HospitalDepartment(String name) {
        this.name = name;
    }

    public void add(Facility facility) {
        facilities.add(facility);
    }

    public void display(int level) {
        System.out.println(
            "  ".repeat(level) + "Department: " + name
        );

        for (Facility facility : facilities) {
            facility.display(level + 1);
        }
    }
}


interface DiagnosticGateway {
    String performTest(String patientName);
}


class ExternalLabSystem {
    public String runDiagnostic(String patient) {
        return "Diagnostic report generated for " + patient;
    }
}


class DiagnosticAdapter implements DiagnosticGateway {
    private final ExternalLabSystem lab;

    DiagnosticAdapter(ExternalLabSystem lab) {
        this.lab = lab;
    }

    public String performTest(String patientName) {
        return lab.runDiagnostic(patientName);
    }
}


abstract class DiagnosticDecorator implements DiagnosticGateway {
    protected final DiagnosticGateway gateway;

    DiagnosticDecorator(DiagnosticGateway gateway) {
        this.gateway = gateway;
    }
}

class DiagnosticLoggingDecorator extends DiagnosticDecorator {
    DiagnosticLoggingDecorator(DiagnosticGateway gateway) {
        super(gateway);
    }

    public String performTest(String patientName) {
        System.out.println("LOG: Diagnostic request started");

        String result = gateway.performTest(patientName);

        System.out.println("LOG: Diagnostic request completed");
        return result;
    }
}

class DiagnosticRetryDecorator extends DiagnosticDecorator {
    DiagnosticRetryDecorator(DiagnosticGateway gateway) {
        super(gateway);
    }

    public String performTest(String patientName) {
        int attempts = 0;

        while (attempts < 2) {
            attempts++;

            try {
                return gateway.performTest(patientName);
            } catch (RuntimeException e) {
                System.out.println("Retry attempt " + attempts);
                if (attempts == 2) {
                    throw e;
                }
            }
        }

        throw new IllegalStateException("Diagnostic failed");
    }
}

class DiagnosticProxy implements DiagnosticGateway {
    private final DiagnosticGateway realGateway;

    DiagnosticProxy(DiagnosticGateway gateway) {
        realGateway = gateway;
    }

    public String performTest(String patientName) {
        if (patientName == null || patientName.isBlank()) {
            throw new IllegalArgumentException("Patient name required");
        }

        System.out.println("PROXY: Access validation successful");
        return realGateway.performTest(patientName);
    }
}


class HospitalTests {
    static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("TEST FAILED: " + message);
        }

        System.out.println("TEST PASSED: " + message);
    }

    static void testPatientRegistration() {
        Patient patient =
            new PatientRegistrationService().register("Ravi", 30);

        check(patient.getName().equals("Ravi"),
            "Patient registration");

        check(!patient.isAdmitted(),
            "Patient initially not admitted");
    }

    static void testAdmission() {
        Patient patient = new Patient("Ravi", 30);

        patient.admit();

        check(patient.isAdmitted(),
            "Patient admission");

        patient.discharge();

        check(!patient.isAdmitted(),
            "Patient discharge");
    }

    static void testBilling() {
        BillingService billing = new BillingService();

        double amount = billing.calculateBill(500, 1000, 2000);

        check(amount == 3500,
            "Billing calculation");
    }

    static void testDiagnostic() {
        DiagnosticGateway gateway =
            new DiagnosticProxy(
                new DiagnosticLoggingDecorator(
                    new DiagnosticAdapter(new ExternalLabSystem())
                )
            );

        String result = gateway.performTest("Ravi");

        check(result.contains("Ravi"),
            "Diagnostic gateway integration");
    }
}

class DesignValidator {
    static void validate(Class<?>... classes) {
        boolean failed = false;

        for (Class<?> clazz : classes) {
            SingleResponsibility annotation =
                clazz.getAnnotation(SingleResponsibility.class);

            if (annotation == null) {
                continue;
            }

            int publicMethods = 0;

            for (Method method : clazz.getDeclaredMethods()) {
                if (Modifier.isPublic(method.getModifiers())) {
                    publicMethods++;
                }
            }

            System.out.println(
                "\nChecking " + clazz.getSimpleName()
            );

            System.out.println(
                "Public methods: " + publicMethods
            );

            if (publicMethods > annotation.maxPublicMethods()) {
                System.out.println("DESIGN RULE VIOLATED");
                failed = true;
            } else {
                System.out.println("DESIGN RULE PASSED");
            }
        }

        if (failed) {
            throw new AssertionError(
                "Design validation failed. Build must fail."
            );
        }
    }
}


class RefactoringPlan {
    static void display() {
        System.out.println("\nFIVE-COMMIT REFACTORING PLAN");

        System.out.println(
            "Commit 1: Add characterization tests for existing behaviour."
        );

        System.out.println(
            "Commit 2: Extract patient registration into its own service."
        );

        System.out.println(
            "Commit 3: Extract billing and maintenance responsibilities."
        );

        System.out.println(
            "Commit 4: Introduce diagnostic gateway and facility hierarchy."
        );

        System.out.println(
            "Commit 5: Add reflection-based design validation and cleanup."
        );

        System.out.println(
            "Run characterization tests after every commit."
        );
    }
}

public class HospitalInfrastructureDemo {
    public static void main(String[] args) {

        System.out.println("HOSPITAL INFRASTRUCTURE MANAGEMENT");

        
        System.out.println("\n1. Patient management:");

        PatientRegistrationService registration =
            new PatientRegistrationService();

        Patient patient = registration.register("Ravi", 30);

        patient.admit();
        patient.discharge();

        
        System.out.println("\n2. Billing:");

        BillingService billing = new BillingService();

        double total = billing.calculateBill(500, 1000, 2000);

        System.out.println("Total bill: Rs." + total);

        
        System.out.println("\n3. Equipment maintenance:");

        MaintenanceService maintenance = new MaintenanceService();

        maintenance.scheduleMaintenance("MRI Scanner");

        
        System.out.println("\n4. Hospital facility hierarchy:");

        HospitalDepartment hospital =
            new HospitalDepartment("Main Hospital");

        HospitalDepartment emergency =
            new HospitalDepartment("Emergency Department");

        emergency.add(new HospitalRoom("Emergency Room 1"));
        emergency.add(new HospitalRoom("Emergency Room 2"));

        HospitalDepartment diagnostics =
            new HospitalDepartment("Diagnostics Department");

        diagnostics.add(new HospitalRoom("X-Ray Room"));
        diagnostics.add(new HospitalRoom("MRI Room"));

        hospital.add(emergency);
        hospital.add(diagnostics);

        hospital.display(0);

        
        System.out.println("\n5. Diagnostic integration:");

        DiagnosticGateway diagnostic =
            new DiagnosticProxy(
                new DiagnosticLoggingDecorator(
                    new DiagnosticRetryDecorator(
                        new DiagnosticAdapter(new ExternalLabSystem())
                    )
                )
            );

        System.out.println(diagnostic.performTest("Ravi"));

        
        System.out.println("\n6. Characterization tests:");

        HospitalTests.testPatientRegistration();
        HospitalTests.testAdmission();
        HospitalTests.testBilling();
        HospitalTests.testDiagnostic();

        
        RefactoringPlan.display();

    
        System.out.println("\n7. Reflection-based design validation:");

        DesignValidator.validate(
            PatientRegistrationService.class,
            BillingService.class,
            MaintenanceService.class
        );

        
        System.out.println("\n8. Design evaluation:");

        System.out.println("Coupling: Reduced through interfaces.");
        System.out.println("Cohesion: Each service has one responsibility.");
        System.out.println("Dependency direction: Domain uses abstractions.");
        System.out.println("Testability: Services can be tested independently.");
        System.out.println("Blast radius: Changes remain within smaller modules.");

        System.out.println("\nYAGNI:");
        System.out.println(
            "Do not introduce a design pattern unless it solves " +
            "an actual requirement."
        );

        System.out.println(
            "A simple class is preferable when abstraction adds " +
            "no practical benefit."
        );

        System.out.println("\nALL HOSPITAL DEMONSTRATIONS COMPLETED.");
    }
}