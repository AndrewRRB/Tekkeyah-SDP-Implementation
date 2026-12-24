package com.tekkeyah.pattern.adapter;

import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.pattern.adapter.TwilioRestClient.PhoneNumber;
import com.tekkeyah.service.RealUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** The whole chain as Spring builds it: channel -> strategy -> adapter -> vendor. */
@SpringBootTest
@Transactional
class MessageDeliveryTest {

    @Autowired private RealUserService users;
    @MockitoSpyBean private TwilioRestClient twilio;
    @MockitoSpyBean private WhatsAppCloudApi whatsApp;

    private User userOn(NotificationChannel channel) {
        int id = users.createUser("Mona", "mona" + System.nanoTime() + "@example.com", "+20", "01012345678", channel).id();
        clearInvocations(twilio, whatsApp); // forget any welcome message
        return users.findUser(id);
    }

    @Test
    void smsUserIsReachedThroughTwilioOnly() {
        userOn(NotificationChannel.SMS).notify("Your seat is ready");
        verify(twilio).createMessage(eq(new PhoneNumber("+201012345678")), any(), eq("Your seat is ready"));
        verifyNoInteractions(whatsApp);
    }

    @Test
    void whatsAppUserIsReachedThroughWhatsAppOnly() {
        userOn(NotificationChannel.WHATSAPP).notify("Your seat is ready");
        verify(whatsApp).postMessage(any(), contains("Your seat is ready"));
        verifyNoInteractions(twilio);
    }
}
