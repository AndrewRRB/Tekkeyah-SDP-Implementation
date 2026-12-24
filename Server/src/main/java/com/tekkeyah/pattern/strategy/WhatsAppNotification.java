package com.tekkeyah.pattern.strategy;

import com.tekkeyah.model.entity.User;
import com.tekkeyah.pattern.adapter.MessageGateway;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/** STRATEGY: the user chose WhatsApp. Which company delivers it is the gateway's business (ADAPTER). */
@Component("whatsAppNotification")
public class WhatsAppNotification implements NotificationStrategy {

    private final MessageGateway gateway;

    public WhatsAppNotification(@Qualifier("whatsAppGateway") MessageGateway gateway) {
        this.gateway = gateway;
    }

    /** A message that fails is only logged: it must not undo the payment or event behind it. */
    @Override
    public void send(User to, String msg) {
        if (to.getPhone() == null || !gateway.sendText(to.getPhone(), msg)) {
            System.out.println("[WHATSAPP NOT SENT] To: " + to.getName() + " | Message: " + msg);
        }
    }
}
