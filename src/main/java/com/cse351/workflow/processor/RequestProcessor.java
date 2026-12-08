package com.cse351.workflow.processor;

import com.cse351.workflow.chain.Approver;
import com.cse351.workflow.model.ApprovalRequest;

/**
 * Template Method: AbstractClass.
 *
 * process() fixes the order of the steps for every request type; subclasses only
 * fill in the steps that differ. It does NOT run the chain: it attaches the chain
 * and the request waits for the first approver.
 */
public abstract class RequestProcessor {

    /** The template method. final, so subclasses cannot change the order. */
    public final void process(ApprovalRequest r) {
        if (!r.isDraft()) {
            throw new IllegalStateException(r.getId() + " was already submitted");
        }
        validate(r);                         // abstract step
        enrich(r);                           // hook
        r.setCurrentApprover(approvalChainFor(r));   // set BEFORE submit, so the SUBMITTED
                                                     // event already knows the first approver
        r.submit();                          // Draft -> Submitted (State), observers notified
        archive(r);                          // hook
    }

    /**
     * Fixed step (not overridable): the subclass's chain without the requester's own level,
     * so nobody approves their own request. Fails if nobody else can approve it.
     */
    private Approver approvalChainFor(ApprovalRequest r) {
        Approver chain = buildChain(r).withoutRole(r.getRequester().getRole());
        if (chain == null || !chain.canReachApproval(r)) {
            throw new IllegalArgumentException("Nobody else has the authority to approve this request");
        }
        return chain;
    }

    /** Throws IllegalArgumentException with a clear message if the request is not valid. */
    protected abstract void validate(ApprovalRequest r);

    /**
     * Builds a NEW chain for this request and returns its first handler.
     * Gets the request because the chain may depend on it (e.g. sick leave ends at HR).
     */
    protected abstract Approver buildChain(ApprovalRequest r);

    /** Hook: prepare the request before it is submitted. Default: nothing. */
    protected void enrich(ApprovalRequest r) { }

    /** Hook: runs after the request is submitted. Default: nothing. */
    protected void archive(ApprovalRequest r) { }
}
