package com.daycaretrack.app;

import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final int ACTION_ATTENDANCE = 0;
    private static final int ACTION_DETAILS = 1;

    private final ArrayList<Child> children = new ArrayList<>();
    private final ArrayList<ChildRecord> childRecords = new ArrayList<>();
    private final ArrayList<ParentRecord> parentRecords = new ArrayList<>();
    private final ArrayList<UpdateItem> updates = new ArrayList<>();
    private final int[] avatarBackgrounds = {
            R.color.primary_container, R.color.warm_container, R.color.lavender, R.color.sky, R.color.rose
    };
    private final int[] avatarColors = {
            R.color.primary, R.color.warm, R.color.lavender_ink, R.color.sky_ink, R.color.rose_ink
    };

    private FrameLayout screenContainer;
    private BottomNavigationView bottomNavigation;
    private FirebaseDashboardRepository dashboardRepository;
    private FirebaseChildRepository childRepository;
    private ListenerRegistration childRegistration;
    private FirebaseParentRepository parentRepository;
    private ListenerRegistration parentRegistration;
    private DashboardMetrics dashboardMetrics = DashboardMetrics.loading();
    private String dashboardStatus;
    private boolean dashboardHasError;
    private String childrenStatus;
    private boolean childrenHasError;
    private String childSearchQuery = "";
    private String parentStatus;
    private boolean parentsHaveError;
    private String parentSearchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        applySystemBarInsets();

        seedDemoData();
        screenContainer = findViewById(R.id.screen_container);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        bottomNavigation.setOnItemSelectedListener(item -> {
            showScreen(item.getItemId());
            return true;
        });
        bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
    }

    @Override
    protected void onStart() {
        super.onStart();
        startDashboardUpdates();
        if (bottomNavigation != null
                && bottomNavigation.getSelectedItemId() == R.id.nav_children) {
            startChildrenUpdates();
        } else if (bottomNavigation != null
                && bottomNavigation.getSelectedItemId() == R.id.nav_parents) {
            startParentUpdates();
        }
    }

    @Override
    protected void onStop() {
        if (dashboardRepository != null) {
            dashboardRepository.stop();
            dashboardRepository = null;
        }
        stopChildrenUpdates();
        stopParentUpdates();
        super.onStop();
    }

    private void applySystemBarInsets() {
        View root = findViewById(R.id.app_root);
        int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isLight = nightMode != Configuration.UI_MODE_NIGHT_YES;
        Window window = getWindow();
        WindowCompat.getInsetsController(window, root).setAppearanceLightStatusBars(isLight);
        WindowCompat.getInsetsController(window, root).setAppearanceLightNavigationBars(isLight);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(view.getPaddingLeft(), bars.top, view.getPaddingRight(), bars.bottom);
            return windowInsets;
        });
    }

    private void seedDemoData() {
        children.add(new Child("Mia Carter", "Age 4 · Bluebird room", true, 0));
        children.add(new Child("Noah Williams", "Age 3 · Bluebird room", false, 1));
        children.add(new Child("Ava Johnson", "Age 5 · Sunflower room", true, 2));
        children.add(new Child("Leo Martinez", "Age 4 · Sunflower room", false, 3));

        updates.add(new UpdateItem(
                getString(R.string.demo_update_1_title),
                getString(R.string.demo_update_1_body),
                getString(R.string.demo_update_1_time),
                R.drawable.ic_moments,
                R.color.lavender,
                R.color.lavender_ink));
        updates.add(new UpdateItem(
                getString(R.string.demo_update_2_title),
                getString(R.string.demo_update_2_body),
                getString(R.string.demo_update_2_time),
                R.drawable.ic_book,
                R.color.sky,
                R.color.sky_ink));
        updates.add(new UpdateItem(
                getString(R.string.demo_update_3_title),
                getString(R.string.demo_update_3_body),
                getString(R.string.demo_update_3_time),
                R.drawable.ic_check_circle,
                R.color.warm_container,
                R.color.warm));
    }

    private void showScreen(int itemId) {
        stopChildrenUpdates();
        stopParentUpdates();
        int layoutId;
        if (itemId == R.id.nav_children) {
            layoutId = R.layout.screen_children;
        } else if (itemId == R.id.nav_parents) {
            layoutId = R.layout.screen_parents;
        } else if (itemId == R.id.nav_attendance) {
            layoutId = R.layout.screen_attendance;
        } else if (itemId == R.id.nav_updates) {
            layoutId = R.layout.screen_updates;
        } else {
            layoutId = R.layout.screen_home;
        }

        screenContainer.removeAllViews();
        LayoutInflater.from(this).inflate(layoutId, screenContainer, true);

        if (layoutId == R.layout.screen_home) {
            bindHomeScreen();
        } else if (layoutId == R.layout.screen_children) {
            bindChildrenScreen();
        } else if (layoutId == R.layout.screen_parents) {
            bindParentsScreen();
        } else if (layoutId == R.layout.screen_attendance) {
            bindAttendanceScreen();
        } else {
            bindUpdatesScreen();
        }
    }

    private void bindHomeScreen() {
        TextView date = findViewById(R.id.home_date);
        date.setText(formatDate("EEEE, MMMM d"));
        renderDashboard();
    }

    private void startDashboardUpdates() {
        if (dashboardRepository != null) {
            return;
        }
        if (FirebaseAuthHelper.getConfiguredAuth(this) == null) {
            dashboardStatus = getString(R.string.dashboard_setup_required);
            dashboardHasError = true;
            renderDashboard();
            return;
        }

        dashboardStatus = getString(R.string.dashboard_loading);
        dashboardHasError = false;
        renderDashboard();
        dashboardRepository = new FirebaseDashboardRepository();
        dashboardRepository.start(todayKey(), new FirebaseDashboardRepository.DashboardListener() {
            @Override
            public void onMetricsUpdated(
                    DashboardMetrics metrics,
                    boolean initialLoadComplete,
                    boolean hasErrors) {
                dashboardMetrics = metrics;
                if (!hasErrors) {
                    dashboardHasError = false;
                    dashboardStatus = getString(initialLoadComplete
                            ? R.string.dashboard_live
                            : R.string.dashboard_loading);
                }
                renderDashboard();
            }

            @Override
            public void onError(Exception error) {
                dashboardHasError = true;
                if (error instanceof FirebaseFirestoreException
                        && ((FirebaseFirestoreException) error).getCode()
                        == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    dashboardStatus = getString(R.string.dashboard_permission_denied);
                } else {
                    dashboardStatus = getString(R.string.dashboard_load_error);
                }
                renderDashboard();
            }
        });
    }

    private void renderDashboard() {
        bindMetricCard(
                R.id.metric_children_card,
                dashboardMetrics.totalChildren,
                R.string.metric_total_children,
                R.drawable.ic_child,
                R.color.sky,
                R.color.sky_ink);
        bindMetricCard(
                R.id.metric_parents_card,
                dashboardMetrics.registeredParents,
                R.string.metric_registered_parents,
                R.drawable.ic_family,
                R.color.lavender,
                R.color.lavender_ink);
        bindMetricCard(
                R.id.metric_staff_card,
                dashboardMetrics.daycareStaff,
                R.string.metric_daycare_staff,
                R.drawable.ic_staff,
                R.color.primary_container,
                R.color.primary);
        bindMetricCard(
                R.id.metric_dropoffs_card,
                dashboardMetrics.todayDropOffs,
                R.string.metric_today_dropoffs,
                R.drawable.ic_dropoff,
                R.color.warm_container,
                R.color.warm);
        bindMetricCard(
                R.id.metric_pickups_card,
                dashboardMetrics.todayPickUps,
                R.string.metric_today_pickups,
                R.drawable.ic_pickup,
                R.color.rose,
                R.color.rose_ink);
        bindMetricCard(
                R.id.metric_present_card,
                dashboardMetrics.currentlyPresent,
                R.string.metric_currently_present,
                R.drawable.ic_check_circle,
                R.color.primary_container,
                R.color.primary);

        TextView status = findViewById(R.id.dashboard_data_status);
        if (status != null) {
            if (dashboardStatus == null) {
                dashboardStatus = getString(R.string.dashboard_loading);
            }
            status.setText(dashboardStatus);
            status.setTextColor(getColor(dashboardHasError ? R.color.rose_ink : R.color.muted));
        }
    }

    private void bindMetricCard(
            int cardId,
            long value,
            int labelId,
            int iconId,
            int backgroundColor,
            int iconColor) {
        View cardView = findViewById(cardId);
        if (!(cardView instanceof MaterialCardView)) {
            return;
        }

        MaterialCardView card = (MaterialCardView) cardView;
        card.setCardBackgroundColor(getColor(backgroundColor));
        TextView valueView = card.findViewById(R.id.metric_value);
        TextView labelView = card.findViewById(R.id.metric_label);
        ImageView iconView = card.findViewById(R.id.metric_icon);
        if (value < 0) {
            valueView.setText(R.string.metric_loading);
        } else {
            valueView.setText(String.valueOf(value));
        }
        labelView.setText(labelId);
        iconView.setImageResource(iconId);
        iconView.setImageTintList(ColorStateList.valueOf(getColor(iconColor)));
    }

    private String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private void bindChildrenScreen() {
        TextInputEditText search = findViewById(R.id.children_search);
        childSearchQuery = "";
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                childSearchQuery = value.toString();
                renderChildren(childSearchQuery);
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });
        findViewById(R.id.add_child_button).setOnClickListener(view ->
                startActivity(new Intent(this, ChildEditorActivity.class)));
        renderChildren(childSearchQuery);
        startChildrenUpdates();
    }

    private void renderChildren(String query) {
        LinearLayout list = findViewById(R.id.children_list);
        TextView count = findViewById(R.id.children_count);
        TextView empty = findViewById(R.id.children_empty);
        if (list == null || count == null || empty == null) {
            return;
        }
        list.removeAllViews();

        int matches = 0;
        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        for (ChildRecord child : childRecords) {
            if (child.matches(normalizedQuery)) {
                addChildRecordRow(list, child);
                matches++;
            }
        }

        count.setText(getString(R.string.children_count, matches));
        empty.setVisibility(matches == 0 ? View.VISIBLE : View.GONE);
        updateChildrenStatus();
    }

    private void startChildrenUpdates() {
        if (childRegistration != null) {
            return;
        }
        if (FirebaseAuthHelper.getConfiguredAuth(this) == null) {
            childrenStatus = getString(R.string.children_setup_required);
            childrenHasError = true;
            renderChildren(childSearchQuery);
            findViewById(R.id.add_child_button).setEnabled(false);
            return;
        }

        childrenStatus = getString(R.string.children_loading);
        childrenHasError = false;
        updateChildrenStatus();
        findViewById(R.id.add_child_button).setEnabled(true);
        childRepository = new FirebaseChildRepository();
        childRegistration = childRepository.listen(new FirebaseChildRepository.ChildrenListener() {
            @Override
            public void onChildrenChanged(List<ChildRecord> records) {
                childRecords.clear();
                childRecords.addAll(records);
                childrenStatus = getString(R.string.children_live);
                childrenHasError = false;
                renderChildren(childSearchQuery);
            }

            @Override
            public void onError(Exception error) {
                childrenHasError = true;
                childRecords.clear();
                if (error instanceof FirebaseFirestoreException
                        && ((FirebaseFirestoreException) error).getCode()
                        == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    childrenStatus = getString(R.string.children_permission_denied);
                } else {
                    childrenStatus = getString(R.string.children_load_error);
                }
                renderChildren(childSearchQuery);
            }
        });
    }

    private void stopChildrenUpdates() {
        if (childRegistration != null) {
            childRegistration.remove();
            childRegistration = null;
        }
        childRepository = null;
    }

    private void updateChildrenStatus() {
        TextView status = findViewById(R.id.children_data_status);
        if (status != null) {
            status.setText(childrenStatus == null ? "" : childrenStatus);
            status.setTextColor(getColor(childrenHasError ? R.color.rose_ink : R.color.muted));
        }
    }

    private void addChildRecordRow(LinearLayout parent, ChildRecord child) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_child, parent, false);
        TextView avatar = row.findViewById(R.id.child_avatar);
        ImageView photo = row.findViewById(R.id.child_photo);
        TextView name = row.findViewById(R.id.child_name);
        TextView detail = row.findViewById(R.id.child_detail);
        TextView status = row.findViewById(R.id.child_status);
        MaterialButton action = row.findViewById(R.id.child_action);

        avatar.setText(getInitials(child.name.isEmpty()
                ? getString(R.string.child_name_placeholder)
                : child.name));
        avatar.setContentDescription(getString(R.string.avatar_description, child.name));
        int palette = Math.floorMod(child.id.hashCode(), avatarBackgrounds.length);
        avatar.setBackgroundTintList(ColorStateList.valueOf(getColor(avatarBackgrounds[palette])));
        avatar.setTextColor(getColor(avatarColors[palette]));
        if (!child.photoUrl.isEmpty()) {
            avatar.setVisibility(View.GONE);
            photo.setVisibility(View.VISIBLE);
            photo.setContentDescription(getString(R.string.avatar_description, child.name));
            Glide.with(this).load(child.photoUrl).circleCrop().into(photo);
        }

        String age = child.ageYears == null
                ? getString(R.string.child_age_not_provided)
                : getString(R.string.child_age_years, child.ageYears);
        String daycare = child.assignedDaycare.isEmpty()
                ? getString(R.string.not_provided)
                : child.assignedDaycare;
        name.setText(child.name.isEmpty()
                ? getString(R.string.child_name_placeholder)
                : child.name);
        detail.setText(getString(R.string.child_details_summary, age, daycare));
        status.setText(getString(R.string.child_parent_status,
                child.parentName.isEmpty() ? getString(R.string.not_provided) : child.parentName));
        status.setTextColor(getColor(R.color.primary));
        status.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.primary_container)));
        action.setText(R.string.child_details_action);
        View.OnClickListener openDetails = view -> {
            Intent intent = new Intent(this, ChildDetailsActivity.class);
            intent.putExtra(ChildDetailsActivity.EXTRA_CHILD_ID, child.id);
            startActivity(intent);
        };
        action.setOnClickListener(openDetails);
        row.setOnClickListener(openDetails);
        parent.addView(row);
    }

    private void bindParentsScreen() {
        TextInputEditText search = findViewById(R.id.parents_search);
        parentSearchQuery = "";
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                parentSearchQuery = value.toString();
                renderParents(parentSearchQuery);
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });
        findViewById(R.id.add_parent_button).setOnClickListener(view ->
                startActivity(new Intent(this, ParentEditorActivity.class)));
        renderParents(parentSearchQuery);
        startParentUpdates();
    }

    private void startParentUpdates() {
        if (parentRegistration != null) {
            return;
        }
        if (FirebaseAuthHelper.getConfiguredAuth(this) == null) {
            parentStatus = getString(R.string.parents_setup_required);
            parentsHaveError = true;
            renderParents(parentSearchQuery);
            findViewById(R.id.add_parent_button).setEnabled(false);
            return;
        }

        parentStatus = getString(R.string.parents_loading);
        parentsHaveError = false;
        updateParentStatus();
        findViewById(R.id.add_parent_button).setEnabled(true);
        parentRepository = new FirebaseParentRepository();
        parentRegistration = parentRepository.listen(new FirebaseParentRepository.ParentsListener() {
            @Override
            public void onParentsChanged(List<ParentRecord> records) {
                parentRecords.clear();
                parentRecords.addAll(records);
                parentStatus = getString(R.string.parents_live);
                parentsHaveError = false;
                renderParents(parentSearchQuery);
            }

            @Override
            public void onError(Exception error) {
                parentRecords.clear();
                parentsHaveError = true;
                if (error instanceof FirebaseFirestoreException
                        && ((FirebaseFirestoreException) error).getCode()
                        == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    parentStatus = getString(R.string.parents_permission_denied);
                } else {
                    parentStatus = getString(R.string.parents_load_error);
                }
                renderParents(parentSearchQuery);
            }
        });
    }

    private void stopParentUpdates() {
        if (parentRegistration != null) {
            parentRegistration.remove();
            parentRegistration = null;
        }
        parentRepository = null;
    }

    private void renderParents(String query) {
        LinearLayout list = findViewById(R.id.parents_list);
        TextView count = findViewById(R.id.parents_count);
        TextView empty = findViewById(R.id.parents_empty);
        if (list == null || count == null || empty == null) {
            return;
        }
        list.removeAllViews();
        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        int matches = 0;
        for (ParentRecord parent : parentRecords) {
            if (parent.matches(normalizedQuery)) {
                addParentRow(list, parent);
                matches++;
            }
        }
        count.setText(getString(R.string.parents_count, matches));
        empty.setVisibility(matches == 0 ? View.VISIBLE : View.GONE);
        updateParentStatus();
    }

    private void addParentRow(LinearLayout parentView, ParentRecord parent) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_parent, parentView, false);
        ((TextView) row.findViewById(R.id.parent_name)).setText(
                parent.name.isEmpty() ? getString(R.string.parent_name_placeholder) : parent.name);
        String email = parent.email.isEmpty() ? getString(R.string.not_provided) : parent.email;
        String phone = parent.phone.isEmpty() ? getString(R.string.not_provided) : parent.phone;
        ((TextView) row.findViewById(R.id.parent_contact))
                .setText(getString(R.string.parent_contact_summary, email, phone));
        ((TextView) row.findViewById(R.id.parent_children_count))
                .setText(getResources().getQuantityString(
                        R.plurals.parent_linked_children,
                        parent.childIds.size(),
                        parent.childIds.size()));
        View.OnClickListener editParent = view -> {
            Intent intent = new Intent(this, ParentEditorActivity.class);
            intent.putExtra(ParentEditorActivity.EXTRA_PARENT_ID, parent.id);
            startActivity(intent);
        };
        row.findViewById(R.id.parent_action).setOnClickListener(editParent);
        row.setOnClickListener(editParent);
        parentView.addView(row);
    }

    private void updateParentStatus() {
        TextView status = findViewById(R.id.parents_data_status);
        if (status != null) {
            status.setText(parentStatus == null ? "" : parentStatus);
            status.setTextColor(getColor(parentsHaveError ? R.color.rose_ink : R.color.muted));
        }
    }

    private void bindAttendanceScreen() {
        TextView date = findViewById(R.id.attendance_date);
        date.setText(formatDate("EEEE, MMMM d"));

        LinearLayout list = findViewById(R.id.attendance_list);
        for (Child child : children) {
            addChildRow(list, child, ACTION_ATTENDANCE);
        }
        updateAttendanceSummary();
    }

    private void bindUpdatesScreen() {
        LinearLayout list = findViewById(R.id.updates_list);
        renderUpdates(list);
        View newUpdate = findViewById(R.id.write_update_card);
        newUpdate.setOnClickListener(view -> composeUpdate());
    }

    private void renderUpdates(LinearLayout list) {
        list.removeAllViews();
        TextView empty = findViewById(R.id.updates_empty);
        empty.setVisibility(updates.isEmpty() ? View.VISIBLE : View.GONE);
        for (UpdateItem update : updates) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_update, list, false);
            TextView title = row.findViewById(R.id.update_title);
            TextView body = row.findViewById(R.id.update_body);
            TextView time = row.findViewById(R.id.update_time);
            ImageView icon = row.findViewById(R.id.update_icon);
            title.setText(update.title);
            body.setText(update.body);
            time.setText(update.time);
            icon.setImageResource(update.icon);
            icon.setBackgroundTintList(ColorStateList.valueOf(getColor(update.backgroundColor)));
            icon.setImageTintList(ColorStateList.valueOf(getColor(update.iconColor)));
            list.addView(row);
        }
    }

    private void composeUpdate() {
        showTextDialog(getString(R.string.write_update), getString(R.string.new_update_hint), body -> {
            String time = getString(R.string.today_at_time, formatDate("h:mm a"));
            updates.add(0, new UpdateItem(
                    getString(R.string.new_update_title),
                    body,
                    time,
                    R.drawable.ic_moments,
                    R.color.lavender,
                    R.color.lavender_ink));
            LinearLayout list = findViewById(R.id.updates_list);
            renderUpdates(list);
            Toast.makeText(this, R.string.posted, Toast.LENGTH_SHORT).show();
        });
    }

    private void addChildRow(LinearLayout parent, Child child, int actionMode) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_child, parent, false);
        TextView avatar = row.findViewById(R.id.child_avatar);
        TextView name = row.findViewById(R.id.child_name);
        TextView detail = row.findViewById(R.id.child_detail);
        TextView status = row.findViewById(R.id.child_status);
        MaterialButton action = row.findViewById(R.id.child_action);

        avatar.setText(getInitials(child.name));
        avatar.setContentDescription(getString(R.string.avatar_description, child.name));
        avatar.setBackgroundTintList(ColorStateList.valueOf(getColor(
                avatarBackgrounds[child.palette % avatarBackgrounds.length])));
        avatar.setTextColor(getColor(avatarColors[child.palette % avatarColors.length]));
        name.setText(child.name);
        detail.setText(child.detail);
        updateChildStatus(child, status, action);

        if (actionMode == ACTION_ATTENDANCE) {
            action.setOnClickListener(view -> {
                child.checkedIn = !child.checkedIn;
                updateChildStatus(child, status, action);
                updateVisibleAttendanceCounts();
            });
        } else {
            action.setText(R.string.child_details_action);
            action.setOnClickListener(view -> new MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.child_details_title, child.name))
                    .setMessage(getString(R.string.child_details_message, child.detail,
                            getString(child.checkedIn ? R.string.checked_in : R.string.expected)))
                    .setPositiveButton(R.string.done, null)
                    .show());
        }
        parent.addView(row);
    }

    private void updateChildStatus(Child child, TextView status, MaterialButton action) {
        status.setText(child.checkedIn ? R.string.checked_in : R.string.expected);
        int color = child.checkedIn ? R.color.status_checked_in : R.color.status_expected;
        int background = child.checkedIn ? R.color.primary_container : R.color.warm_container;
        status.setTextColor(getColor(color));
        status.setBackgroundTintList(ColorStateList.valueOf(getColor(background)));
        action.setText(child.checkedIn ? R.string.check_out : R.string.check_in);
        action.setTextColor(getColor(color));
    }

    private void updateVisibleAttendanceCounts() {
        updateAttendanceSummary();
    }

    private void updateAttendanceSummary() {
        TextView summary = findViewById(R.id.attendance_summary);
        if (summary != null) {
            summary.setText(getString(R.string.attendance_summary, checkedInCount(), expectedCount()));
        }
    }

    private int checkedInCount() {
        int count = 0;
        for (Child child : children) {
            if (child.checkedIn) {
                count++;
            }
        }
        return count;
    }

    private int expectedCount() {
        return children.size() - checkedInCount();
    }

    private void showTextDialog(String title, String hint, TextSubmitListener listener) {
        TextInputLayout inputLayout = new TextInputLayout(this);
        inputLayout.setHint(hint);
        inputLayout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        inputLayout.setBoxCornerRadii(dp(14), dp(14), dp(14), dp(14));

        TextInputEditText input = new TextInputEditText(inputLayout.getContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(1);
        input.setMaxLines(4);
        inputLayout.addView(input);

        LinearLayout container = new LinearLayout(this);
        container.setPadding(dp(24), dp(8), dp(24), 0);
        container.addView(inputLayout, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(container)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> {
            Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            save.setOnClickListener(view -> {
                Editable editable = input.getText();
                String value = editable == null ? "" : editable.toString().trim();
                if (value.isEmpty()) {
                    inputLayout.setError(getString(R.string.required_field));
                    return;
                }
                inputLayout.setError(null);
                listener.onSubmit(value);
                dialog.dismiss();
            });
        });
        dialog.show();
    }

    private String formatDate(String pattern) {
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date());
    }

    private String getInitials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.getDefault());
        }
        return (parts[0].charAt(0) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.getDefault());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private interface TextSubmitListener {
        void onSubmit(String text);
    }

    private static class Child {
        final String name;
        final String detail;
        final int palette;
        boolean checkedIn;

        Child(String name, String detail, boolean checkedIn, int palette) {
            this.name = name;
            this.detail = detail;
            this.checkedIn = checkedIn;
            this.palette = palette;
        }
    }

    private static class UpdateItem {
        final String title;
        final String body;
        final String time;
        final int icon;
        final int backgroundColor;
        final int iconColor;

        UpdateItem(String title, String body, String time, int icon, int backgroundColor, int iconColor) {
            this.title = title;
            this.body = body;
            this.time = time;
            this.icon = icon;
            this.backgroundColor = backgroundColor;
            this.iconColor = iconColor;
        }
    }
}
