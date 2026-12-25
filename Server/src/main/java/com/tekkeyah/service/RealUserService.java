package com.tekkeyah.service;

import com.tekkeyah.exception.DuplicateResourceException;
import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.BeneficiaryOption;
import com.tekkeyah.model.DTO.UserResponse;
import com.tekkeyah.model.entity.EventRegistration;
import com.tekkeyah.model.entity.EventStatus;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.enums.AccountRole;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.model.enums.Skill;
import com.tekkeyah.model.lookup.LookupType;
import com.tekkeyah.pattern.strategy.EmailNotification;
import com.tekkeyah.pattern.strategy.NotificationStrategy;
import com.tekkeyah.pattern.strategy.SMSNotification;
import com.tekkeyah.pattern.strategy.SocialMediaNotification;
import com.tekkeyah.pattern.strategy.WhatsAppNotification;
import com.tekkeyah.repository.EventRepository;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.security.LoginTokens;
import com.tekkeyah.util.PasswordHasher;
import com.tekkeyah.util.PhoneNumbers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * ============================================================================
 * PATTERNS : PROXY, protection (this class is the REALSUBJECT)
 *            STRATEGY (picks and restores the strategy object)
 *            COMPOSITION (creates role profiles through the User)
 *            OBSERVER (the notify entry point that Subjects also use)
 * PART     : Business logic for Users - the layer between controller and DB
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   All the rules live here: validate input, keep emails unique, save, and
 *   keep every User's live NotificationStrategy in sync with the channel name
 *   stored in the database.
 *
 * THE KEY JOB (Strategy restore)
 *   The database stores only the channel NAME (EMAIL, SMS, ...). Whenever a
 *   User is created, loaded, or has its channel changed, hydrate() turns the
 *   name into the matching strategy object and calls user.setStrategy(...).
 *   This is the only class that knows which channel maps to which strategy,
 *   so adding a new channel later means editing strategyFor() and nothing else.
 *
 * HOW IT CONNECTS
 *   - Controllers reach it through UserServiceProxy, which checks access first.
 *     This class does no access checks itself.
 *   - It returns UserResponse DTOs; only findUser hands out the entity.
 *   - UserRepository saves and loads users (profiles ride along via cascade).
 *   - The four strategy classes are injected by Spring and used as the
 *     interchangeable algorithms.
 *   - becomeVolunteer / becomeDonor / becomeBeneficiary on User do the
 *     composition; this class just saves the result.
 *   - Event / Donation / Payment (other branches) reach users through
 *     User.update(), which uses the strategy set here.
 * ============================================================================
 */
@Service
@Transactional
public class RealUserService implements UserService {

    private final UserRepository repository;
    private final EmailNotification email;
    private final SMSNotification sms;
    private final WhatsAppNotification whatsApp;
    private final SocialMediaNotification socialMedia;
    private final PasswordHasher passwordHasher;
    private final LookupTableService lookups;
    private final EventRepository events;
    private final LoginTokens loginTokens;

    public RealUserService(UserRepository repository,
                           EmailNotification email,
                           SMSNotification sms,
                           WhatsAppNotification whatsApp,
                           SocialMediaNotification socialMedia,
                           PasswordHasher passwordHasher,
                           LookupTableService lookups,
                           EventRepository events,
                           LoginTokens loginTokens) {
        this.repository = repository;
        this.email = email;
        this.sms = sms;
        this.whatsApp = whatsApp;
        this.socialMedia = socialMedia;
        this.passwordHasher = passwordHasher;
        this.lookups = lookups;
        this.events = events;
        this.loginTokens = loginTokens;
    }

    // ------------------------------ USERS ----------------------------------

    @Override
    public UserResponse createUser(String name, String emailAddress, String countryCode, String phone,
                                   NotificationChannel channel) {
        return UserResponse.from(repository.save(newUser(name, emailAddress, countryCode, phone, channel)));
    }

    // ------------------- used by AuthService / DonationServiceFacade -------

    /**
     * Sign-up: same rules as createUser, plus the password hash and the role
     * profile the person picked. One save persists the User and (cascade) the profile.
     */
    User registerAccount(String name, String emailAddress, String countryCode, String phone,
                         NotificationChannel channel, String passwordHash, AccountRole role) {
        User user = newUser(name, emailAddress, countryCode, phone, channel);
        user.setPasswordHash(passwordHash);
        switch (role != null ? role : AccountRole.DONOR) {
            case DONOR -> user.becomeDonor();
            case VOLUNTEER -> user.becomeVolunteer();
            case BENEFICIARY -> user.becomeBeneficiary();
        }
        return repository.save(user);
    }

    /** Login lookup by (normalized) email; the returned User has its strategy restored. */
    @Transactional(readOnly = true)
    Optional<User> findByEmail(String emailAddress) {
        if (emailAddress == null || emailAddress.isBlank()) {
            return Optional.empty();
        }
        return repository.findByEmail(normalizeEmail(emailAddress)).map(this::hydrate);
    }

    /** Forgot password: AuthService has already checked the code and the new password. */
    void resetPassword(User user, String newPassword) {
        user.setPasswordHash(passwordHasher.hash(newPassword));
        repository.save(user);
    }

    /**
     * STRATEGY: sends a secret through the user's own channel, except social
     * media, where a code could be seen by others. Those users get an email.
     */
    void notifyPrivately(User user, String message) {
        NotificationStrategy channel = user.getNotificationChannel() == NotificationChannel.SOCIAL_MEDIA
                ? email : user.getStrategy();
        channel.send(user, message);
    }

    /** Managed, hydrated entity for other services (e.g. to attach as an Observer). */
    @Override
    public User findUser(int id) {
        return find(id);
    }

    @Transactional(readOnly = true)
    @Override
    public UserResponse getUser(int id) {
        return UserResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    @Override
    public List<UserResponse> getAllUsers() {
        return repository.findAll().stream()
                .filter(u -> !u.isDeleted())
                .map(u -> UserResponse.from(hydrate(u)))
                .toList();
    }

    @Override
    public void deleteUser(int id) {
        remove(find(id));
    }

    // ------------------------ STRATEGY: change channel ---------------------

    @Override
    public UserResponse changeChannel(int id, NotificationChannel channel) {
        if (channel == null) {
            throw new IllegalArgumentException("channel is required");
        }
        lookups.requireAvailable(LookupType.NOTIFICATION_CHANNEL, channel.name());
        User user = find(id);
        user.setNotificationChannel(channel);
        user.setStrategy(strategyFor(channel)); // runtime swap
        return UserResponse.from(repository.save(user));
    }

    // ------------------------ OBSERVER entry point (demo) ------------------

    /** Delivers a message through the user's current strategy. */
    @Override
    public void notifyUser(int id, String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message must not be blank");
        }
        find(id).notify(message);
    }

    // ------------------------ COMPOSITION: role profiles -------------------

    @Override
    public UserResponse becomeVolunteer(int id) {
        User user = find(id);
        user.becomeVolunteer();
        return UserResponse.from(repository.save(user));
    }

    @Override
    public UserResponse becomeDonor(int id) {
        User user = find(id);
        user.becomeDonor();
        return UserResponse.from(repository.save(user));
    }

    @Override
    public UserResponse becomeBeneficiary(int id) {
        User user = find(id);
        user.becomeBeneficiary();
        return UserResponse.from(repository.save(user));
    }

    @Override
    public UserResponse updateSkills(int id, Set<Skill> skills) {
        User user = find(id);
        if (user.getVolunteerProfile() == null) {
            throw new IllegalArgumentException("user is not a volunteer yet");
        }
        if (skills != null) { // a skill the volunteer already has may stay after an admin retires it
            skills.stream().filter(s -> !user.getVolunteerProfile().getSkills().contains(s))
                    .forEach(s -> lookups.requireAvailable(LookupType.SKILL, s.name()));
        }
        user.getVolunteerProfile().updateSkills(skills);
        return UserResponse.from(repository.save(user));
    }

    @Override
    public UserResponse addNeed(int id, String need) {
        User user = find(id);
        if (user.getBeneficiaryProfile() == null) {
            throw new IllegalArgumentException("user is not a beneficiary yet");
        }
        user.getBeneficiaryProfile().addNeed(need);
        return UserResponse.from(repository.save(user));
    }

    // ------------------------- ACCOUNT: self service -----------------------

    @Override
    public UserResponse updateProfile(int id, String fullName, String emailAddress,
                                      String countryCode, String phone) {
        User user = find(id);
        String cleanName = requireName(fullName);
        String cleanEmail = requireEmail(emailAddress);
        String cleanPhone = PhoneNumbers.join(countryCode, phone);
        if (!cleanEmail.equals(user.getEmail()) && repository.existsByEmail(cleanEmail)) {
            throw new DuplicateResourceException("email already registered: " + cleanEmail);
        }
        user.setName(cleanName);
        user.setEmail(cleanEmail);
        user.setPhone(cleanPhone);
        return UserResponse.from(repository.save(user));
    }

    @Override
    public void changePassword(int id, String currentPassword, String newPassword) {
        User user = find(id);
        requirePassword(user, currentPassword, "current password is incorrect");
        AuthService.requireLongEnough(newPassword);
        user.setPasswordHash(passwordHasher.hash(newPassword));
        repository.save(user);
    }

    @Override
    public void deleteAccount(int id, String password) {
        User user = find(id);
        requirePassword(user, password, "password is incorrect");
        remove(user);
    }

    @Transactional(readOnly = true)
    @Override
    public User findBeneficiary(int id) {
        User user = find(id);
        if (user.getBeneficiaryProfile() == null) {
            throw new IllegalArgumentException("user " + id + " is not a beneficiary");
        }
        return user;
    }

    @Transactional(readOnly = true)
    @Override
    public List<BeneficiaryOption> getVerifiedBeneficiaries() {
        return getAllUsers().stream()
                .filter(UserResponse::verified)
                .map(u -> new BeneficiaryOption(u.id(), u.name()))
                .toList();
    }

    @Override
    public User findForNotification(int id) {
        return find(id);
    }

    /**
     * An account nothing points at is deleted with its profiles (composition: cascade ALL).
     * One with donations or attended events is anonymised, so the charity's records stay complete.
     */
    private void remove(User user) {
        List<EventRegistration> registrations = events.findRegistrationsOf(user.getUserID());
        registrations.stream().map(EventRegistration::getEvent)
                .filter(e -> e.getStatus() == EventStatus.SCHEDULED || e.getStatus() == EventStatus.ONGOING)
                .findFirst().ifPresent(e -> {
                    throw new IllegalStateException("this account still has a place at " + e.getTitle()
                            + ": cancel it first, or wait until the event is over");
                });
        boolean gave = user.getDonorProfile() != null && !user.getDonorProfile().getDonations().isEmpty();
        boolean received = user.getBeneficiaryProfile() != null
                && !user.getBeneficiaryProfile().getReceivedDonations().isEmpty();
        if (gave || received || !registrations.isEmpty()) {
            user.anonymise();
            repository.save(user);
        } else {
            repository.delete(user);
        }
        loginTokens.revokeAll(user.getUserID()); // a deleted account is logged out everywhere
    }

    // ------------------------------ helpers --------------------------------

    private User newUser(String name, String emailAddress, String countryCode, String phone,
                         NotificationChannel channel) {
        String cleanName = requireName(name);
        String cleanEmail = requireEmail(emailAddress);
        String cleanPhone = PhoneNumbers.join(countryCode, phone);
        if (repository.existsByEmail(cleanEmail)) {
            throw new DuplicateResourceException("email already registered: " + cleanEmail);
        }
        if (channel != null) {
            lookups.requireAvailable(LookupType.NOTIFICATION_CHANNEL, channel.name());
        }
        NotificationChannel chosen = (channel != null) ? channel : NotificationChannel.EMAIL;

        User user = new User(cleanName, cleanEmail, cleanPhone, strategyFor(chosen));
        user.setNotificationChannel(chosen);
        return user;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return name.trim();
    }

    private static String requireEmail(String emailAddress) {
        if (emailAddress == null || emailAddress.isBlank() || !emailAddress.contains("@")) {
            throw new IllegalArgumentException("a valid email is required");
        }
        return normalizeEmail(emailAddress);
    }

    /** 400 rather than 401: the caller is signed in, only the typed password is wrong. */
    private void requirePassword(User user, String rawPassword, String message) {
        if (!passwordHasher.matches(rawPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException(message);
        }
    }

    private static String normalizeEmail(String emailAddress) {
        return emailAddress.trim().toLowerCase(Locale.ROOT);
    }

    private User find(int id) {
        User user = repository.findById(id).filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("user " + id + " not found"));
        return hydrate(user);
    }

    /** Restores the live strategy object from the stored channel name. */
    private User hydrate(User user) {
        NotificationChannel channel = user.getNotificationChannel();
        user.setStrategy(strategyFor(channel != null ? channel : NotificationChannel.EMAIL));
        return user;
    }

    /** The single place that maps a channel name to its strategy object. */
    private NotificationStrategy strategyFor(NotificationChannel channel) {
        return switch (channel) {
            case EMAIL -> email;
            case SMS -> sms;
            case WHATSAPP -> whatsApp;
            case SOCIAL_MEDIA -> socialMedia;
        };
    }
}
