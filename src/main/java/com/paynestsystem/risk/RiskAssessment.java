package com.paynestsystem.risk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// The risk result: the final level plus the reasons that led to it.
public final class RiskAssessment {

    private final RiskLevel level;
    private final List<String> reasons;

    public RiskAssessment(RiskLevel level, List<String> reasons) {
        if (level == null) {
            throw new IllegalArgumentException("Risk level is required.");
        }
        this.level = level;
        this.reasons = reasons != null ? new ArrayList<>(reasons) : new ArrayList<>();
    }

    public RiskLevel getLevel() {
        return level;
    }

    public List<String> getReasons() {
        return Collections.unmodifiableList(reasons);
    }

    @Override
    public String toString() {
        return level + " " + reasons;
    }
}