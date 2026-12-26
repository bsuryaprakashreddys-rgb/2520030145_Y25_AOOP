import java.io.IOException;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;


public class CaseStudy2_LedgerPay {

    record ChargeRequest(String idempotencyKey, long amountPaise) {}
    record ChargeReceipt(String transactionId, String status) {}

    interface PaymentGateway {
        ChargeReceipt charge(ChargeRequest request) throws IOException, InterruptedException;
    }

    static class ServiceUnavailableException extends IOException {
        ServiceUnavailableException(String message) { super(message); }
    }

    static class RetryBudget {
        private final AtomicInteger tokens = new AtomicInteger(100);
        private static final int RETRY_COST = 5;
        private static final int MINIMUM_TOKENS = 20;
        private static final int MAX_TOKENS = 100;

        public void recordSuccess() {
            tokens.updateAndGet(current -> Math.min(MAX_TOKENS, current + 1));
        }

        
        public boolean tryConsumeRetry() {
            while (true) {
                int current = tokens.get();

                if (current < MINIMUM_TOKENS) {
                    return false;
                }

                if (tokens.compareAndSet(current, current - RETRY_COST)) {
                    return true;
                }
            }
        }

        public int availableTokens() {
            return tokens.get();
        }
    }

    static class ChaosPaymentProxy implements PaymentGateway {
        private final PaymentGateway delegate;
        private final Random random;

        ChaosPaymentProxy(PaymentGateway delegate) {
            this(delegate, new Random());
        }

        ChaosPaymentProxy(PaymentGateway delegate, Random random) {
            this.delegate = delegate;
            this.random = random;
        }

        @Override
        public ChargeReceipt charge(ChargeRequest req)
                throws IOException, InterruptedException {

            int outcome = random.nextInt(100);

            if (outcome < 10) {
                throw new ServiceUnavailableException("Injected HTTP 503");
            } else if (outcome < 20) {
                Thread.sleep(2_500);
            } else if (outcome < 30) {
                throw new IOException("Injected TCP connection reset");
            }

            return delegate.charge(req);
        }
    }

    static class LedgerPayService {
        private final PaymentGateway gateway;
        private final RetryBudget retryBudget;
        private final int maxRetries;

        LedgerPayService(PaymentGateway gateway, RetryBudget retryBudget, int maxRetries) {
            this.gateway = gateway;
            this.retryBudget = retryBudget;
            this.maxRetries = maxRetries;
        }

        ChargeReceipt createCharge(ChargeRequest request)
                throws IOException, InterruptedException {

            for (int attempt = 0; ; attempt++) {
                try {
                    ChargeReceipt receipt = gateway.charge(request);
                    retryBudget.recordSuccess();
                    return receipt;
                } catch (IOException ex) {
                    if (attempt >= maxRetries || !retryBudget.tryConsumeRetry()) {
                        throw ex;
                    }

                    long backoff = Math.min(2_000L, 200L * (1L << Math.min(attempt, 4)));
                    long jitter = new Random().nextLong(backoff + 1);
                    Thread.sleep(jitter);

                    
                }
            }
        }
    }

    static class DemoPaymentGateway implements PaymentGateway {
        @Override
        public ChargeReceipt charge(ChargeRequest request) {
            System.out.println("Processing charge with key: " + request.idempotencyKey());
            return new ChargeReceipt("TXN-" + request.idempotencyKey(), "CHARGED");
        }
    }

    public static void main(String[] args) {
        PaymentGateway gateway = new ChaosPaymentProxy(new DemoPaymentGateway());
        RetryBudget budget = new RetryBudget();
        LedgerPayService service = new LedgerPayService(gateway, budget, 3);

        try {
            ChargeReceipt receipt = service.createCharge(
                    new ChargeRequest("ORDER-9001", 45_000));
            System.out.println(receipt);
        } catch (IOException ex) {
            System.out.println("Charge could not be confirmed: " + ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            System.out.println("Interrupted while waiting.");
        }

        System.out.println("Remaining retry tokens: " + budget.availableTokens());
    }
}
