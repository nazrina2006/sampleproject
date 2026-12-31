package com.daycaretrack.app;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ParentRecord {
    public boolean isNew = true;
    public String id = "";
    public String name = "";
    public String email = "";
    public String phone = "";
    public List<String> childIds = new ArrayList<>();

    public static ParentRecord fromDocument(DocumentSnapshot document) {
        ParentRecord parent = new ParentRecord();
        parent.isNew = false;
        parent.id = document.getId();
        parent.name = stringValue(document, "name");
        parent.email = stringValue(document, "email");
        parent.phone = stringValue(document, "phone");
        Object children = document.get("childIds");
        if (children instanceof List<?>) {
            for (Object childId : (List<?>) children) {
                if (childId instanceof String) {
                    parent.childIds.add((String) childId);
                }
            }
        }
        return parent;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> values = new HashMap<>();
        values.put("name", name);
        values.put("email", email);
        values.put("phone", phone);
        values.put("childIds", new ArrayList<>(childIds));
        return values;
    }

    public boolean matches(String query) {
        String normalized = query.toLowerCase(Locale.ROOT);
        return name.toLowerCase(Locale.ROOT).contains(normalized)
                || email.toLowerCase(Locale.ROOT).contains(normalized)
                || phone.toLowerCase(Locale.ROOT).contains(normalized);
    }

    private static String stringValue(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value instanceof String ? (String) value : "";
    }
}
