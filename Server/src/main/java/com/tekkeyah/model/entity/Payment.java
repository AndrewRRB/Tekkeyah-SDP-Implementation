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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_method_id")
    protected PaymentMethod paymentMethod;

    /** The gateway's reference, needed to refund later. Null for cash and checks. */
    @Column(name = "transaction_ref")
    private String transactionRef;

    // STATE: Payment is the Context. Only the status is saved; setState() changes
    // both together, so they always match.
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

    public boolean process() {
        boolean ok = state.process();
        if (ok) {
            transactionRef = method.getTransactionRef();
        }
        return ok;
    }

    public boolean refund() {
        return state.refund();
    }

    /** Called by the states to move to the next one. */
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

    public String getTransactionRef() {
        return transactionRef;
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
