package com.tekkeyah.pattern.facade;

import com.tekkeyah.exception.PaymentFailedException;
import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.CreateEventRequest;
import com.tekkeyah.model.DTO.EventResponse;
import com.tekkeyah.model.DTO.MyEventResponse;
import com.tekkeyah.model.DTO.RegistrationResponse;
import com.tekkeyah.model.entity.*;
import com.tekkeyah.model.enums.PaymentMethod;
import com.tekkeyah.model.lookup.LookupType;
import com.tekkeyah.pattern.adapter.PaymentGateway;
import com.tekkeyah.pattern.factory.EventCreator;
import com.tekkeyah.pattern.factory.TicketPaymentCreator;
import com.tekkeyah.pattern.strategy.*;
import com.tekkeyah.repository.EventRepository;
import com.tekkeyah.repository.TicketPaymentRepository;
import com.tekkeyah.service.LookupTableService;
import com.tekkeyah.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * PATTERN : FACADE
 * One simple entry point to the event subsystem: factories, observers,
 * payment strategies, users and repositories. It only coordinates; the rules
 * stay in Event, EventRegistration and Payment.
 */
@Service
@Transactional
public class EventServiceFacade {

    private final Map<String, EventCreator> eventCreators; // Spring fills this: bean name -> creator
    private final TicketPaymentCreator paymentCreator;
    private final EventRepository eventRepository;
    private final TicketPaymentRepository ticketPaymentRepository;
    private final PaymentGateway gateway;
    private final LookupTableService lookups;

    public EventServiceFacade(Map<String, EventCreator> eventCreators,
                              TicketPaymentCreator paymentCreator,
                              EventRepository eventRepository,
                              TicketPaymentRepository ticketPaymentRepository,
                              PaymentGateway gateway,
                              LookupTableService lookups) {
        this.eventCreators = eventCreators;
        this.paymentCreator = paymentCreator;
        this.eventRepository = eventRepository;
        this.ticketPaymentRepository = ticketPaymentRepository;
        this.gateway = gateway;
        this.lookups = lookups;
    }

    /** Factory Method: pick the creator, run its template, fill in the details. */
    public EventResponse createEvent(CreateEventRequest req) {
        if (req.title() == null || req.title().isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        if (req.capacity() <= 0 || req.ticketPrice() < 0) {
            throw new IllegalArgumentException("capacity must be positive and ticketPrice not negative");
        }
        EventCreator creator = creatorFor(req.type());
        lookups.requireAvailable(LookupType.EVENT_TYPE, req.type().toUpperCase(Locale.ROOT));
        Event event = creator.scheduleEvent();
        event.setTitle(req.title().trim());
        event.setDescription(req.description());
        event.setStartDateTime(req.startDateTime());
        event.setEndDateTime(req.endDateTime());
        event.setCapacity(req.capacity());
        event.setTicketPrice(req.ticketPrice());
        if (event instanceof Fundraiser f) {
            f.setFundTarget(req.fundTarget());
        } else if (event instanceof Outreach o) {
            o.setTargetCommunity(req.targetCommunity());
        } else if (event instanceof Workshop w) {
            w.setTopic(req.topic());
            w.setInstructor(req.instructor());
        }
        return EventResponse.from(event); // managed entity: changes are saved at commit
    }

    /** Seat check -> registration -> ticket -> payment, all in one transaction. */
    public RegistrationResponse registerForEvent(UserService users, int eventId, int userId, PaymentMethod method,
                                                 String cardToken, String cardLastFour) {
        Event event = findEvent(eventId);
        User user = users.findUser(userId);

        boolean ticketed = event.getTicketPrice() > 0;
        if (ticketed) { // before registering: a query after it would save the seat without its ticket
            if (method == null) {
                throw new IllegalArgumentException("paymentMethod is required for a ticketed event");
            }
            lookups.requireAvailable(LookupType.PAYMENT_METHOD, method.name());
        }

        EventRegistration registration = event.register(user);
        if (ticketed) {
            payForTicket(registration, method, cardToken, cardLastFour);
        }
        user.notify("Registered for " + event.getTitle());
        eventRepository.flush(); // so the new registration id is available
        return withPayment(registration);
    }

    public void cancelRegistration(int eventId, int userId) {
        Event event = findEvent(eventId);
        EventRegistration registration = findRegistration(event, userId);
        registration.cancel(); // refused once the event starts, so no refund either
        if (registration.getTicket() != null) {
            ticketPaymentRepository
                    .findByTicketAndStatus(registration.getTicket(), PaymentStatus.COMPLETED)
                    .ifPresent(p -> {
                        if (!restore(p).refund()) { // the exception also undoes the cancellation
                            throw new IllegalStateException(
                                    "The bank refused the refund, so the registration was not cancelled");
                        }
                    });
        }
    }

    /** State decides if this is allowed; Observer tells the attendees. */
    public EventResponse startEvent(UserService users, int eventId) {
        Event event = findEvent(eventId);
        attachAttendees(users, event);
        event.start();
        return EventResponse.from(event);
    }

    public EventResponse completeEvent(UserService users, int eventId) {
        Event event = findEvent(eventId);
        attachAttendees(users, event);
        event.complete();
        return EventResponse.from(event);
    }

    /**
     * Paid tickets are observers too: each TicketPayment refunds itself. One failed
     * refund does not stop the cancellation, because the others already got their money.
     */
    public EventResponse cancelEvent(UserService users, int eventId, String reason) {
        Event event = findEvent(eventId);
        attachAttendees(users, event);
        List<TicketPayment> paid =
                ticketPaymentRepository.findByParticularEventAndStatus(event, PaymentStatus.COMPLETED);
        paid.forEach(p -> event.attach(restore(p)));
        event.cancel(reason);
        long failedRefunds = paid.stream().filter(p -> p.getStatus() == PaymentStatus.COMPLETED).count();
        return EventResponse.from(event, (int) failedRefunds);
    }

    public void sendReminders(UserService users, int eventId) {
        Event event = findEvent(eventId);
        attachAttendees(users, event);
        event.sendReminders();
    }

    public RegistrationResponse recordAttendance(int eventId, int userId) {
        Event event = findEvent(eventId);
        EventRegistration registration = findRegistration(event, userId);
        event.recordAttendance(registration.getAttendee());
        return withPayment(registration);
    }

    @Transactional(readOnly = true)
    public EventResponse getEvent(int eventId) {
        return EventResponse.from(findEvent(eventId));
    }

    /** Events happening now or still to come, earliest first. */
    @Transactional(readOnly = true)
    public List<EventResponse> getUpcomingEvents() {
        return eventRepository.findUpcoming(LocalDateTime.now()).stream().map(EventResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAllEvents() {
        return eventRepository.findAll().stream().map(EventResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getRegistrations(int eventId) {
        List<EventRegistration> found = findEvent(eventId).getRegistrations();
        Map<Integer, PaymentStatus> statuses = paymentStatuses(found);
        return found.stream().map(r -> RegistrationResponse.from(r, statusOf(r, statuses))).toList();
    }

    /** Everything one user is registered for ("My events"). */
    @Transactional(readOnly = true)
    public List<MyEventResponse> getEventsOf(int userId) {
        List<EventRegistration> found = eventRepository.findRegistrationsOf(userId);
        Map<Integer, PaymentStatus> statuses = paymentStatuses(found);
        return found.stream().map(r -> MyEventResponse.from(r, statusOf(r, statuses))).toList();
    }

    // ---------------- helpers: the complexity the facade hides ----------------

    private RegistrationResponse withPayment(EventRegistration r) {
        return RegistrationResponse.from(r, statusOf(r, paymentStatuses(List.of(r))));
    }

    /** Ticket id -> payment status, in one query for the whole list. */
    private Map<Integer, PaymentStatus> paymentStatuses(List<EventRegistration> registrations) {
        List<Ticket> tickets = registrations.stream()
                .map(EventRegistration::getTicket).filter(Objects::nonNull).toList();
        return ticketPaymentRepository.findByTicketIn(tickets).stream()
                .collect(Collectors.toMap(p -> p.getTicket().getTicketID(), Payment::getStatus));
    }

    /** Null for a free event, which has no ticket. */
    private static PaymentStatus statusOf(EventRegistration r, Map<Integer, PaymentStatus> statuses) {
        return r.getTicket() == null ? null : statuses.get(r.getTicket().getTicketID());
    }

    private void payForTicket(EventRegistration registration, PaymentMethod method,
                              String cardToken, String cardLastFour) {
        TicketPayment payment = (TicketPayment) paymentCreator.createPayment();
        payment.setTicket(registration.issueTicket()); // also copies the price into amount
        payment.setParticularEvent(registration.getEvent());
        payment.setPaymentMethod(method);
        PaymentStrategy strategy = strategyFor(payment);
        if (strategy instanceof CardPayment card) {
            card.setCardToken(cardToken);
            card.setCardLastFour(cardLastFour);
            payment.setCardLastFour(card.getCardLastFour());
        }
        payment.setMethod(strategy);
        payment.attach(registration.getAttendee());
        if (!payment.process()) {
            throw new PaymentFailedException();
        }
        ticketPaymentRepository.save(payment);
    }

    /** Observers are not stored in the database, so attach them again after loading. */
    private void attachAttendees(UserService users, Event event) {
        event.getAttendees().forEach(u -> event.attach(users.findForNotification(u.getUserID())));
    }

    /** The strategy is @Transient, so rebuild it before a loaded payment can refund. */
    private TicketPayment restore(TicketPayment payment) {
        payment.setMethod(strategyFor(payment));
        return payment;
    }

    private PaymentStrategy strategyFor(Payment payment) {
        return switch (payment.getPaymentMethod()) {
            case CARD -> {
                CardPayment card = new CardPayment(gateway);
                card.setTransactionRef(payment.getTransactionRef()); // null until it is paid
                yield card;
            }
            case CASH -> new CashPayment();
            case CHECK -> new CheckPayment();
        };
    }

    private EventCreator creatorFor(String type) {
        EventCreator creator = (type == null) ? null : eventCreators.get(type.toLowerCase() + "Creator");
        if (creator == null) {
            throw new IllegalArgumentException("unknown event type: " + type);
        }
        return creator;
    }

    /** For DonationServiceFacade: a fundraiser that still takes money, with its attendees listening. */
    public Fundraiser openFundraiser(UserService users, int id) {
        if (!(findEvent(id) instanceof Fundraiser fundraiser)) {
            throw new IllegalArgumentException("event " + id + " is not a fundraiser");
        }
        if (fundraiser.getStatus() != EventStatus.SCHEDULED && fundraiser.getStatus() != EventStatus.ONGOING) {
            throw new IllegalStateException(fundraiser.getTitle() + " no longer takes donations: it is "
                    + fundraiser.getStatus());
        }
        attachAttendees(users, fundraiser);
        return fundraiser;
    }

    private Event findEvent(int id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("event " + id + " not found"));
    }

    private EventRegistration findRegistration(Event event, int userId) {
        return event.getRegistrations().stream()
                .filter(r -> r.getAttendee().getUserID() == userId)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "user " + userId + " is not registered for event " + event.getEventID()));
    }
}