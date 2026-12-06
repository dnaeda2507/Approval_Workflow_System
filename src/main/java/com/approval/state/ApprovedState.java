package com.approval.state;

/** State pattern: ConcreteState (terminal). The request was approved. */
public class ApprovedState extends FinalState {

    @Override
    public String getName() {
        return "Approved";
    }
}
