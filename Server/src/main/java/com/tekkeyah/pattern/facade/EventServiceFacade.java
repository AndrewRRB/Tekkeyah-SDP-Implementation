package com.tekkeyah.pattern.facade;

import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.CreateEventRequest;
import com.tekkeyah.model.DTO.EventResponse;
import com.tekkeyah.model.DTO.MyEventResponse;
import com.tekkeyah.model.DTO.RegistrationResponse;
import com.tekkeyah.model.entity.*;
import com.tekkeyah.pattern.factory.EventCreator;
import com.tekkeyah.pattern.factory.TicketPaymentCreator;
import com.tekkeyah.repository.EventRepository;
import com.tekkeyah.repository.TicketPaymentRepository;
import com.tekkeyah.service.LookupTableService;
import com.tekkeyah.service.RealUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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
    private final RealUserService userService;
    private final LookupTableService lookups;

    public EventServiceFacade(Map<String, EventCreator> eventCreators,
                              TicketPaymentCreator paymentCreator,
                              EventRepository eventRepository,
                              TicketPaymentRepository ticketPaymentRepository,
                              RealUserService userService,
                              LookupTableService lookups) {
        this.eventCreators = eventCreators;
        this.paymentCreator = paymentCreator;
        this.eventRepository = eventRepository;
        this.ticketPaymentRepository = ticketPaymentRepository;
        this.userService = userService;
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
        Event event = creatorFor(req.type()).scheduleEvent();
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
    public RegistrationResponse registerForEvent(int eventId, int userId, String paymentMethod) {
        Event event = findEvent(eventId);
        User user = userService.findUser(userId);

        EventRegistration registration = event.register(user);
        if (event.getTicketPrice() > 0) {
            payForTicket(registration, paymentMethod);
        }
        user.notify("Registered for " + event.getTitle());
        eventRepository.flush(); // so the new registration id is available
        return RegistrationResponse.from(registration);
    }

    public void cancelRegistration(int eventId, int userId) {
        Event event = findEvent(eventId);
        EventRegistration registration = findRegistration(event, userId);
        registration.cancel(); // refused once the event starts, so no refund either
        if (registration.getTicket() != null) {
            ticketPaymentRepository
                    .findByTicketAndStatus(registration.getTicket(), PaymentStatus.COMPLETED)
                    .ifPresent(p -> {
                        if (!restore(p).refund()) {
                            throw new IllegalStateException("the refund was refused, registration not cancelled");
                        }
                    });
        }
    }

    /** State decides if this is allowed; Observer tells the attendees. */
    public EventResponse startEvent(int eventId) {
        Event event = findEvent(eventId);
        attachAttendees(event);
        event.start();
        return EventResponse.from(event);
    }

    public EventResponse completeEvent(int eventId) {
        Event event = findEvent(eventId);
        attachAttendees(event);
        event.complete();
        return EventResponse.from(event);
    }

    /** Paid tickets are observers too: each TicketPayment refunds itself. */
    public EventResponse cancelEvent(int eventId, String reason) {
        Event event = findEvent(eventId);
        attachAttendees(event);
        ticketPaymentRepository.findByParticularEventAndStatus(event, PaymentStatus.COMPLETED)
                .forEach(p -> event.attach(restore(p)));
        event.cancel(reason);
        return EventResponse.from(event);
    }

    public void sendReminders(int eventId) {
        Event event = findEvent(eventId);
        attachAttendees(event);
        event.sendReminders();
    }

    public RegistrationResponse recordAttendance(int eventId, int userId) {
        Event event = findEvent(eventId);
        EventRegistration registration = findRegistration(event, userId);
        event.recordAttendance(registration.getAttendee());
        return RegistrationResponse.from(registration);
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
        return findEvent(eventId).getRegistrations().stream().map(RegistrationResponse::from).toList();
    }

    /** Everything one user is registered for ("My events"). */
    @Transactional(readOnly = true)
    public List<MyEventResponse> getEventsOf(int userId) {
        return eventRepository.findRegistrationsOf(userId).stream().map(MyEventResponse::from).toList();
    }

    // ---------------- helpers: the complexity the facade hides ----------------

    private void payForTicket(EventRegistration registration, String paymentMethod) {
        if (paymentMethod == null) {
            throw new IllegalArgumentException("paymentMethod is required for a ticketed event");
        }
        PaymentMethod method = lookups.paymentMethod(paymentMethod);
        TicketPayment payment = (TicketPayment) paymentCreator.createPayment();
        payment.setTicket(registration.issueTicket()); // also copies the price into amount
        payment.setParticularEvent(registration.getEvent());
        payment.setPaymentMethod(method);
        payment.setMethod(lookups.strategyFor(method, null));
        payment.attach(registration.getAttendee());
        if (!payment.process()) {
            throw new IllegalArgumentException("payment was not completed");
        }
        ticketPaymentRepository.save(payment);
    }

    /** Observers are not stored in the database, so attach them again after loading. */
    private void attachAttendees(Event event) {
        event.getAttendees().forEach(u -> event.attach(userService.findUser(u.getUserID())));
    }

    /** The strategy is @Transient, so rebuild it before a loaded payment can refund. */
    private TicketPayment restore(TicketPayment payment) {
        payment.setMethod(lookups.strategyFor(payment.getPaymentMethod(), payment.getTransactionRef()));
        return payment;
    }

    private EventCreator creatorFor(String type) {
        EventCreator creator = (type == null) ? null : eventCreators.get(type.toLowerCase() + "Creator");
        if (creator == null) {
            throw new IllegalArgumentException("unknown event type: " + type);
        }
        return creator;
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