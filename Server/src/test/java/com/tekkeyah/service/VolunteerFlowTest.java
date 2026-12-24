package com.tekkeyah.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.tekkeyah.model.DTO.CreateTaskRequest;
import com.tekkeyah.model.DTO.DistributionRequest;
import com.tekkeyah.model.DTO.DistributionResponse;
import com.tekkeyah.model.DTO.LocationDto;
import com.tekkeyah.model.DTO.MatchResponse;
import com.tekkeyah.model.DTO.ShiftResponse;
import com.tekkeyah.model.DTO.TaskSignUpRequest;
import com.tekkeyah.model.DTO.TaskResponse;
import com.tekkeyah.model.DTO.VolunteerResponse;
import com.tekkeyah.model.entity.Workshop;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.model.enums.Skill;
import com.tekkeyah.pattern.decorator.VolunteerRoleType;
import com.tekkeyah.repository.EventRepository;

/** End-to-end through the services and the H2 test database. */
@SpringBootTest
@Transactional
class VolunteerFlowTest {

    @Autowired private UserService users;
    @Autowired private VolunteerService volunteers;
    @Autowired private TaskService tasks;
    @Autowired private ProgramService programs;
    @Autowired private EventRepository events;

    private int volunteer(String name, double lat, double lon, Set<Skill> skills, Set<String> prefs) {
        int id = users.createUser(name, name.toLowerCase() + System.nanoTime() + "@example.com", null, null,
                NotificationChannel.EMAIL).id();
        users.becomeVolunteer(id);
        volunteers.updateSkills(id, skills);
        volunteers.updatePreferences(id, prefs);
        volunteers.setLocation(id, new LocationDto(null, "Cairo", lat, lon));
        return id;
    }

    @Test
    void taskListsEligibleVolunteersInOrderAndHoursAreLogged() {
        Workshop w = new Workshop();
        w.setTitle("Cooking class");
        w.setStartDateTime(LocalDateTime.of(2027, 1, 10, 10, 0));
        w.setEndDateTime(LocalDateTime.of(2027, 1, 10, 13, 30));
        int eventId = events.save(w).getEventID();

        int near = volunteer("Near", 30.0911, 31.3225, Set.of(Skill.COOKING), Set.of());
        int fan = volunteer("Fan", 29.9602, 31.2569, Set.of(Skill.COOKING, Skill.DRIVING), Set.of("Workshop"));
        volunteer("Driver", 30.0911, 31.3225, Set.of(Skill.DRIVING), Set.of("Workshop"));

        TaskResponse task = tasks.create(new CreateTaskRequest("Cook lunch", eventId, Set.of(Skill.COOKING), 2,
                new LocationDto("Abbas El Akkad", "Cairo", 30.0566, 31.3301)));

        List<Integer> preferred = tasks.eligible(task.id(), null, null).stream().map(MatchResponse::userId).toList();
        List<Integer> nearest = tasks.eligible(task.id(), "nearest", null).stream().map(MatchResponse::userId).toList();
        assertEquals(List.of(fan, near), preferred);
        assertEquals(List.of(near, fan), nearest);

        VolunteerResponse fanView = volunteers.find(fan);
        assertEquals("Volunteer, Driver, Cook", fanView.roleTitle());
        assertEquals(List.of(VolunteerRoleType.DRIVER, VolunteerRoleType.COOK), fanView.roles());

        ShiftResponse shift = tasks.signUp(task.id(), new TaskSignUpRequest(fan, null, null));
        assertEquals(3.5, shift.hours());
        assertEquals(List.of(near), tasks.eligible(task.id(), null, null).stream().map(MatchResponse::userId).toList());

        tasks.complete(task.id());
        assertEquals(3.5, volunteers.find(fan).totalHours());
        assertThrows(IllegalStateException.class, () -> tasks.complete(task.id()));
    }

    @Test
    void losingASkillDropsTheVolunteerFromOpenTasks() {
        int cook = volunteer("Cook", 30.05, 31.33, Set.of(Skill.COOKING), Set.of());
        TaskResponse task = tasks.create(new CreateTaskRequest("Cook dinner", null, Set.of(Skill.COOKING), 1, null));
        tasks.signUp(task.id(), new TaskSignUpRequest(cook,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(1).plusHours(2)));

        List<Integer> dropped = volunteers.updateSkills(cook, Set.of(Skill.TEACHING)).droppedTaskIds();

        assertEquals(List.of(task.id()), dropped);
        assertTrue(tasks.find(task.id()).assigneeUserIds().isEmpty());
        assertTrue(volunteers.findShifts(cook).isEmpty());
    }

    @Test
    void distributionLogListsDistributionsByDate() {
        int b = users.createUser("Ben", "ben" + System.nanoTime() + "@example.com", null, null, null).id();
        users.becomeBeneficiary(b);
        int program = programs.create("Food parcels").id();
        // an admin has to verify a beneficiary before they can be enrolled
        assertThrows(IllegalStateException.class, () -> programs.enroll(program, b));
        users.findUser(b).getBeneficiaryProfile().setVerified(true);
        programs.enroll(program, b);

        programs.distribute(program, new DistributionRequest(b, "Parcel", 2.0, LocalDateTime.of(2027, 2, 1, 9, 0)));
        programs.distribute(program, new DistributionRequest(b, "Parcel", 1.0, LocalDateTime.of(2027, 1, 1, 9, 0)));

        List<DistributionResponse> log = programs.forBeneficiary(b);
        assertEquals(2, log.size());
        assertTrue(log.get(0).distributedAt().isBefore(log.get(1).distributedAt()));

        int notEnrolled = users.createUser("Other", "other" + System.nanoTime() + "@example.com", null, null, null).id();
        users.becomeBeneficiary(notEnrolled);
        assertThrows(IllegalArgumentException.class, () -> programs.distribute(program,
                new DistributionRequest(notEnrolled, "Parcel", 1.0, null)));
    }
}
