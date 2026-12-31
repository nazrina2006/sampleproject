package com.daycaretrack.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ChildDetailsActivity extends AppCompatActivity {
    public static final String EXTRA_CHILD_ID = "com.daycaretrack.app.CHILD_ID";

    private FirebaseChildRepository repository;
    private ActivityResultLauncher<Intent> editLauncher;
    private ChildRecord record;
    private TextView status;
    private MaterialButton editButton;
    private MaterialButton deleteButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_child_details);
        status = findViewById(R.id.child_details_status);
        editButton = findViewById(R.id.edit_child_button);
        deleteButton = findViewById(R.id.delete_child_button);
        setActionsEnabled(false);
        editLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        loadRecord();
                        setResult(RESULT_OK);
                    }
                });
        editButton.setOnClickListener(view -> openEditor());
        deleteButton.setOnClickListener(view -> confirmDelete());

        if (FirebaseAuthHelper.getConfiguredAuth(this) == null) {
            showStatus(R.string.child_firebase_setup_required);
            setActionsEnabled(false);
            return;
        }
        repository = new FirebaseChildRepository();
        loadRecord();
    }

    private void loadRecord() {
        String childId = getIntent().getStringExtra(EXTRA_CHILD_ID);
        if (childId == null || childId.isEmpty()) {
            showStatus(R.string.child_load_error);
            setActionsEnabled(false);
            return;
        }
        setActionsEnabled(false);
        repository.get(childId, new FirebaseChildRepository.RecordCallback() {
            @Override
            public void onSuccess(ChildRecord loadedRecord) {
                record = loadedRecord;
                renderRecord();
                setActionsEnabled(true);
                status.setVisibility(View.GONE);
            }

            @Override
            public void onError(Exception error) {
                showStatus(R.string.child_load_error);
                setActionsEnabled(false);
            }
        });
    }

    private void renderRecord() {
        ((TextView) findViewById(R.id.child_details_heading)).setText(record.name);
        ((TextView) findViewById(R.id.child_details_name)).setText(record.name);
        String age = record.ageYears == null
                ? getString(R.string.child_age_not_provided)
                : getString(R.string.child_age_years, record.ageYears);
        String daycare = displayValue(record.assignedDaycare);
        ((TextView) findViewById(R.id.child_details_age_daycare))
                .setText(getString(R.string.child_details_summary, age, daycare));
        ((TextView) findViewById(R.id.child_details_parent))
                .setText(getString(R.string.parent_name_value, displayValue(record.parentName)));
        ((TextView) findViewById(R.id.child_details_parent_email))
                .setText(getString(R.string.parent_email_value, displayValue(record.parentEmail)));
        ((TextView) findViewById(R.id.child_details_parent_phone))
                .setText(getString(R.string.parent_phone_value, displayValue(record.parentPhone)));
        ((TextView) findViewById(R.id.child_details_emergency_name))
                .setText(getString(R.string.emergency_contact_name_value,
                        displayValue(record.emergencyContactName)));
        ((TextView) findViewById(R.id.child_details_emergency_phone))
                .setText(getString(R.string.emergency_contact_phone_value,
                        displayValue(record.emergencyContactPhone)));
        ((TextView) findViewById(R.id.child_details_emergency_relationship))
                .setText(getString(R.string.emergency_relationship_value,
                        displayValue(record.emergencyContactRelationship)));
        ((TextView) findViewById(R.id.child_details_daycare))
                .setText(getString(R.string.assigned_daycare_value, daycare));
        ImageView photo = findViewById(R.id.child_details_photo);
        if (!record.photoUrl.isEmpty()) {
            Glide.with(this).load(record.photoUrl).circleCrop().into(photo);
        } else {
            photo.setImageResource(R.drawable.ic_child);
        }
    }

    private String displayValue(String value) {
        return value.isEmpty() ? getString(R.string.not_provided) : value;
    }

    private void openEditor() {
        Intent intent = new Intent(this, ChildEditorActivity.class);
        intent.putExtra(EXTRA_CHILD_ID, record.id);
        editLauncher.launch(intent);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.remove_child_confirmation_title)
                .setMessage(getString(R.string.remove_child_confirmation_message, record.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.remove_child, (dialog, which) -> deleteRecord())
                .show();
    }

    private void deleteRecord() {
        setActionsEnabled(false);
        repository.delete(record, new FirebaseChildRepository.DeleteCallback() {
            @Override
            public void onSuccess(boolean photoCleanupFailed) {
                Toast.makeText(
                        ChildDetailsActivity.this,
                        photoCleanupFailed
                                ? R.string.child_removed_photo_cleanup_warning
                                : R.string.child_removed,
                        Toast.LENGTH_LONG).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(Exception error) {
                showStatus(R.string.child_delete_error);
                setActionsEnabled(true);
            }
        });
    }

    private void setActionsEnabled(boolean enabled) {
        editButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
    }

    private void showStatus(int message) {
        status.setText(message);
        status.setVisibility(View.VISIBLE);
    }
}
