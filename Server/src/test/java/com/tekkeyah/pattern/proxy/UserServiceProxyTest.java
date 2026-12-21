package com.tekkeyah.pattern.proxy;

import com.tekkeyah.exception.AccessDeniedException;
import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.service.RealUserService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class UserServiceProxyTest {

    private final RealUserService real = mock(RealUserService.class);

    private UserServiceProxy proxyFor(User user, int id) {
        user.setUserID(id);
        return new UserServiceProxy(real, user);
    }

    @Test
    void donorCannotReachAnotherUser() {
        UserServiceProxy proxy = proxyFor(new User(), 1);
        assertThrows(AccessDeniedException.class, () -> proxy.getUser(2));
        assertThrows(AccessDeniedException.class, () -> proxy.updateProfile(2, "n", "e@x.com", null, null));
        assertThrows(AccessDeniedException.class, () -> proxy.deleteAccount(2, "pw"));
        assertThrows(AccessDeniedException.class, proxy::getAllUsers);
        assertThrows(AccessDeniedException.class, () -> proxy.deleteUser(1)); // admin only, even for yourself
        verifyNoInteractions(real);
    }

    @Test
    void donorReachesOwnRecord() {
        proxyFor(new User(), 1).getUser(1);
        verify(real).getUser(1);
    }

    @Test
    void adminReachesAnyUser() {
        UserServiceProxy proxy = proxyFor(new Admin(), 3);
        proxy.getUser(2);
        proxy.getAllUsers();
        verify(real).getUser(2);
        verify(real).getAllUsers();
    }
}
