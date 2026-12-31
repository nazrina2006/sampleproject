package com.daycaretrack.app;

public final class DashboardMetrics {
    public final long totalChildren;
    public final long registeredParents;
    public final long daycareStaff;
    public final long todayDropOffs;
    public final long todayPickUps;
    public final long currentlyPresent;

    public DashboardMetrics(
            long totalChildren,
            long registeredParents,
            long daycareStaff,
            long todayDropOffs,
            long todayPickUps,
            long currentlyPresent) {
        this.totalChildren = totalChildren;
        this.registeredParents = registeredParents;
        this.daycareStaff = daycareStaff;
        this.todayDropOffs = todayDropOffs;
        this.todayPickUps = todayPickUps;
        this.currentlyPresent = currentlyPresent;
    }

    public static DashboardMetrics loading() {
        return new DashboardMetrics(-1, -1, -1, -1, -1, -1);
    }
}
