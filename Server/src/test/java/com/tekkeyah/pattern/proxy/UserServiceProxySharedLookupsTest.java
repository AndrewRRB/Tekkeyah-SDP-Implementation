package com.tekkeyah.pattern.proxy;

import com.tekkeyah.exception.AccessDeniedException;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.service.RealUserService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** The three lookups any logged-in user may make about another user, and nothing more. */
class UserServiceProxySharedLookupsTest {

    private final RealUserService real = mock(RealUserService.class);

    private UserServiceProxy donor() {
        User user = new User();
        user.setUserID(1);
        return new UserServiceProxy(real, user);
    }

    @Test
    void donorMayPickABeneficiaryAndNotifyOthers() {
        UserServiceProxy proxy = donor();
        proxy.findBeneficiary(2);
        proxy.getVerifiedBeneficiaries();
        proxy.findForNotification(3);
        verify(real).findBeneficiary(2);
        verify(real).getVerifiedBeneficiaries();
        verify(real).findForNotification(3);
    }

    @Test
    void theOtherUsersRecordStaysClosed() {
        UserServiceProxy proxy = donor();
        assertThrows(AccessDeniedException.class, () -> proxy.findUser(2));
        assertThrows(AccessDeniedException.class, () -> proxy.getUser(2));
    }
}
