package com.cse351.workflow.state;

/** State pattern: ConcreteState (terminal). */
public class ApprovedState extends FinalState {
    @Override
    public String getName() { return "APPROVED"; }
}
