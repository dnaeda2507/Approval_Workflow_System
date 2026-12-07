package com.cse351.workflow.state;

/** State pattern: ConcreteState (terminal). */
public class CancelledState extends FinalState {
    @Override
    public String getName() { return "CANCELLED"; }
}
