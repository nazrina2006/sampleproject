package com.daycaretrack.app;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.List;

public final class FirebaseDashboardRepository {
    private static final int CHILDREN_SOURCE = 0;
    private static final int PARENTS_SOURCE = 1;
    private static final int STAFF_SOURCE = 2;
    private static final int ATTENDANCE_SOURCE = 3;

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();
    private final List<ListenerRegistration> registrations = new ArrayList<>();
    private final boolean[] loaded = new boolean[4];
    private final boolean[] failed = new boolean[4];

    private DashboardListener listener;
    private long totalChildren = -1;
    private long registeredParents = -1;
    private long daycareStaff = -1;
    private long todayDropOffs = -1;
    private long todayPickUps = -1;
    private long currentlyPresent = -1;

    public void start(String dateKey, DashboardListener listener) {
        this.listener = listener;
        listenToCollection("children", CHILDREN_SOURCE, snapshot -> totalChildren = snapshot.size());
        listenToCollection("parents", PARENTS_SOURCE, snapshot -> registeredParents = snapshot.size());
        listenToCollection("staff", STAFF_SOURCE, snapshot -> daycareStaff = snapshot.size());
        registrations.add(firestore.collection("attendance")
                .whereEqualTo("date", dateKey)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        reportError(ATTENDANCE_SOURCE, error);
                    } else if (snapshot != null) {
                        updateAttendanceMetrics(snapshot);
                        markLoaded(ATTENDANCE_SOURCE);
                    }
                }));
    }

    public void stop() {
        for (ListenerRegistration registration : registrations) {
            registration.remove();
        }
        registrations.clear();
        listener = null;
    }

    private void listenToCollection(String path, int source, SnapshotHandler handler) {
        registrations.add(firestore.collection(path).addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                reportError(source, error);
            } else if (snapshot != null) {
                handler.onSnapshot(snapshot);
                markLoaded(source);
            }
        }));
    }

    private void updateAttendanceMetrics(QuerySnapshot snapshot) {
        long dropOffs = 0;
        long pickUps = 0;
        long present = 0;

        for (DocumentSnapshot document : snapshot.getDocuments()) {
            boolean hasDropOff = document.get("dropOffAt") instanceof Timestamp;
            boolean hasPickUp = document.get("pickUpAt") instanceof Timestamp;
            if (hasDropOff) {
                dropOffs++;
            }
            if (hasPickUp) {
                pickUps++;
            }
            if (hasDropOff && !hasPickUp) {
                present++;
            }
        }

        todayDropOffs = dropOffs;
        todayPickUps = pickUps;
        currentlyPresent = present;
    }

    private void reportError(int source, Exception error) {
        failed[source] = true;
        if (listener != null) {
            listener.onError(error);
            publish();
        }
    }

    private void markLoaded(int source) {
        loaded[source] = true;
        failed[source] = false;
        publish();
    }

    private void publish() {
        if (listener != null) {
            listener.onMetricsUpdated(
                    new DashboardMetrics(
                            totalChildren,
                            registeredParents,
                            daycareStaff,
                            todayDropOffs,
                            todayPickUps,
                            currentlyPresent),
                    allSourcesLoaded(),
                    hasErrors());
        }
    }

    private boolean allSourcesLoaded() {
        for (boolean sourceLoaded : loaded) {
            if (!sourceLoaded) {
                return false;
            }
        }
        return true;
    }

    private boolean hasErrors() {
        for (boolean sourceFailed : failed) {
            if (sourceFailed) {
                return true;
            }
        }
        return false;
    }

    public interface DashboardListener {
        void onMetricsUpdated(DashboardMetrics metrics, boolean initialLoadComplete, boolean hasErrors);

        void onError(Exception error);
    }

    private interface SnapshotHandler {
        void onSnapshot(QuerySnapshot snapshot);
    }
}
