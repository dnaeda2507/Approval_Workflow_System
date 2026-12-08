package com.cse351.workflow.notification;

import com.cse351.workflow.model.Employee;
import com.cse351.workflow.observer.Notification;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Strategy pattern: Context.
 *
 * EmployeeNotifier and ApproverNotifier hand every notification to this class. It puts the
 * notification in the user's inbox and sends it through the channel (strategy) that the
 * user chose. Changing the channel at runtime changes the behaviour, not the code.
 */
public class NotificationDispatcher implements Consumer<Notification> {

    private final List<NotificationChannel> channels =
            List.of(new InAppChannel(), new EmailChannel(), new SmsChannel());
    private final Map<String, NotificationChannel> channelOfUser = new HashMap<>();
    private final NotificationCenter inbox;
    private final Consumer<Delivery> out;

    /** @param out receives every delivery (printed by the CLI, shown in the GUI panel) */
    public NotificationDispatcher(NotificationCenter inbox, Consumer<Delivery> out) {
        this.inbox = inbox;
        this.out = out;
    }

    @Override
    public void accept(Notification n) {
        inbox.add(n);
        NotificationChannel channel = channelOf(n.to());
        out.accept(new Delivery(n, channel.getName(), channel.deliver(n)));
    }

    /** The channels a user can choose from. The first one is the default. */
    public List<NotificationChannel> getChannels() { return channels; }

    public NotificationChannel channelOf(Employee e) {
        return channelOfUser.getOrDefault(e.getId(), channels.get(0));
    }

    public void setChannel(Employee e, NotificationChannel channel) {
        if (e == null || channel == null) {
            throw new IllegalArgumentException("A user and a channel are required");
        }
        channelOfUser.put(e.getId(), channel);
    }

    /** Selects a channel by its (case-insensitive) name, e.g. "sms". */
    public void setChannel(Employee e, String channelName) {
        NotificationChannel channel = channels.stream()
                .filter(c -> c.getName().equalsIgnoreCase(channelName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown channel " + channelName));
        setChannel(e, channel);
    }
}
