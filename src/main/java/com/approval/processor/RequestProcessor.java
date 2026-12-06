package com.approval.processor;

import com.approval.chain.Approver;
import com.approval.model.ApprovalRequest;

/**
 * Template Method pattern: AbstractClass. Owner: K2.
 *
 * SKELETON ONLY. It exists so that WorkflowService compiles.
 * K2 fills it in: process() runs validate -> enrich -> r.submit() ->
 * r.setCurrentApprover(buildChain()) -> archive.
 */
public abstract class RequestProcessor {

    /** The template method. Must stay final so the order of the steps cannot be changed. */
    public final void process(ApprovalRequest r) {
        throw new UnsupportedOperationException("TODO: K2");
    }

    protected abstract void validate(ApprovalRequest r);

    protected abstract Approver buildChain();

    protected void enrich(ApprovalRequest r) {
        // hook: subclasses may override
    }

    protected void archive(ApprovalRequest r) {
        // hook: subclasses may override
    }
}
