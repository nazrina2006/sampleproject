package com.daycaretrack.app;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ParentEditorActivity extends AppCompatActivity {
    public static final String EXTRA_PARENT_ID = "com.daycaretrack.app.PARENT_ID";

    private final Set<String> selectedChildIds = new LinkedHashSet<>();
    private final List<ChildRecord> childRecords = new ArrayList<>();
    private FirebaseParentRepository parentRepository;
    private FirebaseChildRepository childRepository;
    private ListenerRegistration childRegistration;
    private ParentRecord parent;
    private TextInputLayout nameLayout;
    private TextInputLayout emailLayout;
    private TextInputLayout phoneLayout;
    private TextInputEditText nameInput;
    private TextInputEditText emailInput;
    private TextInputEditText phoneInput;
    private LinearLayout childChoices;
    private TextView status;
    private MaterialButton saveButton;
    private boolean parentLoaded;
    private boolean childrenLoaded;
    private boolean childrenLoadError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_parent_editor);
        bindViews();

        String parentId = getIntent().getStringExtra(EXTRA_PARENT_ID);
        boolean editing = parentId != null;
        ((TextView) findViewById(R.id.parent_editor_title))
                .setText(editing ? R.string.manage_parent_title : R.string.register_parent_title);
        saveButton.setOnClickListener(view -> saveParent());

        if (FirebaseAuthHelper.getConfiguredAuth(this) == null) {
            showStatus(R.string.parents_setup_required);
            saveButton.setEnabled(false);
            return;
        }

        parentRepository = new FirebaseParentRepository();
        childRepository = new FirebaseChildRepository();
        if (editing) {
            loadParent(parentId);
        } else {
            parent = new ParentRecord();
            parent.id = parentRepository.newDocumentId();
            parentLoaded = true;
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        startChildrenListener();
    }

    @Override
    protected void onStop() {
        if (childRegistration != null) {
            childRegistration.remove();
            childRegistration = null;
        }
        super.onStop();
    }

    private void bindViews() {
        nameLayout = findViewById(R.id.parent_editor_name_layout);
        emailLayout = findViewById(R.id.parent_editor_email_layout);
        phoneLayout = findViewById(R.id.parent_editor_phone_layout);
        nameInput = findViewById(R.id.parent_editor_name);
        emailInput = findViewById(R.id.parent_editor_email);
        phoneInput = findViewById(R.id.parent_editor_phone);
        childChoices = findViewById(R.id.parent_children_choices);
        status = findViewById(R.id.parent_editor_status);
        saveButton = findViewById(R.id.save_parent_button);
    }

    private void loadParent(String parentId) {
        setBusy(true);
        parentRepository.get(parentId, new FirebaseParentRepository.ParentCallback() {
            @Override
            public void onSuccess(ParentRecord loadedParent) {
                parent = loadedParent;
                selectedChildIds.addAll(loadedParent.childIds);
                nameInput.setText(parent.name);
                emailInput.setText(parent.email);
                phoneInput.setText(parent.phone);
                parentLoaded = true;
                renderChildChoices();
                setBusy(false);
            }

            @Override
            public void onError(Exception error) {
                showStatus(R.string.parent_load_error);
                setBusy(false);
                saveButton.setEnabled(false);
            }
        });
    }

    private void startChildrenListener() {
        if (childRepository == null || childRegistration != null) {
            return;
        }
        childRegistration = childRepository.listen(new FirebaseChildRepository.ChildrenListener() {
            @Override
            public void onChildrenChanged(List<ChildRecord> records) {
                childRecords.clear();
                childRecords.addAll(records);
                childrenLoaded = true;
                childrenLoadError = false;
                renderChildChoices();
            }

            @Override
            public void onError(Exception error) {
                childRecords.clear();
                childrenLoadError = true;
                childrenLoaded = true;
                showStatus(R.string.parent_children_load_error);
                renderChildChoices();
            }
        });
    }

    private void renderChildChoices() {
        childChoices.removeAllViews();
        if (!childrenLoaded) {
            showStatus(R.string.parent_children_loading);
            return;
        }
        if (childrenLoadError) {
            return;
        }
        if (childRecords.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.parent_no_children_available);
            empty.setTextColor(getColor(R.color.muted));
            empty.setTextSize(13);
            empty.setPadding(0, dp(12), 0, dp(12));
            childChoices.addView(empty);
            return;
        }

        String parentId = parent == null ? "" : parent.id;
        for (ChildRecord child : childRecords) {
            if (!parentId.isEmpty() && parentId.equals(child.parentId)) {
                selectedChildIds.add(child.id);
            }
            boolean linkedElsewhere = !child.parentId.isEmpty()
                    && !child.parentId.equals(parentId);
            if (linkedElsewhere) {
                selectedChildIds.remove(child.id);
            }

            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(8);
            card.setLayoutParams(cardParams);
            card.setCardBackgroundColor(getColor(R.color.card));
            card.setRadius(dp(14));
            card.setCardElevation(0);
            card.setStrokeColor(getColor(R.color.divider));
            card.setStrokeWidth(dp(1));

            LinearLayout content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(dp(12), dp(10), dp(12), dp(10));

            MaterialCheckBox checkBox = new MaterialCheckBox(this);
            checkBox.setText(child.name.isEmpty()
                    ? getString(R.string.child_name_placeholder)
                    : child.name);
            checkBox.setTextColor(getColor(R.color.ink));
            checkBox.setTextSize(14);
            checkBox.setChecked(selectedChildIds.contains(child.id));
            checkBox.setEnabled(!linkedElsewhere);
            checkBox.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    selectedChildIds.add(child.id);
                } else {
                    selectedChildIds.remove(child.id);
                }
            });
            content.addView(checkBox);

            String age = child.ageYears == null
                    ? getString(R.string.child_age_not_provided)
                    : getString(R.string.child_age_years, child.ageYears);
            TextView detail = new TextView(this);
            detail.setText(linkedElsewhere
                    ? getString(R.string.child_linked_to_another_parent)
                    : getString(R.string.parent_child_summary, age,
                            child.assignedDaycare.isEmpty()
                                    ? getString(R.string.not_provided)
                                    : child.assignedDaycare));
            detail.setTextColor(getColor(linkedElsewhere ? R.color.warm : R.color.muted));
            detail.setTextSize(12);
            detail.setPadding(dp(38), 0, 0, 0);
            content.addView(detail);
            card.addView(content);
            childChoices.addView(card);
        }
        if (!childrenLoadError) {
            status.setVisibility(View.GONE);
        }
    }

    private void saveParent() {
        nameLayout.setError(null);
        emailLayout.setError(null);
        phoneLayout.setError(null);
        status.setVisibility(View.GONE);
        if (!parentLoaded) {
            showStatus(R.string.parent_load_error);
            return;
        }
        if (!childrenLoaded || childrenLoadError) {
            showStatus(R.string.parent_children_load_error);
            return;
        }

        String name = valueOf(nameInput);
        String email = valueOf(emailInput);
        String phone = valueOf(phoneInput);
        boolean valid = true;
        if (name.isEmpty()) {
            nameLayout.setError(getString(R.string.parent_name_required));
            valid = false;
        }
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.email_invalid));
            valid = false;
        }
        if (phone.isEmpty()) {
            phoneLayout.setError(getString(R.string.contact_phone_required));
            valid = false;
        }
        if (!valid) {
            return;
        }

        parent.name = name;
        parent.email = email;
        parent.phone = phone;
        parent.childIds = new ArrayList<>(selectedChildIds);
        setBusy(true);
        parentRepository.save(parent, new FirebaseParentRepository.SaveCallback() {
            @Override
            public void onSuccess() {
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onLinkConflict() {
                showStatus(R.string.parent_child_link_conflict);
                setBusy(false);
            }

            @Override
            public void onLinkedChildMissing() {
                showStatus(R.string.parent_linked_child_missing);
                setBusy(false);
            }

            @Override
            public void onError(Exception error) {
                showStatus(R.string.parent_save_error);
                setBusy(false);
            }
        });
    }

    private String valueOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private void setBusy(boolean busy) {
        saveButton.setEnabled(!busy);
        saveButton.setText(busy ? R.string.saving_parent : R.string.save_parent);
    }

    private void showStatus(int message) {
        status.setText(message);
        status.setVisibility(View.VISIBLE);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
