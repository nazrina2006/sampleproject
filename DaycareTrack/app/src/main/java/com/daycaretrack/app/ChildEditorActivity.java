package com.daycaretrack.app;

import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ChildEditorActivity extends AppCompatActivity {
    private FirebaseChildRepository repository;
    private ActivityResultLauncher<String> photoPicker;
    private ChildRecord record;
    private Uri selectedPhoto;
    private TextView status;
    private TextView parentLinkHint;
    private ImageView photo;
    private MaterialButton saveButton;
    private MaterialButton choosePhotoButton;
    private TextInputLayout nameLayout;
    private TextInputLayout ageLayout;
    private TextInputLayout parentNameLayout;
    private TextInputLayout parentEmailLayout;
    private TextInputLayout parentPhoneLayout;
    private TextInputLayout emergencyNameLayout;
    private TextInputLayout emergencyPhoneLayout;
    private TextInputLayout emergencyRelationshipLayout;
    private TextInputLayout daycareLayout;
    private TextInputEditText nameInput;
    private TextInputEditText ageInput;
    private TextInputEditText parentNameInput;
    private TextInputEditText parentEmailInput;
    private TextInputEditText parentPhoneInput;
    private TextInputEditText emergencyNameInput;
    private TextInputEditText emergencyPhoneInput;
    private TextInputEditText emergencyRelationshipInput;
    private TextInputEditText daycareInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_child_editor);
        bindViews();

        String childId = getIntent().getStringExtra(ChildDetailsActivity.EXTRA_CHILD_ID);
        boolean editing = childId != null;
        ((TextView) findViewById(R.id.child_editor_title))
                .setText(editing ? R.string.edit_child_title : R.string.add_child_title);

        photoPicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedPhoto = uri;
                        Glide.with(this).load(uri).circleCrop().into(photo);
                        findViewById(R.id.child_photo_status)
                                .setVisibility(View.GONE);
                    }
                });
        choosePhotoButton.setOnClickListener(view -> photoPicker.launch("image/*"));
        saveButton.setOnClickListener(view -> saveRecord());

        if (FirebaseAuthHelper.getConfiguredAuth(this) == null) {
            showStatus(R.string.child_firebase_setup_required);
            saveButton.setEnabled(false);
            choosePhotoButton.setEnabled(false);
            return;
        }

        repository = new FirebaseChildRepository();
        if (editing) {
            loadRecord(childId);
        } else {
            record = new ChildRecord();
        }
    }

    private void bindViews() {
        status = findViewById(R.id.child_editor_status);
        parentLinkHint = findViewById(R.id.parent_link_managed_hint);
        photo = findViewById(R.id.child_editor_photo);
        saveButton = findViewById(R.id.save_child_button);
        choosePhotoButton = findViewById(R.id.choose_child_photo);
        nameLayout = findViewById(R.id.child_name_layout);
        ageLayout = findViewById(R.id.child_age_layout);
        parentNameLayout = findViewById(R.id.parent_name_layout);
        parentEmailLayout = findViewById(R.id.parent_email_layout);
        parentPhoneLayout = findViewById(R.id.parent_phone_layout);
        emergencyNameLayout = findViewById(R.id.emergency_name_layout);
        emergencyPhoneLayout = findViewById(R.id.emergency_phone_layout);
        emergencyRelationshipLayout = findViewById(R.id.emergency_relationship_layout);
        daycareLayout = findViewById(R.id.assigned_daycare_layout);
        nameInput = findViewById(R.id.child_name_input);
        ageInput = findViewById(R.id.child_age_input);
        parentNameInput = findViewById(R.id.parent_name_input);
        parentEmailInput = findViewById(R.id.parent_email_input);
        parentPhoneInput = findViewById(R.id.parent_phone_input);
        emergencyNameInput = findViewById(R.id.emergency_name_input);
        emergencyPhoneInput = findViewById(R.id.emergency_phone_input);
        emergencyRelationshipInput = findViewById(R.id.emergency_relationship_input);
        daycareInput = findViewById(R.id.assigned_daycare_input);
    }

    private void loadRecord(String childId) {
        setBusy(true);
        repository.get(childId, new FirebaseChildRepository.RecordCallback() {
            @Override
            public void onSuccess(ChildRecord loadedRecord) {
                record = loadedRecord;
                populateForm(loadedRecord);
                setBusy(false);
            }

            @Override
            public void onError(Exception error) {
                showStatus(R.string.child_load_error);
                setBusy(false);
                saveButton.setEnabled(false);
                choosePhotoButton.setEnabled(false);
            }
        });
    }

    private void populateForm(ChildRecord child) {
        nameInput.setText(child.name);
        ageInput.setText(child.ageYears == null ? "" : String.valueOf(child.ageYears));
        parentNameInput.setText(child.parentName);
        parentEmailInput.setText(child.parentEmail);
        parentPhoneInput.setText(child.parentPhone);
        emergencyNameInput.setText(child.emergencyContactName);
        emergencyPhoneInput.setText(child.emergencyContactPhone);
        emergencyRelationshipInput.setText(child.emergencyContactRelationship);
        daycareInput.setText(child.assignedDaycare);
        if (!child.parentId.isEmpty()) {
            parentLinkHint.setVisibility(View.VISIBLE);
            parentNameInput.setEnabled(false);
            parentEmailInput.setEnabled(false);
            parentPhoneInput.setEnabled(false);
        }
        if (!child.photoUrl.isEmpty()) {
            Glide.with(this).load(child.photoUrl).circleCrop().into(photo);
            findViewById(R.id.child_photo_status).setVisibility(View.GONE);
        }
    }

    private void saveRecord() {
        clearErrors();
        String name = valueOf(nameInput);
        String ageValue = valueOf(ageInput);
        String parentName = valueOf(parentNameInput);
        String parentEmail = valueOf(parentEmailInput);
        String parentPhone = valueOf(parentPhoneInput);
        String emergencyName = valueOf(emergencyNameInput);
        String emergencyPhone = valueOf(emergencyPhoneInput);
        String daycare = valueOf(daycareInput);
        boolean valid = true;

        if (name.isEmpty()) {
            nameLayout.setError(getString(R.string.child_name_required));
            valid = false;
        }
        Integer age = null;
        try {
            age = Integer.parseInt(ageValue);
            if (age < 0 || age > 18) {
                ageLayout.setError(getString(R.string.child_age_invalid));
                valid = false;
            }
        } catch (NumberFormatException error) {
            ageLayout.setError(getString(R.string.child_age_required));
            valid = false;
        }
        if (parentName.isEmpty()) {
            parentNameLayout.setError(getString(R.string.parent_name_required));
            valid = false;
        }
        if (!parentEmail.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(parentEmail).matches()) {
            parentEmailLayout.setError(getString(R.string.email_invalid));
            valid = false;
        }
        if (parentPhone.isEmpty()) {
            parentPhoneLayout.setError(getString(R.string.contact_phone_required));
            valid = false;
        }
        if (emergencyName.isEmpty()) {
            emergencyNameLayout.setError(getString(R.string.emergency_name_required));
            valid = false;
        }
        if (emergencyPhone.isEmpty()) {
            emergencyPhoneLayout.setError(getString(R.string.contact_phone_required));
            valid = false;
        }
        if (daycare.isEmpty()) {
            daycareLayout.setError(getString(R.string.daycare_required));
            valid = false;
        }
        if (!valid) {
            return;
        }

        record.name = name;
        record.ageYears = age;
        record.parentName = parentName;
        record.parentEmail = parentEmail;
        record.parentPhone = parentPhone;
        record.emergencyContactName = emergencyName;
        record.emergencyContactPhone = emergencyPhone;
        record.emergencyContactRelationship = valueOf(emergencyRelationshipInput);
        record.assignedDaycare = daycare;
        if (record.id.isEmpty()) {
            record.id = repository.newDocumentId();
        }

        setBusy(true);
        repository.save(record, selectedPhoto, new FirebaseChildRepository.SaveCallback() {
            @Override
            public void onSuccess(boolean photoCleanupFailed) {
                if (photoCleanupFailed) {
                    Toast.makeText(
                            ChildEditorActivity.this,
                            R.string.child_photo_cleanup_warning,
                            Toast.LENGTH_LONG).show();
                }
                record.isNew = false;
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(Exception error) {
                showStatus(R.string.child_save_error);
                setBusy(false);
            }
        });
    }

    private void clearErrors() {
        nameLayout.setError(null);
        ageLayout.setError(null);
        parentNameLayout.setError(null);
        parentEmailLayout.setError(null);
        parentPhoneLayout.setError(null);
        emergencyNameLayout.setError(null);
        emergencyPhoneLayout.setError(null);
        emergencyRelationshipLayout.setError(null);
        daycareLayout.setError(null);
        status.setVisibility(View.GONE);
    }

    private void showStatus(int message) {
        status.setText(message);
        status.setVisibility(View.VISIBLE);
    }

    private void setBusy(boolean busy) {
        saveButton.setEnabled(!busy);
        choosePhotoButton.setEnabled(!busy);
        saveButton.setText(busy ? R.string.saving_child : R.string.save_child);
    }

    private String valueOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
