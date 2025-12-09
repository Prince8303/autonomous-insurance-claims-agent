package com.synapx.fnol.routing;

import com.synapx.fnol.model.Claim;
import com.synapx.fnol.model.Result;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Router {
    private static final double DAMAGE_THRESHOLD = 25000.0;
    private static final List<String> SUSPICIOUS = Arrays.asList("fraud", "staged", "inconsistent", "fake", "scam");

    public static Result evaluate(Claim c) {
        Result res = new Result();
        res.extractedFields = c;
        res.missingFields = new ArrayList<>();
        res.inconsistencies = new ArrayList<>();

        // Mandatory fields check
        if (isEmpty(c.policyNumber)) res.missingFields.add("policyNumber");
        if (isEmpty(c.policyholderName)) res.missingFields.add("policyholderName");
        if (isEmpty(c.dateOfLoss)) res.missingFields.add("dateOfLoss");
        if (isEmpty(c.incidentLocation)) res.missingFields.add("incidentLocation");
        if (isEmpty(c.description)) res.missingFields.add("description");
        if (isEmpty(c.claimType)) res.missingFields.add("claimType");
        if (isEmpty(c.estimatedDamage)) res.missingFields.add("estimatedDamage");

        // Basic numeric check for estimatedDamage
        if (!isEmpty(c.estimatedDamage)) {
            try {
                Double.parseDouble(c.estimatedDamage.replaceAll("[^0-9\\.]", ""));
            } catch (Exception e) {
                res.inconsistencies.add("estimatedDamage: not numeric");
            }
        }

        // Priority routing
        if (!res.missingFields.isEmpty()) {
            res.recommendedRoute = "Manual Review";
            res.reasoning = "Missing fields: " + String.join(", ", res.missingFields);
            return res;
        }

        if (!res.inconsistencies.isEmpty()) {
            res.recommendedRoute = "Manual Review";
            res.reasoning = "Inconsistencies: " + String.join(", ", res.inconsistencies);
            return res;
        }

        String desc = c.description == null ? "" : c.description.toLowerCase();
        for (String s : SUSPICIOUS) {
            if (desc.contains(s)) {
                res.recommendedRoute = "Investigation";
                res.reasoning = "Suspicious keyword: " + s;
                return res;
            }
        }

        if ("injury".equalsIgnoreCase(c.claimType)) {
            res.recommendedRoute = "Specialist Queue";
            res.reasoning = "Claim type = injury";
            return res;
        }

        if (!isEmpty(c.estimatedDamage)) {
            try {
                double d = Double.parseDouble(c.estimatedDamage.replaceAll("[^0-9\\.]", ""));
                if (d < DAMAGE_THRESHOLD) {
                    res.recommendedRoute = "Fast-track";
                    res.reasoning = "Estimated damage less than " + (int)DAMAGE_THRESHOLD;
                    return res;
                } else {
                    res.recommendedRoute = "Standard Queue";
                    res.reasoning = "Estimated damage >= " + (int)DAMAGE_THRESHOLD;
                    return res;
                }
            } catch (Exception ignored) {}
        }

        res.recommendedRoute = "Standard Queue";
        res.reasoning = "Default routing";
        return res;
    }

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }
}
