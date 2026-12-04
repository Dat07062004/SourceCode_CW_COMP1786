package com.example.eventmanager;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AddSessionActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "session_event_id";
    public static final String EXTRA_SESSION_ID = "session_id";

    private EditText nameInput;
    private EditText timeInput;
    private EditText speakerInput;
    private EditText roomInput;
    private EditText descriptionInput;
    private Spinner typeSpinner;
    private DatabaseHelper databaseHelper;
    private int eventId = -1;
    private int sessionId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminAccess.requireAuthorized(this)) {
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_session);

        View rootView = findViewById(R.id.addSessionRoot);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top,
                    systemBars.right, systemBars.bottom);
            return insets;
        });

        nameInput = findViewById(R.id.editSessionName);
        timeInput = findViewById(R.id.editSessionTime);
        speakerInput = findViewById(R.id.editSessionSpeaker);
        roomInput = findViewById(R.id.editSessionRoom);
        descriptionInput = findViewById(R.id.editSessionDescription);
        typeSpinner = findViewById(R.id.spinnerSessionType);

        ArrayAdapter<CharSequence> typeAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.session_types,
                R.layout.gothic_spinner_item
        );
        typeAdapter.setDropDownViewResource(R.layout.gothic_spinner_dropdown_item);
        typeSpinner.setAdapter(typeAdapter);

        databaseHelper = new DatabaseHelper(this);
        eventId = getIntent().getIntExtra(EXTRA_EVENT_ID, -1);
        sessionId = getIntent().getIntExtra(EXTRA_SESSION_ID, -1);
        Event parentEvent;
        try {
            parentEvent = eventId >= 0 ? databaseHelper.getEventById(eventId) : null;
        } catch (android.database.sqlite.SQLiteException exception) {
            Toast.makeText(this, R.string.session_database_load_error, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (parentEvent == null) {
            Toast.makeText(this, R.string.session_event_not_found, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        ((TextView) findViewById(R.id.textAddSessionEventName))
                .setText(getString(R.string.session_parent_event, parentEvent.getName()));

        if (sessionId >= 0 && !loadSessionForEditing()) {
            return;
        }

        timeInput.setFocusable(false);
        timeInput.setClickable(true);
        timeInput.setOnClickListener(v -> showTimePicker());

        findViewById(R.id.buttonSaveSession).setOnClickListener(v -> saveSession());
        findViewById(R.id.buttonCancelSession).setOnClickListener(v -> finish());
    }

    private boolean loadSessionForEditing() {
        Session session;
        try {
            session = databaseHelper.getSessionById(sessionId);
        } catch (android.database.sqlite.SQLiteException exception) {
            Toast.makeText(this, R.string.session_database_load_error, Toast.LENGTH_LONG).show();
            finish();
            return false;
        }
        if (session == null || session.getEventId() != eventId) {
            Toast.makeText(this, R.string.session_not_found, Toast.LENGTH_LONG).show();
            finish();
            return false;
        }

        ((TextView) findViewById(R.id.textAddSessionHeading)).setText(R.string.edit_session_heading);
        ((Button) findViewById(R.id.buttonSaveSession)).setText(R.string.update_session);
        nameInput.setText(session.getName());
        timeInput.setText(session.getTime());
        speakerInput.setText(session.getSpeaker());
        roomInput.setText(session.getRoom());
        descriptionInput.setText(session.getDescription());
        for (int i = 0; i < typeSpinner.getCount(); i++) {
            if (session.getType().equals(typeSpinner.getItemAtPosition(i).toString())) {
                typeSpinner.setSelection(i);
                break;
            }
        }
        return true;
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        String currentTime = timeInput.getText().toString().trim();
        if (isValidTime(currentTime)) {
            String[] parts = currentTime.split(":");
            calendar.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
            calendar.set(Calendar.MINUTE, Integer.parseInt(parts[1]));
        }

        new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    timeInput.setText(String.format(Locale.UK, "%02d:%02d", hourOfDay, minute));
                    timeInput.setError(null);
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
        ).show();
    }

    private void saveSession() {
        String name = nameInput.getText().toString().trim();
        String time = timeInput.getText().toString().trim();
        String speaker = speakerInput.getText().toString().trim();
        String room = roomInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();

        nameInput.setError(null);
        timeInput.setError(null);
        if (name.isEmpty()) {
            nameInput.setError(getString(R.string.session_name_required));
            nameInput.requestFocus();
            return;
        }
        if (time.isEmpty()) {
            timeInput.setError(getString(R.string.session_time_required));
            timeInput.requestFocus();
            return;
        }
        if (!isValidTime(time)) {
            timeInput.setError(getString(R.string.session_time_invalid));
            timeInput.requestFocus();
            return;
        }
        if (typeSpinner.getSelectedItemPosition() <= 0
                || typeSpinner.getSelectedItem() == null) {
            Toast.makeText(this, R.string.session_type_required, Toast.LENGTH_SHORT).show();
            typeSpinner.requestFocus();
            return;
        }

        String type = typeSpinner.getSelectedItem().toString();
        Session session = new Session(
                sessionId,
                eventId,
                name,
                time,
                speaker,
                room,
                type,
                description
        );
        try {
            if (!databaseHelper.eventExists(eventId)) {
                Toast.makeText(this, R.string.session_event_not_found, Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            if (sessionId >= 0) {
                if (databaseHelper.updateSession(session) > 0) {
                    Toast.makeText(this, R.string.session_updated, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    Toast.makeText(this, R.string.session_save_failed, Toast.LENGTH_LONG).show();
                }
            } else {
                if (databaseHelper.insertSession(session) > 0) {
                    Toast.makeText(this, R.string.session_saved, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    Toast.makeText(this, R.string.session_save_failed, Toast.LENGTH_LONG).show();
                }
            }
        } catch (android.database.sqlite.SQLiteException exception) {
            Toast.makeText(this, R.string.session_database_save_error, Toast.LENGTH_LONG).show();
        }
    }

    static boolean isValidTime(String time) {
        if (!time.matches("\\d{2}:\\d{2}")) {
            return false;
        }
        SimpleDateFormat format = new SimpleDateFormat("HH:mm", Locale.UK);
        format.setLenient(false);
        try {
            format.parse(time);
            return true;
        } catch (ParseException exception) {
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }
}
