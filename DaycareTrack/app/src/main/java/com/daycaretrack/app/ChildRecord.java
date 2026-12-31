package com.daycaretrack.app;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class ChildRecord {
    public boolean isNew = true;
    public String id = "";
    public String name = "";
    public String parentId = "";
    public Integer ageYears;
    public String photoUrl = "";
    public String photoPath = "";
    public String parentName = "";
    public String parentEmail = "";
    public String parentPhone = "";
    public String emergencyContactName = "";
    public String emergencyContactPhone = "";
    public String emergencyContactRelationship = "";
    public String assignedDaycare = "";

    public static ChildRecord fromDocument(DocumentSnapshot document) {
        ChildRecord record = new ChildRecord();
        record.isNew = false;
        record.id = document.getId();
        record.name = stringValue(document, "name");
        record.parentId = stringValue(document, "parentId");
        Object age = document.get("ageYears");
        if (age instanceof Number) {
            record.ageYears = ((Number) age).intValue();
        }
        record.photoUrl = stringValue(document, "photoUrl");
        record.photoPath = stringValue(document, "photoPath");
        record.parentName = stringValue(document, "parentName");
        record.parentEmail = stringValue(document, "parentEmail");
        record.parentPhone = stringValue(document, "parentPhone");
        record.emergencyContactName = stringValue(document, "emergencyContactName");
        record.emergencyContactPhone = stringValue(document, "emergencyContactPhone");
        record.emergencyContactRelationship =
                stringValue(document, "emergencyContactRelationship");
        record.assignedDaycare = stringValue(document, "assignedDaycare");
        return record;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> values = new HashMap<>();
        values.put("name", name);
        values.put("parentId", parentId);
        values.put("ageYears", ageYears);
        values.put("photoUrl", photoUrl);
        values.put("photoPath", photoPath);
        values.put("parentName", parentName);
        values.put("parentEmail", parentEmail);
        values.put("parentPhone", parentPhone);
        values.put("emergencyContactName", emergencyContactName);
        values.put("emergencyContactPhone", emergencyContactPhone);
        values.put("emergencyContactRelationship", emergencyContactRelationship);
        values.put("assignedDaycare", assignedDaycare);
        return values;
    }

    public boolean matches(String query) {
        String normalized = query.toLowerCase(Locale.ROOT);
        return name.toLowerCase(Locale.ROOT).contains(normalized)
                || parentName.toLowerCase(Locale.ROOT).contains(normalized)
                || assignedDaycare.toLowerCase(Locale.ROOT).contains(normalized);
    }

    private static String stringValue(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value instanceof String ? (String) value : "";
    }
}
