package com.tekkeyah.service;

import com.tekkeyah.model.entity.DonationType;
import com.tekkeyah.model.entity.LookupEntry;
import com.tekkeyah.model.entity.PaymentMethod;
import com.tekkeyah.pattern.adapter.PaymentGateway;
import com.tekkeyah.pattern.strategy.CardPayment;
import com.tekkeyah.pattern.strategy.PaymentStrategy;
import com.tekkeyah.repository.DonationTypeRepository;
import com.tekkeyah.repository.PaymentMethodRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * PART : LookupTableService, the "lookups" attribute of the two facades
 *
 * Finds the active row a request refers to. The diagram's save / remove /
 * restore / findAll (receiver of the admin commands) are added with the admin
 * panel.
 */
@Service
@Transactional(readOnly = true)
public class LookupTableService {

    private final DonationTypeRepository donationTypes;
    private final PaymentMethodRepository paymentMethods;
    private final PaymentGateway gateway;

    public LookupTableService(DonationTypeRepository donationTypes, PaymentMethodRepository paymentMethods,
                              PaymentGateway gateway) {
        this.donationTypes = donationTypes;
        this.paymentMethods = paymentMethods;
        this.gateway = gateway;
    }

    public DonationType donationType(String kind) {
        return active(donationTypes.findByKind(kind), "donation type " + kind);
    }

    /** Accepts the kind or the client's label; see PaymentMethod.kindFrom. */
    public PaymentMethod paymentMethod(String value) {
        String kind = PaymentMethod.kindFrom(value);
        return active(paymentMethods.findByKind(kind), "payment method " + kind);
    }

    /**
     * The method's strategy, ready to move money: a card also gets the gateway.
     * transactionRef is the saved one when refunding, null for a new payment.
     */
    public PaymentStrategy strategyFor(PaymentMethod method, String transactionRef) {
        PaymentStrategy strategy = method.getStrategy();
        if (strategy instanceof CardPayment card) {
            card.setGateway(gateway);
            card.setTransactionRef(transactionRef);
        }
        return strategy;
    }

    private static <T extends LookupEntry> T active(Optional<T> entry, String what) {
        return entry.filter(LookupEntry::isActive)
                .orElseThrow(() -> new IllegalStateException(what + " is not available right now"));
    }
}
