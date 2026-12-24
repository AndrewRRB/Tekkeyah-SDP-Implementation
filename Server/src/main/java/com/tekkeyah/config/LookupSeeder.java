package com.tekkeyah.config;

import com.tekkeyah.model.lookup.City;
import com.tekkeyah.model.lookup.DonationType;
import com.tekkeyah.model.lookup.EventType;
import com.tekkeyah.model.lookup.NotificationChannel;
import com.tekkeyah.model.lookup.PaymentMethod;
import com.tekkeyah.model.lookup.Permission;
import com.tekkeyah.model.lookup.Skill;
import com.tekkeyah.model.lookup.UrgencyLevel;
import com.tekkeyah.repository.LookupEntryRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Fills the lookup tables on the very first start with the values the code already uses. */
@Component
public class LookupSeeder implements ApplicationRunner {

    private final LookupEntryRepository repository;

    public LookupSeeder(LookupEntryRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new City("Cairo", "Main warehouse and kitchen", "Cairo", 30.0444, 31.2357),
                new City("Giza", "West bank deliveries", "Giza", 30.0131, 31.2089),
                new City("Alexandria", "Coastal branch", "Alexandria", 31.2001, 29.9187),

                new EventType("Fundraiser", "Raises money for a target", "FUNDRAISER", true, 100),
                new EventType("Outreach", "Visits a community", "OUTREACH", false, 50),
                new EventType("Workshop", "Teaches a topic", "WORKSHOP", true, 25),

                new PaymentMethod("Cash", "Paid by hand", "CASH", false, 0),
                new PaymentMethod("Credit or debit card", "Paid online", "CARD", true, 0),
                new PaymentMethod("Check", "Bank check", "CHECK", false, 0),

                new DonationType("Monetary", "Money", "MONETARY", true, "monetary-receipt"),
                new DonationType("Meal", "Cooked meals", "MEAL", false, "meal-receipt"),
                new DonationType("In-kind", "Goods such as blankets", "IN_KIND", false, "in-kind-receipt"),

                new Skill("Cooking", "Can work in the kitchen"),
                new Skill("Driving", "Can drive a delivery vehicle"),
                new Skill("First aid", "Has first aid training"),
                new Skill("Teaching", "Can run a workshop"),

                new UrgencyLevel("Low", "Can wait", 1),
                new UrgencyLevel("Medium", "Needed this week", 2),
                new UrgencyLevel("High", "Needed today", 3),

                new Permission("View events", "", "VIEW_EVENTS"),
                new Permission("Drive vehicle", "", "DRIVE_VEHICLE"),
                new Permission("Manage kitchen", "", "MANAGE_KITCHEN"),
                new Permission("Manage donations", "", "MANAGE_DONATIONS"),

                new NotificationChannel("Email", "", "EMAIL"),
                new NotificationChannel("SMS", "", "SMS"),
                new NotificationChannel("WhatsApp", "", "WHATSAPP"),
                new NotificationChannel("Social media", "", "SOCIAL_MEDIA")));
    }
}
