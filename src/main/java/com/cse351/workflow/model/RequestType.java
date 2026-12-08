package com.cse351.workflow.model;

/** Kinds of requests the workflow supports, with the prefix of their ids (EX-1, LV-2, TR-3). */
public enum RequestType {
    LEAVE("LV"),
    EXPENSE("EX"),
    TRAVEL("TR");

    private final String idPrefix;

    RequestType(String idPrefix) {
        this.idPrefix = idPrefix;
    }

    public String getIdPrefix() { return idPrefix; }
}
