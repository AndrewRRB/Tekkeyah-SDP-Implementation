package com.tekkeyah.pattern.proxy;

import com.tekkeyah.exception.AccessDeniedException;
import com.tekkeyah.model.DTO.BeneficiaryOption;
import com.tekkeyah.model.DTO.UserResponse;
import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.model.enums.Skill;
import com.tekkeyah.service.RealUserService;
import com.tekkeyah.service.UserService;

import java.util.List;
import java.util.Set;

/**
 * PATTERN : PROXY (protection) - this class is the PROXY
 *   Subject     : UserService
 *   RealSubject : RealUserService
 *
 * Holds the real service and the logged-in user. Every call is checked first and
 * only then forwarded: an admin may do anything, anyone else only reaches their
 * own record. Built per request by AuthService.userServiceFor(token).
 */
public class UserServiceProxy implements UserService {

    private static final int ALL_USERS = 0; // no single target; real ids start at 1

    private final RealUserService real;
    private final User currentUser;

    public UserServiceProxy(RealUserService real, User currentUser) {
        this.real = real;
        this.currentUser = currentUser;
    }

    @Override
    public User findUser(int id) {
        if (!checkAccess("findUser", id)) {
            logDenied("findUser");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.findUser(id);
    }

    @Override
    public UserResponse getUser(int id) {
        if (!checkAccess("getUser", id)) {
            logDenied("getUser");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.getUser(id);
    }

    @Override
    public List<UserResponse> getAllUsers() {
        if (!checkAccess("getAllUsers", ALL_USERS)) {
            logDenied("getAllUsers");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.getAllUsers();
    }

    @Override
    public UserResponse createUser(String name, String email, String countryCode, String phone,
                                   NotificationChannel channel) {
        if (!checkAccess("createUser", ALL_USERS)) {
            logDenied("createUser");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.createUser(name, email, countryCode, phone, channel);
    }

    @Override
    public void deleteUser(int id) {
        if (!checkAccess("deleteUser", id)) {
            logDenied("deleteUser");
            throw new AccessDeniedException("you can only access your own account");
        }
        real.deleteUser(id);
    }

    @Override
    public UserResponse changeChannel(int id, NotificationChannel channel) {
        if (!checkAccess("changeChannel", id)) {
            logDenied("changeChannel");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.changeChannel(id, channel);
    }

    @Override
    public void notifyUser(int id, String message) {
        if (!checkAccess("notifyUser", id)) {
            logDenied("notifyUser");
            throw new AccessDeniedException("you can only access your own account");
        }
        real.notifyUser(id, message);
    }

    @Override
    public UserResponse becomeVolunteer(int id) {
        if (!checkAccess("becomeVolunteer", id)) {
            logDenied("becomeVolunteer");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.becomeVolunteer(id);
    }

    @Override
    public UserResponse becomeDonor(int id) {
        if (!checkAccess("becomeDonor", id)) {
            logDenied("becomeDonor");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.becomeDonor(id);
    }

    @Override
    public UserResponse becomeBeneficiary(int id) {
        if (!checkAccess("becomeBeneficiary", id)) {
            logDenied("becomeBeneficiary");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.becomeBeneficiary(id);
    }

    @Override
    public UserResponse updateSkills(int id, Set<Skill> skills) {
        if (!checkAccess("updateSkills", id)) {
            logDenied("updateSkills");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.updateSkills(id, skills);
    }

    @Override
    public UserResponse addNeed(int id, String need) {
        if (!checkAccess("addNeed", id)) {
            logDenied("addNeed");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.addNeed(id, need);
    }

    @Override
    public UserResponse updateProfile(int id, String fullName, String email, String countryCode, String phone) {
        if (!checkAccess("updateProfile", id)) {
            logDenied("updateProfile");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.updateProfile(id, fullName, email, countryCode, phone);
    }

    @Override
    public void changePassword(int id, String currentPassword, String newPassword) {
        if (!checkAccess("changePassword", id)) {
            logDenied("changePassword");
            throw new AccessDeniedException("you can only access your own account");
        }
        real.changePassword(id, currentPassword, newPassword);
    }

    @Override
    public void deleteAccount(int id, String password) {
        if (!checkAccess("deleteAccount", id)) {
            logDenied("deleteAccount");
            throw new AccessDeniedException("you can only access your own account");
        }
        real.deleteAccount(id, password);
    }

    @Override
    public User findBeneficiary(int id) {
        if (!checkAccess("findBeneficiary", id)) {
            logDenied("findBeneficiary");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.findBeneficiary(id);
    }

    @Override
    public List<BeneficiaryOption> getVerifiedBeneficiaries() {
        if (!checkAccess("getVerifiedBeneficiaries", ALL_USERS)) {
            logDenied("getVerifiedBeneficiaries");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.getVerifiedBeneficiaries();
    }

    @Override
    public User findForNotification(int id) {
        if (!checkAccess("findForNotification", id)) {
            logDenied("findForNotification");
            throw new AccessDeniedException("you can only access your own account");
        }
        return real.findForNotification(id);
    }

    private boolean checkAccess(String action, int targetId) {
        if (currentUser instanceof Admin) {
            return true;
        }
        return switch (action) {
            case "getAllUsers", "createUser", "deleteUser", "notifyUser" -> false; // admin only
            // any logged-in user: donating to a beneficiary, and notifying other users (data not returned)
            case "findBeneficiary", "getVerifiedBeneficiaries", "findForNotification" -> true;
            default -> targetId == currentUser.getUserID();
        };
    }

    private void logDenied(String action) {
        System.out.println("[ACCESS DENIED] user " + currentUser.getUserID() + " tried " + action);
    }
}
