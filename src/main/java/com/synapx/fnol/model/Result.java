package com.synapx.fnol.model;

import java.util.List;
import java.util.Map;

public class Result {
    public Claim extractedFields;
    public List<String> templateFields;
    public List<String> missingFields;
    public Map<String, String> missingFieldDetails;
    public List<String> inconsistencies;
    public String recommendedRoute;
    public String reasoning;
    public Map<String, Object> syntheticExample;

    public Result() {}
}
