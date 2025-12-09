# Autonomous Insurance Claims Agent (FNOL Processor)

A lightweight, template-aware Java agent that processes FNOL (First Notice of Loss) PDF documents, detects fields, extracts information, identifies missing data, applies routing logic, and generates a structured JSON output.

---

## 📌 Overview
This project implements an **Autonomous Insurance Claims Processing Agent** capable of:

- Reading FNOL PDF documents (ACORD template provided by client)
- Detecting all **fields present in the template**
- Extracting values (when present) using deterministic regex rules
- Identifying **missing or unfilled fields**
- Reporting **inconsistencies**
- Applying **routing logic** (Fast-track, Manual Review, Specialist, Investigation)
- Producing clean **JSON output**
- Demonstrating expected behavior using a built-in **synthetic example**

> The provided ACORD PDF is an **empty template**, so the agent correctly flags missing values — this is expected and correct behavior.

---

## 🧠 Features

### ✔ Template-Aware Field Detection
The agent scans the PDF and identifies labels such as:

- Policy Number
- Policyholder Name
- Date of Loss
- Incident Location
- Description
- Driver / Owner Details
- VIN / Plate Number
- Estimated Damage
- Contact Details

### ✔ Missing Field Reasoning
Example:
```json
"missingFieldDetails": {
  "dateOfLoss": "Field present in template, but no filled value detected."
}
```

### ✔ Synthetic Example (Demo Mode)
Run:
```
java -jar target/fnol-agent-0.1.0.jar --example
```

---

## 🚀 How to Run

### 1. Build the project
```bash
mvn clean package -DskipTests
```

### 2. Run with PDF
```bash
java -jar target/fnol-agent-0.1.0.jar "ACORD-Automobile-Loss-Notice.pdf"
```

### 3. Run synthetic example
```bash
java -jar target/fnol-agent-0.1.0.jar --example
```

---

## 📄 Sample Output
```json
{
  "extractedFields": {
    "policyNumber": "OTHER",
    "policyholderName": "FAX",
    "dateOfLoss": null,
    "incidentLocation": "IF NOT AT SPECIFIC STREET ADDRESS",
    "estimatedDamage": null,
    "claimType": "injury"
  },
  "templateFields": [
    "Policy Number",
    "Policyholder Name",
    "Date of Loss",
    "Incident Location",
    "Description",
    "Driver Name",
    "Owner Name",
    "Plate Number",
    "Estimated Damage",
    "Contact Phone"
  ],
  "missingFieldDetails": {
    "dateOfLoss": "Field present in template, but no filled value detected.",
    "estimatedDamage": "Field present in template, but no filled value detected."
  },
  "recommendedRoute": "Manual Review",
  "syntheticExample": {
    "policyNumber": "PN-982341",
    "policyholderName": "John Doe",
    "dateOfLoss": "2025-12-09",
    "incidentLocation": "123 Main St, Sample City",
    "estimatedDamage": "18000",
    "claimType": "property",
    "description": "Rear-end collision, minor bumper damage."
  }
}
```

---

## 📁 Project Structure
```
autonomous-insurance-claims-agent/
│ pom.xml
│ README.md
│ outputs/
│ src/
   └── main/java/com/synapx/fnol/
         ├── Main.java
         ├── extractor/
         ├── model/
         └── routing/
```

---


## 📌 Notes
- ACORD form provided by the client is **blank**, so extracted values will be limited.
- The system is designed to handle *filled* PDFs the same way when real claim data exists.
- Clean Java implementation ensures predictability and clarity.

---

## ✨ Author
Prince Kumar Sharma
