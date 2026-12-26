import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class CaseStudy4_FleetMatch {

    sealed interface EtaResult permits EtaAvailable, EtaUnavailable {}
    record EtaAvailable(int seconds) implements EtaResult {}
    record EtaUnavailable(String reason) implements EtaResult {}

    interface EtaGateway {
        int fetchEtaSeconds(String driverId) throws Exception;
    }

    static class ResilientEtaClient {
        private final EtaGateway gateway;
        private static final long TIMEOUT_MS = 500;
        private static final long BASE_BACKOFF_MS = 100;
        private static final long MAX_BACKOFF_MS = 500;

        ResilientEtaClient(EtaGateway gateway) {
            this.gateway = gateway;
        }

       
        public EtaResult fetchEtaWithTimeoutAndRetry(String driverId, int maxRetries) {
            if (driverId == null || driverId.isBlank()) {
                throw new IllegalArgumentException("driverId must not be null or blank");
            }
            if (maxRetries < 0) {
                throw new IllegalArgumentException("maxRetries cannot be negative");
            }

            for (int attempt = 0; attempt <= maxRetries; attempt++) {
                try {
                    CompletableFuture<Integer> future =
                            CompletableFuture.supplyAsync(() -> {
                                try {
                                    return gateway.fetchEtaSeconds(driverId);
                                } catch (Exception ex) {
                                    throw new CompletionException(ex);
                                }
                            });

                    int seconds = future
                            .orTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
                            .get();

                    return new EtaAvailable(seconds);

                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();

                   
                    if (attempt == maxRetries) {
                        if (cause instanceof TimeoutException) {
                            return new EtaUnavailable("ETA service timed out after "
                                    + (attempt + 1) + " attempts");
                        }
                        return new EtaUnavailable(
                                cause == null ? "ETA request failed" : cause.getMessage());
                    }

                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return new EtaUnavailable("ETA request interrupted");
                }

                if (attempt < maxRetries) {
                    long exponential = Math.min(
                            MAX_BACKOFF_MS,
                            BASE_BACKOFF_MS * (1L << Math.min(attempt, 10))
                    );
                    long jitter = ThreadLocalRandom.current().nextLong(exponential + 1);

                    try {
                        Thread.sleep(jitter);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        return new EtaUnavailable("Retry backoff interrupted");
                    }
                }
            }

            return new EtaUnavailable("ETA unavailable");
        }
    }

    static class DemoEtaGateway implements EtaGateway {
        @Override
        public int fetchEtaSeconds(String driverId) {
            return 420;
        }
    }

    public static void main(String[] args) {
        ResilientEtaClient client = new ResilientEtaClient(new DemoEtaGateway());

        EtaResult result = client.fetchEtaWithTimeoutAndRetry("DRIVER-7", 2);

        if (result instanceof EtaAvailable available) {
            System.out.println("ETA: " + available.seconds() + " seconds");
        } else if (result instanceof EtaUnavailable unavailable) {
            System.out.println("ETA unavailable: " + unavailable.reason());
        }
    }
}
