package com.example.eventmanager;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.TextView;
import android.util.Patterns;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class AddEventActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_NAME = "extra_event_name";
    public static final String EXTRA_EVENT_DATE = "extra_event_date";
    public static final String EXTRA_EVENT_LOCATION = "extra_event_location";
    public static final String EXTRA_EVENT_ORGANISER = "extra_event_organiser";
    public static final String EXTRA_EVENT_TYPE = "extra_event_type";
    public static final String EXTRA_EVENT_STATUS = "extra_event_status";
    public static final String EXTRA_EVENT_ID = "extra_event_id";
    public static final String EXTRA_EVENT_DESCRIPTION = "extra_event_description";
    public static final String EXTRA_EVENT_CONTACT_EMAIL = "extra_event_contact_email";
    public static final String EXTRA_EVENT_CONTACT_PHONE = "extra_event_contact_phone";

    private EditText nameInput;
    private EditText dateInput;
    private EditText locationInput;
    private EditText organiserInput;
    private EditText descriptionInput;
    private EditText contactEmailInput;
    private EditText contactPhoneInput;
    private Spinner eventTypeSpinner;
    private Spinner eventStatusSpinner;
    private DatabaseHelper databaseHelper;
    private int editEventId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminAccess.requireAuthorized(this)) {
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_event);

        View rootView = findViewById(R.id.addEventRoot);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );
            return insets;
        });

        nameInput = findViewById(R.id.editEventName);
        dateInput = findViewById(R.id.editEventDate);
        locationInput = findViewById(R.id.editEventLocation);
        organiserInput = findViewById(R.id.editEventOrganiser);
        descriptionInput = findViewById(R.id.editEventDescription);
        contactEmailInput = findViewById(R.id.editEventContactEmail);
        contactPhoneInput = findViewById(R.id.editEventContactPhone);
        eventTypeSpinner = findViewById(R.id.spinnerEventType);
        eventStatusSpinner = findViewById(R.id.spinnerEventStatus);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.event_types,
                R.layout.gothic_spinner_item
        );
        adapter.setDropDownViewResource(R.layout.gothic_spinner_dropdown_item);
        eventTypeSpinner.setAdapter(adapter);

        ArrayAdapter<CharSequence> statusAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.event_statuses,
                R.layout.gothic_spinner_item
        );
        statusAdapter.setDropDownViewResource(R.layout.gothic_spinner_dropdown_item);
        eventStatusSpinner.setAdapter(statusAdapter);
        eventStatusSpinner.setSelection(0);

        databaseHelper = new DatabaseHelper(this);
        editEventId = getIntent().getIntExtra(EXTRA_EVENT_ID, -1);
        if (editEventId >= 0) {
            setupEditMode();
        }

        dateInput.setFocusable(false);
        dateInput.setClickable(true);
        dateInput.setOnClickListener(v -> showDatePicker());

        Button backButton = findViewById(R.id.buttonBack);
        backButton.setOnClickListener(v -> finish());

        Button cancelButton = findViewById(R.id.buttonCancel);
        cancelButton.setOnClickListener(v -> finish());

        Button saveButton = findViewById(R.id.buttonSaveEvent);
        saveButton.setOnClickListener(v -> validateEvent());
    }

    private void setupEditMode() {
        Event event;
        try {
            event = databaseHelper.getEventById(editEventId);
        } catch (SQLiteException exception) {
            Toast.makeText(this, "Database error: could not load the event.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (event == null) {
            Toast.makeText(this, "Event could not be found.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        TextView heading = findViewById(R.id.textAddEventHeading);
        heading.setText(R.string.edit_event);
        Button saveButton = findViewById(R.id.buttonSaveEvent);
        saveButton.setText(R.string.update_event);

        nameInput.setText(event.getName());
        dateInput.setText(event.getDate());
        locationInput.setText(event.getLocation());
        organiserInput.setText(event.getOrganiser());
        descriptionInput.setText(event.getDescription());
        contactEmailInput.setText(event.getContactEmail());
        contactPhoneInput.setText(event.getContactPhone());
        setSpinnerSelection(eventTypeSpinner, event.getType());
        setSpinnerSelection(eventStatusSpinner, event.getStatus());
    }

    private void setSpinnerSelection(Spinner spinner, String value) {
        for (int i = 0; i < spinner.getCount(); i++) {
            if (value.equals(spinner.getItemAtPosition(i).toString())) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        String existingDate = dateInput.getText().toString().trim();
        if (isValidDate(existingDate)) {
            try {
                java.util.Date parsedDate = new SimpleDateFormat("dd/MM/yyyy", Locale.UK).parse(existingDate);
                if (parsedDate != null) {
                    calendar.setTime(parsedDate);
                }
            } catch (ParseException ignored) {
                // Keep the current date if the existing value cannot be parsed.
            }
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    String date = String.format(Locale.UK, "%02d/%02d/%04d", dayOfMonth, month + 1, year);
                    dateInput.setText(date);
                    dateInput.setError(null);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void validateEvent() {
        String name = nameInput.getText().toString().trim();
        String date = dateInput.getText().toString().trim();
        String location = locationInput.getText().toString().trim();
        String organiser = organiserInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String contactEmail = contactEmailInput.getText().toString().trim();
        String contactPhone = contactPhoneInput.getText().toString().trim();

        nameInput.setError(null);
        dateInput.setError(null);
        locationInput.setError(null);
        organiserInput.setError(null);
        contactEmailInput.setError(null);
        contactPhoneInput.setError(null);

        if (name.isEmpty()) {
            nameInput.setError("Please enter the event name.");
            nameInput.requestFocus();
            return;
        }

        if (date.isEmpty()) {
            dateInput.setError("Please select an event date.");
            dateInput.requestFocus();
            Toast.makeText(this, "Please select an event date.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isValidDate(date)) {
            dateInput.setError("Please select a valid event date.");
            dateInput.requestFocus();
            return;
        }

        if (location.isEmpty()) {
            locationInput.setError("Please enter the event location.");
            locationInput.requestFocus();
            return;
        }

        if (organiser.isEmpty()) {
            organiserInput.setError("Please enter the event organiser.");
            organiserInput.requestFocus();
            return;
        }

        if (eventTypeSpinner.getSelectedItemPosition() <= 0
                || eventTypeSpinner.getSelectedItem() == null) {
            Toast.makeText(this, "Please select a valid event type.", Toast.LENGTH_SHORT).show();
            eventTypeSpinner.requestFocus();
            return;
        }

        String type = eventTypeSpinner.getSelectedItem().toString();
        int statusPosition = eventStatusSpinner.getSelectedItemPosition();
        if (statusPosition < 0 || statusPosition >= eventStatusSpinner.getCount()
                || eventStatusSpinner.getSelectedItem() == null) {
            Toast.makeText(this, "Please select a valid event status.", Toast.LENGTH_SHORT).show();
            eventStatusSpinner.requestFocus();
            return;
        }
        String status = eventStatusSpinner.getSelectedItem().toString();

        if (!contactEmail.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(contactEmail).matches()) {
            contactEmailInput.setError("Please enter a valid contact email address.");
            contactEmailInput.requestFocus();
            return;
        }

        if (!contactPhone.isEmpty() && !isValidPhone(contactPhone)) {
            contactPhoneInput.setError("Please enter a valid phone number.");
            contactPhoneInput.requestFocus();
            return;
        }

        try {
            if (databaseHelper.eventExists(name, date, editEventId)) {
                nameInput.setError("An event with this name and date already exists.");
                nameInput.requestFocus();
                return;
            }
        } catch (SQLiteException exception) {
            Toast.makeText(this, "Database error: could not check for duplicate events.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        Event event = new Event(editEventId, name, date, location, organiser,
                type, status, description, contactEmail, contactPhone);
        showConfirmation(event);
    }

    private void showConfirmation(Event event) {
        String details = getString(
                R.string.event_confirmation_details,
                event.getName(),
                event.getDate(),
                event.getLocation(),
                event.getOrganiser(),
                event.getType(),
                event.getStatus(),
                displayOptionalValue(event.getDescription()),
                displayOptionalValue(event.getContactEmail()),
                displayOptionalValue(event.getContactPhone())
        );

        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_event_title)
                .setMessage(details)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    try {
                        if (databaseHelper.eventExists(
                                event.getName(), event.getDate(), editEventId)) {
                            nameInput.setError("An event with this name and date already exists.");
                            nameInput.requestFocus();
                            return;
                        }
                    } catch (SQLiteException exception) {
                        Toast.makeText(this,
                                "Database error: could not check for duplicate events.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    returnEventResult(event);
                })
                .setNegativeButton(R.string.edit, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private String displayOptionalValue(String value) {
        return value.isEmpty() ? getString(R.string.not_provided) : value;
    }

    private void returnEventResult(Event event) {
        Intent resultIntent = new Intent();
        resultIntent.putExtra(EXTRA_EVENT_NAME, event.getName());
        resultIntent.putExtra(EXTRA_EVENT_DATE, event.getDate());
        resultIntent.putExtra(EXTRA_EVENT_LOCATION, event.getLocation());
        resultIntent.putExtra(EXTRA_EVENT_ORGANISER, event.getOrganiser());
        resultIntent.putExtra(EXTRA_EVENT_TYPE, event.getType());
        resultIntent.putExtra(EXTRA_EVENT_STATUS, event.getStatus());
        resultIntent.putExtra(EXTRA_EVENT_DESCRIPTION, event.getDescription());
        resultIntent.putExtra(EXTRA_EVENT_CONTACT_EMAIL, event.getContactEmail());
        resultIntent.putExtra(EXTRA_EVENT_CONTACT_PHONE, event.getContactPhone());
        resultIntent.putExtra(EXTRA_EVENT_ID, event.getId());
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }

    static boolean isValidDate(String date) {
        if (!date.matches("\\d{2}/\\d{2}/\\d{4}")) {
            return false;
        }

        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy", Locale.UK);
        format.setLenient(false);
        try {
            format.parse(date);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    static boolean isValidPhone(String phone) {
        if (!phone.matches("[+0-9().\\s-]+")
                || (phone.indexOf('+') > 0)
                || (phone.indexOf('+') == 0 && phone.indexOf('+', 1) >= 0)) {
            return false;
        }

        int digitCount = 0;
        for (int i = 0; i < phone.length(); i++) {
            if (Character.isDigit(phone.charAt(i))) {
                digitCount++;
            }
        }
        return digitCount >= 7 && digitCount <= 15;
    }
}
