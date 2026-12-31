package com.daycaretrack.app;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class FirebaseParentRepository {
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public String newDocumentId() {
        return firestore.collection("parents").document().getId();
    }

    public ListenerRegistration listen(ParentsListener listener) {
        return firestore.collection("parents").addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                listener.onError(error);
            } else if (snapshot != null) {
                listener.onParentsChanged(mapParents(snapshot));
            }
        });
    }

    public void get(String id, ParentCallback callback) {
        firestore.collection("parents").document(id).get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        callback.onError(new IllegalStateException("Parent record was not found."));
                    } else {
                        callback.onSuccess(ParentRecord.fromDocument(document));
                    }
                })
                .addOnFailureListener(callback::onError);
    }

    public void save(ParentRecord parent, SaveCallback callback) {
        DocumentReference parentReference = firestore.collection("parents").document(parent.id);
        Set<String> selectedChildIds = new LinkedHashSet<>(parent.childIds);
        firestore.runTransaction(transaction -> {
            DocumentSnapshot parentSnapshot = transaction.get(parentReference);
            Set<String> previousChildIds = parentSnapshot.exists()
                    ? stringSet(parentSnapshot.get("childIds"))
                    : new LinkedHashSet<>();
            Set<String> affectedChildIds = new LinkedHashSet<>(previousChildIds);
            affectedChildIds.addAll(selectedChildIds);

            Map<String, DocumentSnapshot> children = new HashMap<>();
            for (String childId : affectedChildIds) {
                DocumentReference childReference =
                        firestore.collection("children").document(childId);
                DocumentSnapshot childSnapshot = transaction.get(childReference);
                if (!childSnapshot.exists() && selectedChildIds.contains(childId)) {
                    return SaveResult.LINKED_CHILD_MISSING;
                }
                children.put(childId, childSnapshot);
            }

            for (String childId : selectedChildIds) {
                DocumentSnapshot childSnapshot = children.get(childId);
                String existingParentId = stringValue(childSnapshot, "parentId");
                if (!existingParentId.isEmpty() && !existingParentId.equals(parent.id)) {
                    return SaveResult.CHILD_LINK_CONFLICT;
                }
            }

            Map<String, Object> parentValues = new HashMap<>(parent.toMap());
            parentValues.put("updatedAt", FieldValue.serverTimestamp());
            if (!parentSnapshot.exists()) {
                parentValues.put("createdAt", FieldValue.serverTimestamp());
            }
            transaction.set(parentReference, parentValues, SetOptions.merge());

            for (String childId : affectedChildIds) {
                DocumentReference childReference =
                        firestore.collection("children").document(childId);
                DocumentSnapshot childSnapshot = children.get(childId);
                Map<String, Object> childValues = new HashMap<>();
                if (selectedChildIds.contains(childId)) {
                    childValues.put("parentId", parent.id);
                    childValues.put("parentName", parent.name);
                    childValues.put("parentEmail", parent.email);
                    childValues.put("parentPhone", parent.phone);
                } else if (childSnapshot != null
                        && parent.id.equals(stringValue(childSnapshot, "parentId"))) {
                    childValues.put("parentId", FieldValue.delete());
                    childValues.put("parentName", FieldValue.delete());
                    childValues.put("parentEmail", FieldValue.delete());
                    childValues.put("parentPhone", FieldValue.delete());
                }
                if (!childValues.isEmpty()) {
                    transaction.set(childReference, childValues, SetOptions.merge());
                }
            }
            return SaveResult.SAVED;
        }).addOnSuccessListener(result -> {
            if (result == SaveResult.CHILD_LINK_CONFLICT) {
                callback.onLinkConflict();
            } else if (result == SaveResult.LINKED_CHILD_MISSING) {
                callback.onLinkedChildMissing();
            } else {
                parent.isNew = false;
                callback.onSuccess();
            }
        }).addOnFailureListener(callback::onError);
    }

    private List<ParentRecord> mapParents(QuerySnapshot snapshot) {
        List<ParentRecord> parents = new ArrayList<>();
        for (DocumentSnapshot document : snapshot.getDocuments()) {
            parents.add(ParentRecord.fromDocument(document));
        }
        parents.sort(Comparator.comparing(parent ->
                parent.name.toLowerCase(java.util.Locale.ROOT)));
        return parents;
    }

    private Set<String> stringSet(Object value) {
        Set<String> ids = new LinkedHashSet<>();
        if (value instanceof List<?>) {
            for (Object item : (List<?>) value) {
                if (item instanceof String) {
                    ids.add((String) item);
                }
            }
        }
        return ids;
    }

    private String stringValue(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value instanceof String ? (String) value : "";
    }

    public interface ParentsListener {
        void onParentsChanged(List<ParentRecord> parents);

        void onError(Exception error);
    }

    public interface ParentCallback {
        void onSuccess(ParentRecord parent);

        void onError(Exception error);
    }

    public interface SaveCallback {
        void onSuccess();

        void onLinkConflict();

        void onLinkedChildMissing();

        void onError(Exception error);
    }

    private enum SaveResult {
        SAVED,
        CHILD_LINK_CONFLICT,
        LINKED_CHILD_MISSING
    }
}
