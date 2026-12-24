package com.tekkeyah.pattern.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.tekkeyah.model.entity.Location;
import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.entity.VolunteerProfile;
import com.tekkeyah.model.entity.Workshop;
import com.tekkeyah.model.enums.Skill;

/**
 * "Done when": a task lists its eligible volunteers in order.
 * Task is in Nasr City, Cairo. Distances below are approximate.
 */
class VolunteerMatchingTest {

    private static final Location NASR_CITY = new Location("Abbas El Akkad", "Cairo", 30.0566, 31.3301);
    private static final Location HELIOPOLIS = new Location("Korba", "Cairo", 30.0911, 31.3225);   // ~4 km
    private static final Location MAADI = new Location("Road 9", "Cairo", 29.9602, 31.2569);        // ~13 km
    private static final Location GIZA = new Location("Haram", "Giza", 29.9870, 31.2118);           // ~14 km
    private static final Location ALEXANDRIA = new Location("Corniche", "Alexandria", 31.2001, 29.9187); // ~180 km

    private Task cookingTask;
    private VolunteerProfile nearCook;       // Heliopolis, cooks, no preference
    private VolunteerProfile farCookFan;     // Giza, cooks, prefers workshops
    private VolunteerProfile midCookFan;     // Maadi, cooks, prefers workshops
    private VolunteerProfile driverOnly;     // Heliopolis, cannot cook
    private VolunteerProfile busyCook;       // Heliopolis, cooks, unavailable
    private VolunteerProfile alexCook;       // Alexandria, cooks, too far

    @BeforeEach
    void setUp() {
        Workshop workshop = new Workshop();
        workshop.setTitle("Healthy cooking workshop");
        cookingTask = new Task("Cook lunch", workshop, Set.of(Skill.COOKING), NASR_CITY, 3);

        nearCook = volunteer("Near", HELIOPOLIS, Set.of(Skill.COOKING), Set.of());
        farCookFan = volunteer("Far", GIZA, Set.of(Skill.COOKING), Set.of("Workshop"));
        midCookFan = volunteer("Mid", MAADI, Set.of(Skill.COOKING), Set.of("workshop"));
        driverOnly = volunteer("Driver", HELIOPOLIS, Set.of(Skill.DRIVING), Set.of("Workshop"));
        busyCook = volunteer("Busy", HELIOPOLIS, Set.of(Skill.COOKING), Set.of("Workshop"));
        busyCook.setAvailability(false);
        alexCook = volunteer("Alex", ALEXANDRIA, Set.of(Skill.COOKING), Set.of("Workshop"));
    }

    private VolunteerPool pool(VolunteerMatchingStrategy s) {
        return new VolunteerPool(List.of(nearCook, farCookFan, midCookFan, driverOnly, busyCook, alexCook), s, 50);
    }

    @Test
    void preferredFirstPutsVolunteersWhoLikeTheEventTypeFirstThenNearest() {
        List<VolunteerProfile> ranked = pool(new PreferredFirstMatching()).availableFor(cookingTask);

        assertEquals(List.of(midCookFan, farCookFan, nearCook), ranked);
    }

    @Test
    void nearestFirstSortsByDistanceOnly() {
        List<VolunteerProfile> ranked = pool(new NearestFirstMatching()).availableFor(cookingTask);

        assertEquals(List.of(nearCook, midCookFan, farCookFan), ranked);
    }

    @Test
    void strategyCanBeSwappedAtRuntime() {
        VolunteerPool pool = pool(new PreferredFirstMatching());
        assertEquals(midCookFan, pool.availableFor(cookingTask).get(0));

        pool.setMatchingStrategy(new NearestFirstMatching());
        assertEquals(nearCook, pool.availableFor(cookingTask).get(0));
    }

    @Test
    void unqualifiedUnavailableAndTooFarVolunteersAreNotListed() {
        List<VolunteerProfile> ranked = pool(new PreferredFirstMatching()).availableFor(cookingTask);

        assertTrue(!ranked.contains(driverOnly) && !ranked.contains(busyCook) && !ranked.contains(alexCook));
    }

    @Test
    void widerRadiusIncludesFarVolunteers() {
        VolunteerPool pool = pool(new NearestFirstMatching());
        pool.setMaxDistanceKm(500);

        assertEquals(alexCook, pool.availableFor(cookingTask).get(3));
    }

    @Test
    void assignedVolunteersAreNotAskedAgainAndAFullTaskListsNobody() {
        VolunteerPool pool = pool(new NearestFirstMatching());
        cookingTask.assign(nearCook);
        assertEquals(List.of(midCookFan, farCookFan), pool.availableFor(cookingTask));

        cookingTask.assign(midCookFan);
        cookingTask.assign(farCookFan);
        assertTrue(cookingTask.isFull());
        assertEquals(List.of(), pool.availableFor(cookingTask));
    }

    @Test
    void taskWithoutSkillsOrLocationIsOpenToEveryAvailableVolunteer() {
        Task anyone = new Task("Hand out flyers", null, Set.of(), null, 10);

        assertEquals(5, pool(new NearestFirstMatching()).availableFor(anyone).size());
    }

    @Test
    void cannotAssignAVolunteerWithoutTheSkill() {
        assertThrows(IllegalStateException.class, () -> cookingTask.assign(driverOnly));
    }

    private static VolunteerProfile volunteer(String name, Location home, Set<Skill> skills, Set<String> prefs) {
        User u = new User(name, name.toLowerCase() + "@example.com", null, null);
        VolunteerProfile v = u.becomeVolunteer();
        v.updateSkills(skills);
        v.updatePreferences(prefs);
        v.setLocation(home);
        return v;
    }
}
