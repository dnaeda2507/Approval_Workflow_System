package com.cse351.workflow.gui;

import com.cse351.workflow.model.RequestEvent;
import com.cse351.workflow.observer.RequestObserver;

import javax.swing.SwingUtilities;
import java.util.function.Consumer;

/**
 * Observer pattern - ConcreteObserver for the graphical interface.
 *
 * The GUI does not poll the requests: it is notified by the Subject (ApprovalRequest)
 * like every other observer, and then refreshes the table and the notification panel.
 */
public class GuiNotifier implements RequestObserver {

    private final Consumer<RequestEvent> handler;

    public GuiNotifier(Consumer<RequestEvent> handler) {
        this.handler = handler;
    }

    @Override
    public void update(RequestEvent event) {
        // Swing components may only be touched on the Event Dispatch Thread
        if (SwingUtilities.isEventDispatchThread()) {
            handler.accept(event);
        } else {
            SwingUtilities.invokeLater(() -> handler.accept(event));
        }
    }
}
