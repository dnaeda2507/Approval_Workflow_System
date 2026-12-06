package com.approval.state;

/** State pattern: ConcreteState (terminal). The requester cancelled the request. */
public class CancelledState extends FinalState {

    @Override
    public String getName() {
        return "Cancelled";
    }
}
