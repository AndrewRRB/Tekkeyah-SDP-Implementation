package com.tekkeyah.model.entity;

import com.tekkeyah.pattern.state.CompletedPaymentState;
import com.tekkeyah.pattern.state.FailedPaymentState;
import com.tekkeyah.pattern.state.PaymentState;
import com.tekkeyah.pattern.state.PendingPaymentState;
import com.tekkeyah.pattern.state.RefundedPaymentState;
import com.tekkeyah.pattern.strategy.PaymentStrategy;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Observer;
import com.tekkeyah.model.enums.PaymentMethod;

import com.tekkeyah.pattern.observer.ObservableSupport;

@Entity
@Table(name = "payments")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Payment {

    // OBSERVER: the subject bookkeeping is held, not inherited. Extending
    // java.util.Observable made Spring Data fail at startup (see ObservableSupport).
    @Transient
    private final transient ObservableSupport observers = new ObservableSupport(this);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    protected int paymentID;

    @Column(name = "amount", nullable = false)
    protected double amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    protected PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "timestamp")
    protected LocalDateTime timestamp;

    @Transient
    protected PaymentStrategy method;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    protected PaymentMethod paymentMethod;

    /** The bank's reference. Saved, because a refund on a later day must quote it. */
    @Column(name = "transaction_ref")
    private String transactionRef;

    public String getTransactionRef() { return transactionRef; }
    public void setTransactionRef(String ref) { this.transactionRef = ref; }

    /** Only the last four digits: enough to recognise the card, useless to a thief. */
    @Column(name = "card_last_four", length = 4)
    private String cardLastFour;

    public String getCardLastFour() { return cardLastFour; }
    public void setCardLastFour(String digits) { this.cardLastFour = digits; }

    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod m) { this.paymentMethod = m; }


    public Payment() {
        this.timestamp = LocalDateTime.now();
    }

    public Payment(double amount, PaymentStrategy method) {
        this();
        this.amount = amount;
        this.method = method;
    }

    // ---- STATE: Payment is the Context and only delegates to its current state ----

    @Transient
    private final PaymentState pending = new PendingPaymentState(this);
    @Transient
    private final PaymentState completed = new CompletedPaymentState(this);
    @Transient
    private final PaymentState failed = new FailedPaymentState(this);
    @Transient
    private final PaymentState refunded = new RefundedPaymentState(this);
    @Transient
    private PaymentState state = pending;

    /** Only the status is saved, so pick the matching state after loading. */
    @PostLoad
    private void restoreState() {
        state = switch (status) {
            case PENDING -> pending;
            case COMPLETED -> completed;
            case FAILED -> failed;
            case REFUNDED -> refunded;
        };
    }

    public boolean process() { return state.process(); }

    public boolean refund() { return state.refund(); }

    /** Called by the state classes. Keeps the saved status in step with the state. */
    public void setState(PaymentState s) {
        this.state = s;
        this.status = s.getStatus();
    }

    public PaymentState getPendingState() { return pending; }

    public PaymentState getCompletedState() { return completed; }

    public PaymentState getFailedState() { return failed; }

    public PaymentState getRefundedState() { return refunded; }

    /** The strategy, for the states that move money. */
    public PaymentStrategy requireMethod() {
        if (method == null) {
            throw new IllegalStateException("Payment method strategy not set");
        }
        return method;
    }

    public void attach(Observer o) {
        observers.addObserver(o);
    }

    public void detach(Observer o) {
        observers.deleteObserver(o);
    }

    public void notifyObservers(String msg) {
        observers.publish(msg);
    }

    // Getters and Setters
    public int getPaymentID() {
        return paymentID;
    }

    public void setPaymentID(int paymentID) {
        this.paymentID = paymentID;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public PaymentStrategy getMethod() {
        return method;
    }

    public void setMethod(PaymentStrategy method) {
        this.method = method;
    }
}
