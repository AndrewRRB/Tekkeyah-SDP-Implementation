package com.tekkeyah.service;

import com.tekkeyah.model.DTO.BeneficiaryOption;
import com.tekkeyah.model.DTO.UserResponse;
import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.model.enums.Skill;

import java.util.List;
import java.util.Set;

/**
 * PATTERN : PROXY (protection) - this interface is the SUBJECT
 *   RealSubject : RealUserService   (does the work)
 *   Proxy       : UserServiceProxy  (checks access rights, then forwards)
 */
public interface UserService {

    User findUser(int id);

    UserResponse getUser(int id);

    List<UserResponse> getAllUsers();

    UserResponse createUser(String name, String email, String countryCode, String phone,
                            NotificationChannel channel);

    void deleteUser(int id);

    UserResponse changeChannel(int id, NotificationChannel channel);

    void notifyUser(int id, String message);

    UserResponse becomeVolunteer(int id);

    UserResponse becomeDonor(int id);

    UserResponse becomeBeneficiary(int id);

    UserResponse updateSkills(int id, Set<Skill> skills);

    UserResponse addNeed(int id, String need);

    UserResponse updateProfile(int id, String fullName, String email, String countryCode, String phone);

    void changePassword(int id, String currentPassword, String newPassword);

    void deleteAccount(int id, String password);

    /** A verified beneficiary a donation can go to (any logged-in user). */
    User findBeneficiary(int id);

    /** Names of the verified beneficiaries, for the donation form (any logged-in user). */
    List<BeneficiaryOption> getVerifiedBeneficiaries();

    /** A user to attach as an Observer, so a message reaches them; never shown to the caller. */
    User findForNotification(int id);
}
