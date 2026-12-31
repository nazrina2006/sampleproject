package com.daycaretrack.app;

import android.net.Uri;
import android.text.TextUtils;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class FirebaseChildRepository {
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();
    private final FirebaseStorage storage = FirebaseStorage.getInstance();

    public String newDocumentId() {
        return firestore.collection("children").document().getId();
    }

    public ListenerRegistration listen(ChildrenListener listener) {
        return firestore.collection("children").addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                listener.onError(error);
            } else if (snapshot != null) {
                listener.onChildrenChanged(mapChildren(snapshot));
            }
        });
    }

    public void get(String id, RecordCallback callback) {
        firestore.collection("children").document(id).get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        callback.onError(new IllegalStateException("Child record was not found."));
                    } else {
                        callback.onSuccess(ChildRecord.fromDocument(document));
                    }
                })
                .addOnFailureListener(callback::onError);
    }

    public void save(ChildRecord record, Uri selectedPhoto, SaveCallback callback) {
        if (selectedPhoto == null) {
            saveDocument(record, callback);
            return;
        }

        String previousPhotoPath = record.photoPath;
        String previousPhotoUrl = record.photoUrl;
        String path = "children/" + record.id + "/profile-" + UUID.randomUUID();
        StorageReference photo = storage.getReference().child(path);
        photo.putFile(selectedPhoto)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception error = task.getException();
                        if (error != null) {
                            throw error;
                        }
                        throw new IllegalStateException("Photo upload failed.");
                    }
                    return photo.getDownloadUrl();
                })
                .addOnSuccessListener(downloadUrl -> {
                    record.photoPath = path;
                    record.photoUrl = downloadUrl.toString();
                    saveDocument(record, previousPhotoPath, callback, () -> {
                        record.photoPath = previousPhotoPath;
                        record.photoUrl = previousPhotoUrl;
                    });
                })
                .addOnFailureListener(callback::onError);
    }

    public void delete(ChildRecord record, DeleteCallback callback) {
        DocumentReference childReference = firestore.collection("children").document(record.id);
        firestore.runTransaction(transaction -> {
            DocumentSnapshot currentChild = transaction.get(childReference);
            if (!currentChild.exists()) {
                return null;
            }
            String currentParentId = stringValue(currentChild, "parentId");
            String photoPath = stringValue(currentChild, "photoPath");
            DocumentReference parentReference = null;
            DocumentSnapshot parentSnapshot = null;
            if (!TextUtils.isEmpty(currentParentId)) {
                parentReference = firestore.collection("parents").document(currentParentId);
                parentSnapshot = transaction.get(parentReference);
            }
            transaction.delete(childReference);
            if (parentSnapshot != null && parentSnapshot.exists()) {
                Map<String, Object> parentValues = new HashMap<>();
                parentValues.put("childIds", FieldValue.arrayRemove(record.id));
                parentValues.put("updatedAt", FieldValue.serverTimestamp());
                transaction.set(parentReference, parentValues, SetOptions.merge());
            }
            return photoPath;
        }).addOnSuccessListener(photoPath -> {
            if (photoPath == null) {
                callback.onError(new IllegalStateException("Child record was not found."));
                return;
            }
            removePhoto(photoPath, callback);
        }).addOnFailureListener(callback::onError);
    }

    private void removePhoto(String photoPath, DeleteCallback callback) {
        if (TextUtils.isEmpty(photoPath)) {
            callback.onSuccess(false);
            return;
        }
        storage.getReference().child(photoPath).delete()
                .addOnCompleteListener(task ->
                        callback.onSuccess(!task.isSuccessful()));
    }

    private String stringValue(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value instanceof String ? (String) value : "";
    }

    private void saveDocument(ChildRecord record, SaveCallback callback) {
        saveDocument(record, record.photoPath, callback, () -> { });
    }

    private void saveDocument(
            ChildRecord record,
            String previousPhotoPath,
            SaveCallback callback,
            Runnable onFailure) {
        Map<String, Object> values = new HashMap<>(record.toMap());
        values.put("updatedAt", FieldValue.serverTimestamp());
        if (record.isNew) {
            values.put("createdAt", FieldValue.serverTimestamp());
        }
        firestore.collection("children").document(record.id)
                .set(values, SetOptions.merge())
                .addOnSuccessListener(ignored -> {
                    record.isNew = false;
                    if (TextUtils.isEmpty(previousPhotoPath)
                            || previousPhotoPath.equals(record.photoPath)) {
                        callback.onSuccess(false);
                        return;
                    }
                    storage.getReference().child(previousPhotoPath).delete()
                            .addOnCompleteListener(task ->
                                    callback.onSuccess(!task.isSuccessful()));
                })
                .addOnFailureListener(error -> {
                    String failedPhotoPath = record.photoPath;
                    onFailure.run();
                    if (!TextUtils.isEmpty(failedPhotoPath)
                            && !failedPhotoPath.equals(previousPhotoPath)) {
                        storage.getReference().child(failedPhotoPath).delete()
                                .addOnCompleteListener(task -> callback.onError(error));
                    } else {
                        callback.onError(error);
                    }
                });
    }

    private List<ChildRecord> mapChildren(QuerySnapshot snapshot) {
        List<ChildRecord> records = new ArrayList<>();
        for (DocumentSnapshot document : snapshot.getDocuments()) {
            records.add(ChildRecord.fromDocument(document));
        }
        records.sort(Comparator.comparing(record -> record.name.toLowerCase(java.util.Locale.ROOT)));
        return records;
    }

    public interface ChildrenListener {
        void onChildrenChanged(List<ChildRecord> records);

        void onError(Exception error);
    }

    public interface RecordCallback {
        void onSuccess(ChildRecord record);

        void onError(Exception error);
    }

    public interface SaveCallback {
        void onSuccess(boolean photoCleanupFailed);

        void onError(Exception error);
    }

    public interface DeleteCallback {
        void onSuccess(boolean photoCleanupFailed);

        void onError(Exception error);
    }
}
