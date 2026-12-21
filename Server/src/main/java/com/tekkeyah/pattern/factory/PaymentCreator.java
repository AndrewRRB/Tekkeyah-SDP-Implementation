package com.tekkeyah.pattern.factory;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.pattern.strategy.PaymentStrategy;
import com.tekkeyah.repository.PaymentRepository;

public abstract class PaymentCreator {

    protected PaymentRepository paymentRepository;

    public PaymentCreator() {}

    public PaymentCreator(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    public Payment checkout() {
        Payment p = createPayment();
        p.process();
        save(p);
        return p;
    }

    /**
     * Same flow as checkout(), for callers that know the amount and method only
     * at request time (DonationServiceFacade). The creator beans are shared
     * singletons, so the per-request values are passed in, not stored.
     */
    public Payment checkout(double amount, PaymentStrategy method) {
        Payment p = createPayment();
        p.setAmount(amount);
        p.setMethod(method);
        p.process();
        return save(p);
    }

    public abstract Payment createPayment();

    protected Payment save(Payment p) {
        if (paymentRepository != null) {
            return paymentRepository.save(p);
        }
        return p;
    }

    public PaymentRepository getPaymentRepository() {
        return paymentRepository;
    }

    public void setPaymentRepository(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }
}
