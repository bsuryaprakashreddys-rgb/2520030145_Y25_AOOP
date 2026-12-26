import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class CaseStudy3_SeatLock {

    enum BookingStatus { HELD, CONFIRMED }

    static class Booking {
        private final String id;
        private BookingStatus status;

        Booking(String id) {
            this.id = id;
            this.status = BookingStatus.HELD;
        }

        String getId() { return id; }
        BookingStatus getStatus() { return status; }
        void markConfirmed() { status = BookingStatus.CONFIRMED; }
    }

    record OutboxEvent(String eventId, String aggregateId,
                       String payload, String status, Instant createdAt) {}

    record QrPass(String bookingId, String qrCode) {}

    interface BookingRepository {
        void save(Booking booking);
    }

    interface OutboxRepository {
        void save(OutboxEvent event);
    }

    interface ProcessedEventRepository {
        boolean existsById(String eventId);
        void save(String eventId);
    }

    interface QrPassRepository {
        void save(QrPass pass);
    }

    static class InMemoryBookingRepository implements BookingRepository {
        final Map<String, Booking> data = new ConcurrentHashMap<>();
        public void save(Booking booking) { data.put(booking.getId(), booking); }
    }

    static class InMemoryOutboxRepository implements OutboxRepository {
        final Map<String, OutboxEvent> data = new ConcurrentHashMap<>();
        public void save(OutboxEvent event) {
            if (data.putIfAbsent(event.eventId(), event) != null) {
                throw new IllegalStateException("Duplicate outbox event ID");
            }
        }
    }

    static class InMemoryProcessedEventRepository implements ProcessedEventRepository {
        final Map<String, Boolean> data = new ConcurrentHashMap<>();
        public boolean existsById(String eventId) { return data.containsKey(eventId); }
        public void save(String eventId) {
            if (data.putIfAbsent(eventId, Boolean.TRUE) != null) {
                throw new IllegalStateException("Event already processed");
            }
        }
    }

    static class InMemoryQrPassRepository implements QrPassRepository {
        final Map<String, QrPass> data = new ConcurrentHashMap<>();
        public void save(QrPass pass) { data.put(pass.bookingId(), pass); }
    }

    static class BookingService {
        private final BookingRepository bookingRepository;
        private final OutboxRepository outboxRepository;

        BookingService(BookingRepository bookingRepository,
                       OutboxRepository outboxRepository) {
            this.bookingRepository = bookingRepository;
            this.outboxRepository = outboxRepository;
        }

        
        public void confirmSeatBooking(Booking booking) {
            booking.markConfirmed();
            bookingRepository.save(booking);

            String eventId = UUID.randomUUID().toString();
            String payload = "{\"bookingId\":\"" + booking.getId()
                    + "\",\"status\":\"CONFIRMED\"}";

            
            OutboxEvent event = new OutboxEvent(
                    eventId,
                    booking.getId(),
                    payload,
                    "PENDING",
                    Instant.now()
            );
            outboxRepository.save(event);
        }
    }

    static class TicketIssuerService {
        private final ProcessedEventRepository processedEventRepository;
        private final QrPassRepository qrPassRepository;

        TicketIssuerService(ProcessedEventRepository processedEventRepository,
                            QrPassRepository qrPassRepository) {
            this.processedEventRepository = processedEventRepository;
            this.qrPassRepository = qrPassRepository;
        }

       
        public void handleBookingConfirmed(String eventId, String bookingId) {
            
            if (processedEventRepository.existsById(eventId)) {
                System.out.println("Duplicate event ignored: " + eventId);
                return;
            }

            QrPass pass = new QrPass(bookingId, "QR-" + UUID.randomUUID());
            qrPassRepository.save(pass);
            processedEventRepository.save(eventId);
        }
    }

    public static void main(String[] args) {
        var bookingRepo = new InMemoryBookingRepository();
        var outboxRepo = new InMemoryOutboxRepository();
        var processedRepo = new InMemoryProcessedEventRepository();
        var qrRepo = new InMemoryQrPassRepository();

        BookingService bookingService = new BookingService(bookingRepo, outboxRepo);
        TicketIssuerService ticketIssuer = new TicketIssuerService(processedRepo, qrRepo);

        Booking booking = new Booking("BOOKING-12");
        bookingService.confirmSeatBooking(booking);

        OutboxEvent event = outboxRepo.data.values().iterator().next();
        ticketIssuer.handleBookingConfirmed(event.eventId(), booking.getId());
        ticketIssuer.handleBookingConfirmed(event.eventId(), booking.getId());

        System.out.println("Booking status: " + booking.getStatus());
        System.out.println("QR passes issued: " + qrRepo.data.size());
    }
}
