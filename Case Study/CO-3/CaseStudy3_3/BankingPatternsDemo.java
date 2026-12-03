import java.util.*;

interface PaymentGateway {
    void transfer(double amount);
}

class OldGateway {
    void makePayment(double value) {
        System.out.println("Old gateway transferred Rs." + value);
    }
}

class NewGateway {
    void sendMoney(String amount) {
        System.out.println("New gateway transferred Rs." + amount);
    }
}

class OldGatewayAdapter implements PaymentGateway {
    private final OldGateway gateway;

    OldGatewayAdapter(OldGateway gateway) {
        this.gateway = gateway;
    }

    public void transfer(double amount) {
        gateway.makePayment(amount);
    }
}

class NewGatewayAdapter implements PaymentGateway {
    private final NewGateway gateway;

    NewGatewayAdapter(NewGateway gateway) {
        this.gateway = gateway;
    }

    public void transfer(double amount) {
        gateway.sendMoney(String.valueOf(amount));
    }
}

interface Transaction {
    void execute(double amount);
}

class BasicTransaction implements Transaction {
    public void execute(double amount) {
        System.out.println("Processing transaction: Rs." + amount);
    }
}

abstract class TransactionDecorator implements Transaction {
    protected final Transaction transaction;

    TransactionDecorator(Transaction transaction) {
        this.transaction = transaction;
    }
}

class LoggingDecorator extends TransactionDecorator {
    LoggingDecorator(Transaction t) { super(t); }

    public void execute(double amount) {
        System.out.println("LOG: Transaction started");
        transaction.execute(amount);
    }
}

class SecurityDecorator extends TransactionDecorator {
    SecurityDecorator(Transaction t) { super(t); }

    public void execute(double amount) {
        System.out.println("SECURITY: Validating transaction");
        transaction.execute(amount);
    }
}


class SecureTransactionProxy implements Transaction {
    private final Transaction realTransaction;

    SecureTransactionProxy(Transaction transaction) {
        realTransaction = transaction;
    }

    public void execute(double amount) {
        if (amount <= 0) {
            System.out.println("Proxy blocked invalid transaction");
            return;
        }
        System.out.println("Proxy: Access granted");
        realTransaction.execute(amount);
    }
}


interface AccountComponent {
    double getBalance();
}

class BankAccount implements AccountComponent {
    private final String name;
    private final double balance;

    BankAccount(String name, double balance) {
        this.name = name;
        this.balance = balance;
    }

    public double getBalance() {
        return balance;
    }
}

class AccountGroup implements AccountComponent {
    private final List<AccountComponent> accounts =
        new ArrayList<>();

    void add(AccountComponent account) {
        accounts.add(account);
    }

    public double getBalance() {
        double total = 0;
        for (AccountComponent account : accounts) {
            total += account.getBalance();
        }
        return total;
    }
}


class TransactionType {
    private final String description;

    TransactionType(String description) {
        this.description = description;
    }

    void display(String account, double amount) {
        System.out.println(description + " | " +
            account + " | Rs." + amount);
    }
}

class TransactionTypeFactory {
    private static final Map<String, TransactionType> TYPES =
        new HashMap<>();

    static TransactionType getType(String name) {
        return TYPES.computeIfAbsent(
            name, TransactionType::new
        );
    }
}


interface NotificationChannel {
    void send(String message);
}

class SMSChannel implements NotificationChannel {
    public void send(String message) {
        System.out.println("SMS: " + message);
    }
}

class EmailChannel implements NotificationChannel {
    public void send(String message) {
        System.out.println("EMAIL: " + message);
    }
}

class AccountNotification {
    protected final NotificationChannel channel;

    AccountNotification(NotificationChannel channel) {
        this.channel = channel;
    }

    void notifyCustomer(String message) {
        channel.send(message);
    }
}


interface ValidationStrategy {
    boolean validate(double amount);
}

class StandardValidation implements ValidationStrategy {
    public boolean validate(double amount) {
        return amount > 0 && amount <= 100000;
    }
}

class HighValueValidation implements ValidationStrategy {
    public boolean validate(double amount) {
        return amount > 0 && amount <= 1000000;
    }
}


interface TransactionObserver {
    void update(String event);
}

class CustomerNotifier implements TransactionObserver {
    public void update(String event) {
        System.out.println("Customer notification: " + event);
    }
}

class AuditLogger implements TransactionObserver {
    public void update(String event) {
        System.out.println("Audit log: " + event);
    }
}

class TransactionEventPublisher {
    private final List<TransactionObserver> observers =
        new ArrayList<>();

    void subscribe(TransactionObserver observer) {
        observers.add(observer);
    }

    void publish(String event) {
        // Synchronous delivery, in subscription order.
        for (TransactionObserver observer : observers) {
            observer.update(event);
        }
    }
}


interface Command {
    void execute();
}

class TransferCommand implements Command {
    private final PaymentGateway gateway;
    private final double amount;

    TransferCommand(PaymentGateway gateway, double amount) {
        this.gateway = gateway;
        this.amount = amount;
    }

    public void execute() {
        gateway.transfer(amount);
    }
}

abstract class ApprovalHandler {
    protected ApprovalHandler next;

    ApprovalHandler setNext(ApprovalHandler next) {
        this.next = next;
        return next;
    }

    abstract void approve(double amount);
}

class ManagerHandler extends ApprovalHandler {
    void approve(double amount) {
        if (amount <= 10000) {
            System.out.println("Manager approved Rs." + amount);
        } else if (next != null) {
            next.approve(amount);
        }
    }
}

class DirectorHandler extends ApprovalHandler {
    void approve(double amount) {
        if (amount <= 100000) {
            System.out.println("Director approved Rs." + amount);
        } else {
            System.out.println("Requires higher authorization");
        }
    }
}


abstract class DisputeProcess {
    final void process() {
        receive();
        investigate();
        resolve();
    }

    void receive() {
        System.out.println("Dispute received");
    }

    abstract void investigate();

    void resolve() {
        System.out.println("Dispute resolved");
    }
}

class PaymentDispute extends DisputeProcess {
    void investigate() {
        System.out.println("Investigating payment records");
    }
}


interface AccountVisitor {
    void visit(SavingsAccount account);
}

class SavingsAccount {
    void accept(AccountVisitor visitor) {
        visitor.visit(this);
    }
}

class AccountAuditVisitor implements AccountVisitor {
    public void visit(SavingsAccount account) {
        System.out.println("Savings account audited");
    }
}


class BankingMediator {
    void coordinate(String message) {
        System.out.println("Mediator coordinates: " + message);
    }
}


enum State {
    CREATED, VALIDATED, PROCESSING, SUCCESS, FAILED
}

class TransactionMachine {
    private State state = State.CREATED;

    void move(State next) {
        boolean valid =
            (state == State.CREATED && next == State.VALIDATED) ||
            (state == State.VALIDATED && next == State.PROCESSING) ||
            (state == State.PROCESSING &&
                (next == State.SUCCESS || next == State.FAILED));

        if (!valid) {
            System.out.println("Invalid transition: " +
                state + " -> " + next);
            return;
        }

        state = next;
        System.out.println("Transaction state: " + state);
    }
}

public class BankingPatternsDemo {
    public static void main(String[] args) {

        System.out.println("BANKING APPLICATION");

        
        PaymentGateway oldAdapter =
            new OldGatewayAdapter(new OldGateway());

        PaymentGateway newAdapter =
            new NewGatewayAdapter(new NewGateway());

        oldAdapter.transfer(1000);
        newAdapter.transfer(2000);

    
        System.out.println("\nTransaction processing stack:");

        Transaction transaction = new BasicTransaction();
        transaction = new LoggingDecorator(transaction);
        transaction = new SecurityDecorator(transaction);

        Transaction proxy = new SecureTransactionProxy(transaction);
        proxy.execute(500);

        
        System.out.println("\nComposite account:");

        AccountGroup group = new AccountGroup();
        group.add(new BankAccount("Savings", 5000));
        group.add(new BankAccount("Current", 10000));

        System.out.println("Combined balance: Rs." +
            group.getBalance());


        System.out.println("\nFlyweight:");

        TransactionType deposit =
            TransactionTypeFactory.getType("DEPOSIT");

        deposit.display("Savings", 1000);
        deposit.display("Current", 2000);

        
        System.out.println("\nBridge:");

        AccountNotification notification =
            new AccountNotification(new SMSChannel());

        notification.notifyCustomer("Transaction completed");

        System.out.println("\nStrategy:");

        ValidationStrategy validation =
            new StandardValidation();

        System.out.println("Amount valid: " +
            validation.validate(5000));

      
        System.out.println("\nObserver:");

        TransactionEventPublisher publisher =
            new TransactionEventPublisher();

        publisher.subscribe(new CustomerNotifier());
        publisher.subscribe(new AuditLogger());

        publisher.publish("Money transferred");

        
        System.out.println("\nCommand:");

        Command command = new TransferCommand(oldAdapter, 3000);
        command.execute();

      
        System.out.println("\nApproval chain:");

        ApprovalHandler manager = new ManagerHandler();
        manager.setNext(new DirectorHandler());

        manager.approve(50000);

       
        System.out.println("\nTemplate Method:");

        new PaymentDispute().process();

        
        System.out.println("\nVisitor:");

        new SavingsAccount().accept(new AccountAuditVisitor());

       
        System.out.println("\nMediator:");

        new BankingMediator().coordinate("Payment and audit services");

        
        System.out.println("\nFive Boolean flags produce " +
            (int) Math.pow(2, 5) + " combinations.");

        System.out.println("Not all combinations should be allowed.");

        System.out.println("\nTransaction lifecycle:");

        TransactionMachine machine = new TransactionMachine();
        machine.move(State.VALIDATED);
        machine.move(State.PROCESSING);
        machine.move(State.SUCCESS);
        machine.move(State.FAILED); 
    }
}