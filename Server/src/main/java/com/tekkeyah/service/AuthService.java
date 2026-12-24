package com.tekkeyah.service;

import com.tekkeyah.exception.AccessDeniedException;
import com.tekkeyah.exception.InvalidCredentialsException;
import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.exception.UnauthorizedException;
import com.tekkeyah.model.DTO.AuthResponse;
import com.tekkeyah.model.DTO.LoginRequest;
import com.tekkeyah.model.DTO.SignUpRequest;
import com.tekkeyah.model.DTO.UserResponse;
import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.pattern.proxy.UserServiceProxy;
import com.tekkeyah.security.LoginTokens;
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

    private final RealUserService real;
    private final PasswordHasher passwordHasher;
    private final LoginTokens loginTokens;

    public AuthService(RealUserService real, PasswordHasher passwordHasher, LoginTokens loginTokens) {
        this.real = real;
        this.passwordHasher = passwordHasher;
        this.loginTokens = loginTokens;
    }

    public AuthResponse signUp(SignUpRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("request body is required");
        }
        String password = req.password();
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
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

    /** PROXY: the user service as the logged-in user may use it (401 when not logged in). */
    @Transactional(readOnly = true)
    public UserService userServiceFor(String token) {
        return new UserServiceProxy(real, currentUser(token));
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
            return real.findUser(loginTokens.userIdFor(token));
        } catch (ResourceNotFoundException e) {
            throw new UnauthorizedException("this account no longer exists");
        }
    }
}
