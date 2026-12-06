package com.approval.state;

/** State pattern: ConcreteState (terminal). The request was rejected. */
public class RejectedState extends FinalState {

    @Override
    public String getName() {
        return "Rejected";
    }
}
