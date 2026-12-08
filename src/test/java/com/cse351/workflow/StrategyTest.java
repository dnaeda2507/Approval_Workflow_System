package com.cse351.workflow;

import com.cse351.workflow.model.ApprovalRequest;
import com.cse351.workflow.model.ExpenseRequest;
import com.cse351.workflow.notification.Delivery;
import com.cse351.workflow.notification.NotificationCenter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Strategy (notification channels) and the per-user inbox. */
class StrategyTest {

    private Delivery lastDeliveryTo(TestSupport t, String userId) {
        Delivery found = null;
        for (Delivery d : t.deliveries) {
            if (d.notification().to().getId().equals(userId)) {
                found = d;
            }
        }
        return found;
    }

    @Test
    void defaultChannelIsInApp() {
        TestSupport t = new TestSupport();
        t.ctx.getService().submitRequest(new ExpenseRequest(t.anil, 100, "TRAVEL", true));
        Delivery d = lastDeliveryTo(t, t.anil.getId());
        assertEquals("In-app", d.channel());
        assertTrue(d.text().startsWith("[in-app -> "));
    }

    @Test
    void switchingToEmailChangesHowTheSameNotificationIsSent() {
        TestSupport t = new TestSupport();
        t.ctx.getDispatcher().setChannel(t.anil, "E-mail");
        ApprovalRequest r = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        t.ctx.getService().submitRequest(r);
        Delivery d = lastDeliveryTo(t, t.anil.getId());
        assertEquals("E-mail", d.channel());
        // Turkish letters are folded for the address: Anil Yesil
        assertTrue(d.text().contains("anil.yesil@company.com"));
        assertTrue(d.text().contains("Subject: " + r.getId() + " SUBMITTED"));
    }

    @Test
    void smsIsShort() {
        TestSupport t = new TestSupport();
        t.ctx.getDispatcher().setChannel(t.baris, "sms");
        t.ctx.getService().submitRequest(new ExpenseRequest(t.anil, 100, "TRAVEL", true));
        Delivery d = lastDeliveryTo(t, t.baris.getId());
        assertEquals("SMS", d.channel());
        String body = d.text().substring(d.text().indexOf("] ") + 2);
        assertTrue(body.length() <= 70);
    }

    @Test
    void unknownChannelGivesAClearError() {
        TestSupport t = new TestSupport();
        assertThrows(IllegalArgumentException.class, () -> t.ctx.getDispatcher().setChannel(t.anil, "pigeon"));
    }

    @Test
    void inboxKeepsNotificationsAndCountsUnread() {
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 100, "TRAVEL", true);
        t.ctx.getService().submitRequest(r);
        NotificationCenter inbox = t.ctx.getInbox();
        assertEquals(1, inbox.unreadCount(t.anil));      // "your request was submitted"
        assertEquals(1, inbox.unreadCount(t.baris));     // "waiting for your approval"

        inbox.markAllRead(t.anil);
        assertEquals(0, inbox.unreadCount(t.anil));
        t.ctx.getService().approve(r.getId(), t.baris);
        assertEquals(1, inbox.unreadCount(t.anil));      // "approved"
        assertEquals(2, inbox.inboxOf(t.anil).size());
    }

    @Test
    void everyInboxContainsOnlyItsOwnersNotifications() {
        // privacy: the user interfaces show a user only their own inbox
        TestSupport t = new TestSupport();
        ApprovalRequest r = new ExpenseRequest(t.anil, 5_000, "TRAVEL", true);
        t.ctx.getService().submitRequest(r);
        t.ctx.getService().approve(r.getId(), t.baris);
        for (var user : t.ctx.getEmployees()) {
            assertTrue(t.ctx.getInbox().inboxOf(user).stream()
                    .allMatch(n -> n.to().getId().equals(user.getId())));
        }
        assertEquals(0, t.ctx.getInbox().inboxOf(t.eda).size());   // not involved: nothing at all
    }

    @Test
    void inboxIsFilledWhateverTheChannel() {
        TestSupport t = new TestSupport();
        t.ctx.getDispatcher().setChannel(t.anil, "SMS");
        t.ctx.getService().submitRequest(new ExpenseRequest(t.anil, 100, "TRAVEL", true));
        assertEquals(1, t.ctx.getInbox().inboxOf(t.anil).size());
    }
}
