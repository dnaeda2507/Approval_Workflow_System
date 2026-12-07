package com.cse351.workflow.state;

/** State pattern: ConcreteState (terminal). */
public class RejectedState extends FinalState {
    @Override
    public String getName() { return "REJECTED"; }
}
