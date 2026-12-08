package com.cse351.workflow.service;

import com.cse351.workflow.model.ApprovalRequest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** In-memory storage for requests (no database in this project). */
public class RequestRepository {

    private final Map<String, ApprovalRequest> requests = new LinkedHashMap<>();

    public void save(ApprovalRequest r) {
        requests.put(r.getId(), r);
    }

    /** Returns null if there is no request with this id. */
    public ApprovalRequest findById(String id) {
        return requests.get(id);
    }

    public List<ApprovalRequest> findAll() {
        return new ArrayList<>(requests.values());
    }
}
