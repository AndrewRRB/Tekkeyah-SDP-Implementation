package com.tekkeyah.security;

import com.tekkeyah.exception.UnauthorizedException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers who is logged in: random token -> user id.
 * Kept in memory only, so everyone logs in again after a server restart.
 */
@Component
public class LoginTokens {

    private final Map<String, Integer> userIds = new ConcurrentHashMap<>();

    public String issue(int userId) {
        String token = UUID.randomUUID().toString();
        userIds.put(token, userId);
        return token;
    }

    /** Logs out one device. An unknown token is ignored. */
    public void revoke(String token) {
        if (token != null) {
            userIds.remove(token.replaceFirst("^Bearer ", ""));
        }
    }

    /** Logs the user out everywhere. */
    public void revokeAll(int userId) {
        userIds.values().removeIf(id -> id == userId);
    }

    /** Logs the user out of every other device, keeping the token they are using now. */
    public void revokeOthers(int userId, String keepToken) {
        String keep = keepToken == null ? "" : keepToken.replaceFirst("^Bearer ", "");
        userIds.entrySet().removeIf(e -> e.getValue() == userId && !e.getKey().equals(keep));
    }

    /** Accepts the raw token or the whole "Bearer ..." header. */
    public int userIdFor(String token) {
        Integer userId = (token == null) ? null : userIds.get(token.replaceFirst("^Bearer ", ""));
        if (userId == null) {
            throw new UnauthorizedException("please log in");
        }
        return userId;
    }
}
