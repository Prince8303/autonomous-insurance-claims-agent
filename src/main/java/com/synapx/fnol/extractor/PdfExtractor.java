package com.synapx.fnol.extractor;

import com.synapx.fnol.model.Claim;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PdfExtractor: text extraction, field extraction, and template-field detection.
 */
public class PdfExtractor {

    public static String extractText(String pdfPath) throws Exception {
        try (PDDocument doc = Loader.loadPDF(new File(pdfPath))) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        }
    }

    public static Claim extractFields(String text) {
        Claim c = new Claim();
        if (text == null) return c;

        String t = normalize(text);

        // Field extraction (multiple-fallback patterns)
        c.policyNumber = firstMatchAny(t,
                "(?i)policy\\s*(?:number|no\\.?|#)[:\\s]*([A-Z0-9\\-\\/]+)",
                "(?i)pol\\.?\\s*#[:\\s]*([A-Z0-9\\-\\/]+)",
                "(?m)^(POLICY[:\\s]*)([A-Z0-9\\-\\/]+)"
        );

        c.policyholderName = firstMatchAny(t,
                "(?i)(?:name of insured|insured\\s*name|insured)[:\\s]*([A-Z][A-Za-z,\\.\\s'\\-]{2,160})"
        );

        c.dateOfLoss = firstMatchAny(t,
                "(?i)date of loss[:\\s]*([0-3]?\\d[\\/\\-][01]?\\d[\\/\\-]\\d{2,4})",
                "(?i)loss date[:\\s]*([0-3]?\\d[\\/\\-][01]?\\d[\\/\\-]\\d{2,4})",
                "\\b(\\d{4}[-/]\\d{1,2}[-/]\\d{1,2})\\b",
                "(?i)\\b(january|february|march|april|may|june|july|august|september|october|november|december)\\s+\\d{1,2},?\\s+\\d{4}\\b"
        );

        c.incidentLocation = firstMatchAny(t,
                "(?i)(?:location of loss|incident location|address of loss|place of loss)[:\\s]*([A-Z0-9A-Za-z\\,\\.\\-\\s]{5,200})"
        );

        c.contactPhone = firstMatchAny(t,
                "(?i)(?:phone|tel|telephone|contact)[:\\s]*([\\+]?\\d[\\d\\-()\\s]{6,20}\\d)",
                "(?m)(?:\\bPhone\\b|\\bCell\\b).{0,40}?(\\+?\\d[\\d\\-()\\s]{6,20}\\d)"
        );

        c.contactEmail = firstMatch(t, "(?i)([A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6})");

        c.vin = firstMatchAny(t,
                "(?i)vin[:\\s]*([A-HJ-NPR-Z0-9]{11,17})",
                "\\b([A-HJ-NPR-Z0-9]{17})\\b"
        );

        c.plateNumber = firstMatchAny(t,
                "(?i)(?:plate|license|plate number|lic\\.|reg\\.|registration)[:\\s]*([A-Z0-9\\-\\s]{2,12})"
        );

        c.estimatedDamage = firstMatchAny(t,
                "(?i)(?:estimated damage|estimate amount|estimate[:\\s]*amount|loss estimate)[:\\s]*\\$?\\s*([0-9,]+(?:\\.\\d{2})?)",
                "(?i)total loss amount[:\\s]*\\$?\\s*([0-9,]+(?:\\.\\d{2})?)"
        );

        // Description cleanup: try narrative labels first, else fallback trimmed portion
        String desc = firstMatchAny(t,
                "(?i)(?:description of accident|description of loss|describe damage|remarks)[:\\s]*([\\s\\S]{20,800})",
                "(?m)(?<=LOSS\\s*\\n)[\\s\\S]{20,600}"
        );
        if (desc != null) {
            desc = desc.replaceAll("(?i)\\b(phone|fax|email|primary|secondary|insured|owner)\\b.*", "").trim();
            if (desc.length() > 400) desc = desc.substring(0, 400).trim() + "...";
            c.description = desc;
        } else {
            String cleaned = t.replaceAll("\\n{2,}", "\n").trim();
            c.description = cleaned.length() > 300 ? cleaned.substring(0, 300) + "..." : cleaned;
        }

        // Claim type heuristic
        String lower = t.toLowerCase();
        if (lower.contains("bodily") || lower.contains("injur") || lower.contains("injured") || lower.contains("fatal")) {
            c.claimType = "injury";
        } else if (lower.contains("property") || lower.contains("vehicle") || lower.contains("damage")) {
            c.claimType = "property";
        } else {
            c.claimType = "unknown";
        }

        return c;
    }

    /**
     * Detect common form fields that appear in an ACORD-style template.
     * Returns a list of human-friendly field labels found in the template.
     */
    public static List<String> detectTemplateFields(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        String t = normalize(text).toLowerCase();

        if (t.contains("policy number") || t.contains("policy no") || t.contains("pol. #")) out.add("Policy Number");
        if (t.contains("name of insured") || t.contains("insured name") || t.contains("insured")) out.add("Policyholder Name");
        if (t.contains("date of loss") || t.contains("loss date")) out.add("Date of Loss");
        if (t.contains("location of loss") || t.contains("incident location") || t.contains("place of loss")) out.add("Incident Location");
        if (t.contains("description of accident") || t.contains("description of loss") || t.contains("remarks")) out.add("Description");
        if (t.contains("driver") || t.contains("driver's name")) out.add("Driver Name");
        if (t.contains("owner") || t.contains("owner's name")) out.add("Owner Name");
        if (t.contains("vin") || t.contains("vehicle identification")) out.add("VIN");
        if (t.contains("plate") || t.contains("license") || t.contains("registration")) out.add("Plate Number");
        if (t.contains("estimate") || t.contains("estimated damage") || t.contains("estimate amount")) out.add("Estimated Damage");
        if (t.contains("phone") || t.contains("telephone")) out.add("Contact Phone");
        if (t.contains("email")) out.add("Contact Email");

        return out;
    }

    // Normalize whitespace while preserving newlines
    private static String normalize(String text) {
        return text.replace("\r", "\n").replaceAll("[ \\t\\x0B\\f]+", " ").trim();
    }

    // Try several patterns and return the first matched capture
    private static String firstMatchAny(String text, String... patterns) {
        for (String p : patterns) {
            String m = firstMatch(text, p);
            if (m != null && !m.isEmpty()) return m;
        }
        return null;
    }

    private static String firstMatch(String text, String pattern) {
        Pattern p = Pattern.compile(pattern, Pattern.MULTILINE);
        Matcher m = p.matcher(text);
        if (m.find()) {
            for (int i = m.groupCount(); i >= 1; i--) {
                String g = m.group(i);
                if (g != null && !g.isEmpty()) return g.trim();
            }
            String g = m.group();
            if (g != null) return g.trim();
        }
        return null;
    }
}
