package com.daycaretrack.app;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private int checkedInCount = 18;
    private int expectedCount = 4;
    private TextView checkedInValue;
    private TextView expectedValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView date = findViewById(R.id.today_date);
        date.setText(new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(new Date()));

        checkedInValue = findViewById(R.id.checked_in_value);
        expectedValue = findViewById(R.id.expected_value);
        bindAttendanceAction(R.id.mia_row, "Mia Carter", "MC", true);
        bindAttendanceAction(R.id.noah_row, "Noah Williams", "NW", false);

        findViewById(R.id.add_note_button).setOnClickListener(view ->
                Toast.makeText(this, R.string.note_demo_message, Toast.LENGTH_SHORT).show());

        BottomNavigationView navigation = findViewById(R.id.bottom_navigation);
        navigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() != R.id.nav_dashboard) {
                Toast.makeText(this, item.getTitle() + " is coming soon", Toast.LENGTH_SHORT).show();
                navigation.setSelectedItemId(R.id.nav_dashboard);
            }
            return true;
        });
    }

    private void bindAttendanceAction(int rowId, String childName, String initials, boolean initiallyCheckedIn) {
        View row = findViewById(rowId);
        TextView name = row.findViewById(R.id.child_name);
        TextView avatar = row.findViewById(R.id.avatar);
        TextView status = row.findViewById(R.id.attendance_status);
        MaterialButton action = row.findViewById(R.id.attendance_action);

        name.setText(childName);
        avatar.setText(initials);
        action.setTag(initiallyCheckedIn);
        action.setOnClickListener(view -> {
            boolean isCheckedIn = Boolean.TRUE.equals(action.getTag());
            if (isCheckedIn) {
                checkedInCount--;
                expectedCount++;
                action.setText(R.string.check_in);
                action.setTag(false);
                status.setText(R.string.expected);
                status.setTextColor(getColor(R.color.status_expected));
            } else {
                checkedInCount++;
                expectedCount--;
                action.setText(R.string.check_out);
                action.setTag(true);
                status.setText(R.string.checked_in);
                status.setTextColor(getColor(R.color.status_checked_in));
            }
            checkedInValue.setText(String.valueOf(checkedInCount));
            expectedValue.setText(String.valueOf(expectedCount));
        });

        if (initiallyCheckedIn) {
            action.setText(R.string.check_out);
            status.setText(R.string.checked_in);
            status.setTextColor(getColor(R.color.status_checked_in));
        } else {
            action.setText(R.string.check_in);
            status.setText(R.string.expected);
            status.setTextColor(getColor(R.color.status_expected));
        }
    }
}
