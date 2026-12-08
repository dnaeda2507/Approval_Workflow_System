package com.cse351.workflow.notification;

import com.cse351.workflow.model.Employee;
import com.cse351.workflow.observer.Notification;

import java.util.Locale;

/** Strategy pattern: ConcreteStrategy. Simulated e-mail with an address and a subject line. */
public class EmailChannel implements NotificationChannel {

    private static final String DOMAIN = "company.com";

    @Override
    public String getName() { return "E-mail"; }

    @Override
    public String deliver(Notification n) {
        String subject = n.event().getRequest().getId() + " " + n.event().getType();
        return "[e-mail -> " + addressOf(n.to()) + "] Subject: " + subject + " | " + n.text();
    }

    /** "Bar\u0131\u015f Doruk Ba\u015faran" -> "baris.doruk.basaran@company.com" (Turkish letters folded to ASCII). */
    static String addressOf(Employee e) {
        String ascii = e.getName()
                .replace('\u0131', 'i').replace('\u0130', 'I')     // \u0131 \u0130
                .replace('\u015f', 's').replace('\u015e', 'S')     // \u015f \u015e
                .replace('\u011f', 'g').replace('\u011e', 'G')     // \u011f \u011e
                .replace('\u00fc', 'u').replace('\u00dc', 'U')     // \u00fc \u00dc
                .replace('\u00f6', 'o').replace('\u00d6', 'O')     // \u00f6 \u00d6
                .replace('\u00e7', 'c').replace('\u00c7', 'C');    // \u00e7 \u00c7
        return ascii.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", ".") + "@" + DOMAIN;
    }

    @Override
    public String toString() { return getName(); }
}
