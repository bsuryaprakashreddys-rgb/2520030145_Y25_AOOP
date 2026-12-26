import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;


public class CaseStudy1_WayPoint {

    sealed interface WayPointFailure
            permits InsufficientBalance, UpiTimeout, PaymentRejected {}

    record InsufficientBalance(long requiredPaise, long availablePaise)
            implements WayPointFailure {}

    record UpiTimeout(String txnId, int attempt)
            implements WayPointFailure {}

    record PaymentRejected(String reason) implements WayPointFailure {}

    sealed interface Result<T, E> permits Result.Ok, Result.Err {
        record Ok<T, E>(T value) implements Result<T, E> {}
        record Err<T, E>(E error) implements Result<T, E> {}
    }

    record ExitReceipt(String ticketId, String transactionId, long amountPaise) {}

    interface UpiGateway {
       
        String debit(String idempotencyKey, long amountPaise)
                throws UpiTimeoutException, PaymentRejectedException;
    }

    static class UpiTimeoutException extends Exception {
        UpiTimeoutException(String message) { super(message); }
    }

    static class PaymentRejectedException extends Exception {
        PaymentRejectedException(String message) { super(message); }
    }

    static class WayPointCheckoutService {
        private static final long BASE_DELAY_MS = 200;
        private static final long MAX_DELAY_MS = 2_000;
        private static final int MAX_RETRIES = 3;

        private final UpiGateway gateway;

        WayPointCheckoutService(UpiGateway gateway) {
            this.gateway = gateway;
        }

        
        long computeBackoffWithJitter(int attempt) {
            if (attempt < 0) {
                throw new IllegalArgumentException("attempt cannot be negative");
            }

            long exponential;
            if (attempt >= 4) {
                exponential = MAX_DELAY_MS;
            } else {
                exponential = BASE_DELAY_MS * (1L << attempt);
            }

            long cap = Math.min(MAX_DELAY_MS, exponential);
            return ThreadLocalRandom.current().nextLong(cap + 1);
        }

        Result<ExitReceipt, WayPointFailure> settleExit(
                String ticketId, long farePaise, long balancePaise) {

            
            if (ticketId == null || ticketId.isBlank()) {
                throw new IllegalArgumentException("ticketId must not be null or blank");
            }
            if (farePaise < 0 || balancePaise < 0) {
                throw new IllegalArgumentException("fare and balance must be non-negative");
            }

            if (balancePaise < farePaise) {
                return new Result.Err<>(
                        new InsufficientBalance(farePaise, balancePaise));
            }

           
            String idempotencyKey = "WAYPOINT-EXIT-" + ticketId;

            for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
                try {
                    String txnId = gateway.debit(idempotencyKey, farePaise);
                    return new Result.Ok<>(
                            new ExitReceipt(ticketId, txnId, farePaise));
                } catch (PaymentRejectedException ex) {
                    return new Result.Err<>(new PaymentRejected(ex.getMessage()));
                } catch (UpiTimeoutException ex) {
                    if (attempt == MAX_RETRIES) {
                        return new Result.Err<>(new UpiTimeout(idempotencyKey, attempt + 1));
                    }

                    try {
                        Thread.sleep(computeBackoffWithJitter(attempt));
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        return new Result.Err<>(
                                new UpiTimeout(idempotencyKey, attempt + 1));
                    }
                }
            }

            
            return new Result.Err<>(new UpiTimeout(idempotencyKey, MAX_RETRIES + 1));
        }
    }

    
    static class DemoUpiGateway implements UpiGateway {
        @Override
        public String debit(String idempotencyKey, long amountPaise) {
            System.out.println("UPI debit: key=" + idempotencyKey
                    + ", amountPaise=" + amountPaise);
            return UUID.randomUUID().toString();
        }
    }

    public static void main(String[] args) {
        WayPointCheckoutService service =
                new WayPointCheckoutService(new DemoUpiGateway());

        Result<ExitReceipt, WayPointFailure> result =
                service.settleExit("TICKET-101", 15_000, 20_000);

        if (result instanceof Result.Ok<ExitReceipt, WayPointFailure> ok) {
            System.out.println("Payment successful: " + ok.value());
        } else if (result instanceof Result.Err<ExitReceipt, WayPointFailure> err) {
            System.out.println("Payment not confirmed: " + err.error());
        }
    }
}
