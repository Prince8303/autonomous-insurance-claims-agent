package com.synapx.fnol;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.synapx.fnol.extractor.PdfExtractor;
import com.synapx.fnol.model.Claim;
import com.synapx.fnol.model.Result;
import com.synapx.fnol.routing.Router;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    // Mandatory fields for the assessment
    private static final String[] MANDATORY = new String[] {
            "policyNumber", "policyholderName", "dateOfLoss",
            "incidentLocation", "description", "claimType", "estimatedDamage"
    };

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: java -jar fnol-agent.jar <path-to-fnol-pdf>");
            System.exit(1);
        }
        String pdfPath = args[0];

        // 1) Extract text and fields
        String text = PdfExtractor.extractText(pdfPath);
        Claim extracted = PdfExtractor.extractFields(text);

        // 2) Detect which fields are present in the template (labels)
        List<String> templateFields = PdfExtractor.detectTemplateFields(text);

        // 3) Evaluate routing
        Result routeResult = Router.evaluate(extracted);

        // 4) Build missingFieldDetails and strengthen missing fields reporting
        Map<String, String> missingDetails = new HashMap<>();
        for (String field : MANDATORY) {
            boolean presentInTemplate = templateFields.stream()
                    .anyMatch(tf -> tf.replaceAll("\\s+","").equalsIgnoreCase(toHumanLabel(field).replaceAll("\\s+","")));
            boolean presentValue = hasValueFor(extracted, field);
            if (!presentValue) {
                if (presentInTemplate) {
                    missingDetails.put(field, "Field present in template, but no filled value detected.");
                } else {
                    missingDetails.put(field, "Field not present in template or label not detected.");
                }
            }
        }

        // 5) Synthetic example to show expected filled JSON (for reviewers)
        Map<String, Object> synthetic = new HashMap<>();
        synthetic.put("policyNumber", "PN-982341");
        synthetic.put("policyholderName", "John Doe");
        synthetic.put("dateOfLoss", LocalDate.now().toString());
        synthetic.put("incidentLocation", "123 Main St, Sample City");
        synthetic.put("estimatedDamage", "18000");
        synthetic.put("claimType", "property");
        synthetic.put("description", "Rear-end collision, minor bumper damage.");

        // 6) Prepare final result object
        Result finalResult = new Result();
        finalResult.extractedFields = extracted;
        finalResult.templateFields = templateFields;
        finalResult.missingFields = routeResult.missingFields;
        finalResult.missingFieldDetails = missingDetails;
        finalResult.inconsistencies = routeResult.inconsistencies;
        finalResult.recommendedRoute = routeResult.recommendedRoute;
        finalResult.reasoning = routeResult.reasoning;
        finalResult.syntheticExample = synthetic;

        // 7) Output JSON and save
        ObjectMapper om = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        String json = om.writeValueAsString(finalResult);
        System.out.println(json);

        Path out = Path.of("outputs");
        if (!Files.exists(out)) Files.createDirectories(out);
        String outFile = "outputs/" + Path.of(pdfPath).getFileName().toString().replaceAll("\\.pdf$", "") + ".json";
        Files.writeString(Path.of(outFile), json);
        System.out.println("Saved to: " + outFile);
    }

    // Map internal field name to readable label used in template detection
    private static String toHumanLabel(String internal) {
        switch (internal) {
            case "policyNumber": return "Policy Number";
            case "policyholderName": return "Policyholder Name";
            case "dateOfLoss": return "Date of Loss";
            case "incidentLocation": return "Incident Location";
            case "description": return "Description";
            case "claimType": return "Claim Type";
            case "estimatedDamage": return "Estimated Damage";
            default: return internal;
        }
    }

    // Determine whether the extracted Claim has a (non-empty) value for a field
    private static boolean hasValueFor(Claim c, String field) {
        switch (field) {
            case "policyNumber": return nonEmpty(c.policyNumber);
            case "policyholderName": return nonEmpty(c.policyholderName);
            case "dateOfLoss": return nonEmpty(c.dateOfLoss);
            case "incidentLocation": return nonEmpty(c.incidentLocation);
            case "description": return nonEmpty(c.description);
            case "claimType": return nonEmpty(c.claimType) && !"unknown".equalsIgnoreCase(c.claimType);
            case "estimatedDamage": return nonEmpty(c.estimatedDamage);
            default: return false;
        }
    }

    private static boolean nonEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
