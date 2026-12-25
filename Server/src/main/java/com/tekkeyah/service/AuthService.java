package com.tekkeyah.service;

import com.tekkeyah.exception.AccessDeniedException;
import com.tekkeyah.exception.InvalidCredentialsException;
import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.exception.UnauthorizedException;
import com.tekkeyah.model.DTO.AuthResponse;
import com.tekkeyah.model.DTO.ForgotPasswordRequest;
import com.tekkeyah.model.DTO.LoginRequest;
import com.tekkeyah.model.DTO.ResetPasswordRequest;
import com.tekkeyah.model.DTO.SignUpRequest;
import com.tekkeyah.model.DTO.UserResponse;
import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.pattern.proxy.UserServiceProxy;
import com.tekkeyah.security.LoginTokens;
import com.tekkeyah.security.PasswordResetCodes;
import com.tekkeyah.util.PasswordHasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ============================================================================
 * PART : Sign up and log in (UML: User.login(username, password), passwordHash)
 * ----------------------------------------------------------------------------
 * Sign up = UserService's normal user rules + a salted password hash + the
 * role profile the person picked (composition). Login = find by email and
 * compare hashes. Both return a login token; controllers trade it for a
 * UserServiceProxy (PROXY pattern) with userServiceFor(token).
 * ============================================================================
 */
@Service
@Transactional
public class AuthService {

    static final int MIN_PASSWORD_LENGTH = 8;
    private static final String BAD_CREDENTIALS = "invalid email or password";
    private static final String BAD_RESET_CODE = "the code is wrong or has expired";

    private final RealUserService real;
    private final PasswordHasher passwordHasher;
    private final LoginTokens loginTokens;
    private final PasswordResetCodes resetCodes;

    public AuthService(RealUserService real, PasswordHasher passwordHasher, LoginTokens loginTokens,
                       PasswordResetCodes resetCodes) {
        this.real = real;
        this.passwordHasher = passwordHasher;
        this.loginTokens = loginTokens;
        this.resetCodes = resetCodes;
    }

    public AuthResponse signUp(SignUpRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("request body is required");
        }
        String password = req.password();
        requireLongEnough(password);
        User saved = real.registerAccount(req.fullName(), req.email(),
                req.countryCode(), req.phone(), req.channel(), passwordHasher.hash(password), req.role());
        saved.notify("Welcome to Tekkeyah, " + saved.getName() + "!");
        return AuthResponse.from(UserResponse.from(saved), loginTokens.issue(saved.getUserID()));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        if (req == null || req.password() == null) {
            throw new InvalidCredentialsException(BAD_CREDENTIALS);
        }
        User user = real.findByEmail(req.email())
                .filter(u -> passwordHasher.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new InvalidCredentialsException(BAD_CREDENTIALS));
        return AuthResponse.from(UserResponse.from(user), loginTokens.issue(user.getUserID()));
    }

    /**
     * Forgot password, step 1: sends a code through the user's channel. The caller
     * is never told whether the email has an account or the hourly limit was hit.
     */
    @Transactional(readOnly = true)
    public void forgotPassword(ForgotPasswordRequest req) {
        if (req == null || req.email() == null || req.email().isBlank()) {
            throw new IllegalArgumentException("email is required");
        }
        real.findByEmail(req.email()).ifPresent(user -> resetCodes.issue(user.getUserID())
                .ifPresent(code -> real.notifyPrivately(user, "Your Tekkeyah password reset code is " + code
                        + ". It expires in 10 minutes. If you did not ask for it, ignore this message.")));
    }

    /** Forgot password, step 2: code + new password. Every open login of the user ends. */
    public void resetPassword(ResetPasswordRequest req) {
        if (req == null || req.code() == null) {
            throw new IllegalArgumentException(BAD_RESET_CODE);
        }
        requireLongEnough(req.newPassword()); // first, so a short password doesn't use up the code
        User user = real.findByEmail(req.email())
                .filter(u -> resetCodes.redeem(u.getUserID(), req.code().trim()))
                .orElseThrow(() -> new IllegalArgumentException(BAD_RESET_CODE));
        real.resetPassword(user, req.newPassword());
        loginTokens.revokeAll(user.getUserID());
        real.notifyPrivately(user, "Your Tekkeyah password was changed.");
    }

    static void requireLongEnough(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    /** Logout: the token stops working on the server, not only in the browser. */
    public void logout(String token) {
        loginTokens.revoke(token);
    }

    /** PROXY: the user service as the logged-in user may use it (401 when not logged in). */
    @Transactional(readOnly = true)
    public UserService userServiceFor(String token) {
        return new UserServiceProxy(real, currentUser(token));
    }

    /** After a password change: the other devices of this login must sign in again. */
    public void logOutOtherSessions(String token) {
        loginTokens.revokeOthers(loginTokens.userIdFor(token), token);
    }

    /** For admin-only actions: 401 when not logged in, 403 when logged in as anyone but an admin. */
    @Transactional(readOnly = true)
    public Admin currentAdmin(String token) {
        if (currentUser(token) instanceof Admin admin) {
            return admin;
        }
        throw new AccessDeniedException("only an admin can do this");
    }

    private User currentUser(String token) {
        try {
            User user = real.findUser(loginTokens.userIdFor(token));
            if (user.isDeleted()) { // anonymised accounts keep their row but can no longer log in
                throw new UnauthorizedException("this account no longer exists");
            }
            return user;
        } catch (ResourceNotFoundException e) {
            throw new UnauthorizedException("this account no longer exists");
        }
    }
}
