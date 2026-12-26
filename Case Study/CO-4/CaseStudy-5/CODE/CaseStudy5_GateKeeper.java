
public class CaseStudy5_GateKeeper {

    static class MatchBookCircuitBreaker {
        enum State { CLOSED, OPEN, HALF_OPEN }

        private State state = State.CLOSED;
        private int consecutiveFailures = 0;
        private long openedAtMillis = 0L;
        private boolean halfOpenProbeInFlight = false;

        private static final int FAILURE_THRESHOLD = 5;
        private static final long OPEN_COOLDOWN_MS = 10_000L;

 
        public synchronized boolean allowRequest(long nowMillis) {
            if (state == State.CLOSED) {
                return true;
            }

            if (state == State.OPEN) {
                if (nowMillis - openedAtMillis >= OPEN_COOLDOWN_MS) {
                    state = State.HALF_OPEN;
                    halfOpenProbeInFlight = false;
                } else {
                    return false;
                }
            }

            if (state == State.HALF_OPEN && !halfOpenProbeInFlight) {
                halfOpenProbeInFlight = true;
                return true;
            }

            return false;
        }

      
        public synchronized void onSuccess() {
            consecutiveFailures = 0;

            if (state == State.HALF_OPEN) {
                state = State.CLOSED;
                halfOpenProbeInFlight = false;
            }
        }

        
        public synchronized void onFailure(long nowMillis) {
            if (state == State.HALF_OPEN) {
                open(nowMillis);
                return;
            }

            consecutiveFailures++;

            if (consecutiveFailures >= FAILURE_THRESHOLD) {
                open(nowMillis);
            }
        }

        private void open(long nowMillis) {
            state = State.OPEN;
            openedAtMillis = nowMillis;
            halfOpenProbeInFlight = false;
        }

        public synchronized State getState() {
            return state;
        }

        public synchronized int getConsecutiveFailures() {
            return consecutiveFailures;
        }
    }

    public static void main(String[] args) {
        MatchBookCircuitBreaker breaker = new MatchBookCircuitBreaker();
        long now = System.currentTimeMillis();


        for (int i = 1; i <= 5; i++) {
            if (breaker.allowRequest(now)) {
                breaker.onFailure(now);
            }
            System.out.println("Failure " + i + " -> " + breaker.getState());
        }

   
        System.out.println("Request while OPEN allowed? "
                + breaker.allowRequest(now + 1_000));

   
        long afterCooldown = now + 10_001;
        boolean probeAllowed = breaker.allowRequest(afterCooldown);
        System.out.println("HALF_OPEN probe allowed? " + probeAllowed);
        System.out.println("State: " + breaker.getState());

        if (probeAllowed) {
      
            breaker.onSuccess();
        }

        System.out.println("After successful probe: " + breaker.getState());
    }
}
