import java.util.*;

interface Product {
    String getName();
    double getPrice();
}

class Electronics implements Product {
    public String getName() { return "Laptop"; }
    public double getPrice() { return 50000; }
}

class Clothing implements Product {
    public String getName() { return "Jacket"; }
    public double getPrice() { return 2000; }
}

interface ProductFactory {
    Product createProduct();
}

class ElectronicsFactory implements ProductFactory {
    public Product createProduct() {
        return new Electronics();
    }
}

class ClothingFactory implements ProductFactory {
    public Product createProduct() {
        return new Clothing();
    }
}


interface ShoppingFactory {
    Product createProduct();
    String createPackaging();
}

class ElectronicsShoppingFactory implements ShoppingFactory {
    public Product createProduct() {
        return new Electronics();
    }

    public String createPackaging() {
        return "Electronic protective packaging";
    }
}

class ClothingShoppingFactory implements ShoppingFactory {
    public Product createProduct() {
        return new Clothing();
    }

    public String createPackaging() {
        return "Clothing packaging";
    }
}

interface Payment {
    void pay(double amount);
}

class UpiPayment implements Payment {
    public void pay(double amount) {
        System.out.println("Paid Rs." + amount + " using UPI");
    }
}

class CardPayment implements Payment {
    public void pay(double amount) {
        System.out.println("Paid Rs." + amount + " using Card");
    }
}

class CashPayment implements Payment {
    public void pay(double amount) {
        System.out.println("Paid Rs." + amount + " using Cash");
    }
}


interface Discount {
    double apply(double amount);
}

class NoDiscount implements Discount {
    public double apply(double amount) {
        return amount;
    }
}

class FestivalDiscount implements Discount {
    public double apply(double amount) {
        return amount * 0.90;
    }
}

class StudentDiscount implements Discount {
    public double apply(double amount) {
        return amount * 0.95;
    }
}

interface Delivery {
    void deliver();
}

class StandardDelivery implements Delivery {
    public void deliver() {
        System.out.println("Standard delivery selected");
    }
}

class ExpressDelivery implements Delivery {
    public void deliver() {
        System.out.println("Express delivery selected");
    }
}

class StorePickup implements Delivery {
    public void deliver() {
        System.out.println("Store pickup selected");
    }
}

class InternationalDelivery implements Delivery {
    public void deliver() {
        System.out.println("International delivery selected");
    }
}

class Order {
    private final String customer;
    private final Product product;
    private final int quantity;
    private final String address;

    private Order(Builder b) {
        customer = b.customer;
        product = b.product;
        quantity = b.quantity;
        address = b.address;
    }

    static class Builder {
        String customer;
        Product product;
        int quantity;
        String address;

        Builder customer(String value) {
            customer = value;
            return this;
        }

        Builder product(Product value) {
            product = value;
            return this;
        }

        Builder quantity(int value) {
            quantity = value;
            return this;
        }

        Builder address(String value) {
            address = value;
            return this;
        }

        Order build() {
            if (customer == null || product == null ||
                address == null || quantity <= 0) {
                throw new IllegalStateException("Invalid order");
            }
            return new Order(this);
        }
    }

    void display() {
        System.out.println("Customer: " + customer);
        System.out.println("Product: " + product.getName());
        System.out.println("Quantity: " + quantity);
        System.out.println("Address: " + address);
    }
}


class ProductPrototype implements Cloneable {
    String name;

    ProductPrototype(String name) {
        this.name = name;
    }

    public ProductPrototype clone() {
        try {
            return (ProductPrototype) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException(e);
        }
    }
}

class ConnectionPool {
    private final Queue<String> pool = new LinkedList<>();

    ConnectionPool(int size) {
        for (int i = 1; i <= size; i++) {
            pool.add("Connection-" + i);
        }
    }

    String acquire() {
        return pool.poll();
    }

    void release(String connection) {
        if (connection != null) pool.offer(connection);
    }
}


class OrderService {
    private final Payment payment;
    private final Discount discount;
    private final Delivery delivery;

    OrderService(Payment payment, Discount discount,
                 Delivery delivery) {
        this.payment = payment;
        this.discount = discount;
        this.delivery = delivery;
    }

    void process(double amount) {
        double finalAmount = discount.apply(amount);
        payment.pay(finalAmount);
        delivery.deliver();
    }
}

class Configuration {
    private static final Configuration INSTANCE =
        new Configuration();

    private Configuration() {}

    static Configuration getInstance() {
        return INSTANCE;
    }

    String getCurrency() {
        return "INR";
    }
}

public class ECommerceDemo {
    public static void main(String[] args) {

        System.out.println("E-COMMERCE PLATFORM");

        ProductFactory factory = new ElectronicsFactory();
        Product product = factory.createProduct();

        System.out.println("Factory Method: " + product.getName());

        ShoppingFactory family =
            new ElectronicsShoppingFactory();

        System.out.println("Abstract Factory: " +
            family.createPackaging());

        Order order = new Order.Builder()
            .customer("Chaitanya")
            .product(product)
            .quantity(2)
            .address("Hyderabad")
            .build();

        order.display();

        System.out.println("\nPayment and discount:");
        OrderService service = new OrderService(
            new UpiPayment(),
            new FestivalDiscount(),
            new ExpressDelivery()
        );

        service.process(product.getPrice());

        System.out.println("\nIndependent variation axes:");
        System.out.println("3 payment methods x 4 delivery methods = "
            + (3 * 4) + " combinations");

        System.out.println("\nPrototype:");
        ProductPrototype original =
            new ProductPrototype("Phone");

        ProductPrototype copy = original.clone();
        System.out.println("Cloned product: " + copy.name);

        System.out.println("\nObject Pool:");
        ConnectionPool pool = new ConnectionPool(2);
        String connection = pool.acquire();
        System.out.println("Acquired: " + connection);
        pool.release(connection);

        System.out.println("\nSingleton:");
        System.out.println(Configuration.getInstance().getCurrency());
    }
}