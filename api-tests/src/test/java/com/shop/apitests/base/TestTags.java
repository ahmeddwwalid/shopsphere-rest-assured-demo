package com.shop.apitests.base;

/**
 * JUnit 5 tag names. Run one group with: mvnw test -Dgroups=bva
 * Combine with commas (OR): mvnw test -Dgroups="bva,decision-table"
 */
public final class TestTags {
    private TestTags() {}

    public static final String SMOKE = "smoke";                       // fast happy paths, run first in the demo
    public static final String EP = "ep";                             // equivalence partitioning
    public static final String BVA = "bva";                           // boundary value analysis
    public static final String DECISION_TABLE = "decision-table";     // decision table testing
    public static final String STATE_TRANSITION = "state-transition"; // state transition testing
    public static final String SECURITY = "security";                 // authentication / authorization
    public static final String SCHEMA = "schema";                     // JSON schema (contract) validation
    public static final String DEMO_DEFECT = "demo-defect";           // fails when the backend runs with the injected defect
}
