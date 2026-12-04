package com.example.eventmanager;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class EventDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "event_details_id";

    private DatabaseHelper databaseHelper;
    private ActivityResultLauncher<Intent> sessionListLauncher;
    private int eventId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminAccess.requireAuthorized(this)) {
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_event_details);

        View rootView = findViewById(R.id.eventDetailsRoot);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left + 20, systemBars.top + 20,
                    systemBars.right + 20, systemBars.bottom + 20);
            return insets;
        });

        eventId = getIntent().getIntExtra(EXTRA_EVENT_ID, -1);
        databaseHelper = new DatabaseHelper(this);
        sessionListLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> refreshEventDetails()
        );
        try {
            if (!loadEventDetails()) {
                Toast.makeText(this, R.string.event_not_found, Toast.LENGTH_LONG).show();
                finish();
                return;
            }
        } catch (SQLiteException exception) {
            Toast.makeText(this, R.string.event_details_load_error, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        findViewById(R.id.buttonManageSessions).setOnClickListener(v -> {
            Intent intent = new Intent(this, SessionListActivity.class);
            intent.putExtra(SessionListActivity.EXTRA_EVENT_ID, eventId);
            sessionListLauncher.launch(intent);
        });
        findViewById(R.id.buttonBackFromEventDetails).setOnClickListener(v -> finish());
    }

    private boolean loadEventDetails() {
        Event event = eventId >= 0 ? databaseHelper.getEventById(eventId) : null;
        if (event == null) {
            return false;
        }

        TextView heading = findViewById(R.id.textEventDetailsHeading);
        heading.setText(event.getName());
        TextView details = findViewById(R.id.textEventDetails);
        details.setText(getString(
                R.string.event_details_format,
                event.getDate(),
                event.getLocation(),
                event.getOrganiser(),
                event.getType(),
                event.getStatus(),
                optionalValue(event.getDescription()),
                optionalValue(event.getContactEmail()),
                optionalValue(event.getContactPhone())
        ));
        TextView sessionCount = findViewById(R.id.textEventDetailsSessionCount);
        sessionCount.setText(getString(
                R.string.sessions_count_format,
                databaseHelper.getSessionCountForEvent(eventId)
        ));
        return true;
    }

    private void refreshEventDetails() {
        try {
            if (!loadEventDetails()) {
                Toast.makeText(this, R.string.event_not_found, Toast.LENGTH_LONG).show();
                finish();
            }
        } catch (SQLiteException exception) {
            Toast.makeText(this, R.string.event_details_load_error, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private String optionalValue(String value) {
        return value == null || value.trim().isEmpty()
                ? getString(R.string.not_provided)
                : value;
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }
}
