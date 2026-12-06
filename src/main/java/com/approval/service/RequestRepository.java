package com.approval.service;

import com.approval.model.ApprovalRequest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory store of all requests (there is no database in this project).
 * Requests are kept in insertion order.
 */
public class RequestRepository {

    private final Map<String, ApprovalRequest> requests = new LinkedHashMap<>();

    public void save(ApprovalRequest r) {
        requests.put(r.getId(), r);
    }

    /** @return the request, or null if there is no request with this id */
    public ApprovalRequest findById(String id) {
        return requests.get(id);
    }

    public List<ApprovalRequest> findAll() {
        return new ArrayList<>(requests.values());
    }
}
