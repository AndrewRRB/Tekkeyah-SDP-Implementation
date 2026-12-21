package com.tekkeyah.model.entity;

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
        if (method == null) {
            throw new IllegalStateException("Payment method strategy not set");
        }
        boolean ok = method.pay(amount);
        status = ok ? PaymentStatus.COMPLETED : PaymentStatus.FAILED;
        notifyObservers("Payment " + status);
        return ok;
    }

    public boolean refund() {
        if (method == null) {
            throw new IllegalStateException("Payment method strategy not set");
        }
        boolean ok = method.refund(amount);
        if (ok) {
            status = PaymentStatus.REFUNDED;
            notifyObservers("Payment " + status);
        }
        return ok;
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

    public void setStatus(PaymentStatus status) {
        this.status = status;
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
