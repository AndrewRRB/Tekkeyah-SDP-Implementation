package com.tekkeyah.service;

import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.model.enums.PaymentMethod;
import com.tekkeyah.model.enums.Permission;
import com.tekkeyah.model.enums.Skill;
import com.tekkeyah.model.lookup.LookupEntry;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

/**
 * Answers "does any saved record still use this lookup value?". The other modules
 * store enums, so a value is matched to them by its kind.
 * When a module starts pointing at a lookup row (e.g. Location -> City), add its
 * query to the matching case.
 */
@Component
public class LookupUsage {

    private final EntityManager em;

    public LookupUsage(EntityManager em) {
        this.em = em;
    }

    public boolean isUsed(LookupEntry entry) {
        return switch (entry.getType()) {
            case NOTIFICATION_CHANNEL -> exists("select count(u) from User u where u.notificationChannel = :value",
                    NotificationChannel.valueOf(entry.getKind()));
            case PAYMENT_METHOD -> exists("select count(p) from Payment p where p.paymentMethod = :value",
                    PaymentMethod.valueOf(entry.getKind()));
            case PERMISSION -> exists("select count(a) from Admin a where :value member of a.permissions",
                    Permission.valueOf(entry.getKind()));
            case SKILL -> entry.getKind() != null
                    && exists("select count(v) from VolunteerProfile v where :value member of v.skills",
                    Skill.valueOf(entry.getKind()));
            case EVENT_TYPE -> hasRows(switch (entry.getKind()) {
                case "FUNDRAISER" -> "Fundraiser";
                case "OUTREACH" -> "Outreach";
                default -> "Workshop";
            });
            case DONATION_TYPE -> hasRows(switch (entry.getKind()) {
                case "MONETARY" -> "MonetaryDonation";
                case "MEAL" -> "MealDonation";
                default -> "InKindDonation";
            });
            case CITY, URGENCY_LEVEL -> false; // nothing stores these yet
        };
    }

    private boolean exists(String countQuery, Object value) {
        return em.createQuery(countQuery, Long.class).setParameter("value", value).getSingleResult() > 0;
    }

    private boolean hasRows(String entityName) {
        return em.createQuery("select count(e) from " + entityName + " e", Long.class).getSingleResult() > 0;
    }
}
