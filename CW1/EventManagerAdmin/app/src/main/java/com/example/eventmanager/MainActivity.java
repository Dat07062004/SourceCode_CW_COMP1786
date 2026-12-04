package com.example.eventmanager;

import android.content.Intent;
import androidx.appcompat.app.AlertDialog;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseError;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private final ArrayList<Event> allEvents = new ArrayList<>();
    private final ArrayList<Event> eventList = new ArrayList<>();
    private final Map<Integer, Integer> sessionCounts = new HashMap<>();
    private EventAdapter eventAdapter;
    private DatabaseHelper databaseHelper;
    private ActivityResultLauncher<Intent> addEventLauncher;
    private EditText searchInput;
    private EditText dateFilterInput;
    private EditText organiserFilterInput;
    private Spinner typeFilterSpinner;
    private Spinner statusFilterSpinner;
    private View filtersContainer;
    private Button filtersToggleButton;
    private boolean filtersExpanded;
    private Button uploadButton;
    private ProgressBar uploadProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminAccess.requireAuthorized(this)) {
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        databaseHelper = new DatabaseHelper(this);

        View rootView = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    systemBars.left + 20,
                    systemBars.top + 20,
                    systemBars.right + 20,
                    systemBars.bottom + 20
            );
            return insets;
        });

        RecyclerView eventRecyclerView = findViewById(R.id.eventRecyclerView);
        eventRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        eventAdapter = new EventAdapter(eventList, sessionCounts,
                new EventAdapter.OnEventActionListener() {
            @Override
            public void onEditClick(Event event) {
                Intent editIntent = new Intent(MainActivity.this, AddEventActivity.class);
                editIntent.putExtra(AddEventActivity.EXTRA_EVENT_ID, event.getId());
                addEventLauncher.launch(editIntent);
            }

            @Override
            public void onDeleteClick(Event event) {
                confirmDelete(event);
            }

            @Override
            public void onDetailsClick(Event event) {
                Intent detailsIntent = new Intent(MainActivity.this, EventDetailsActivity.class);
                detailsIntent.putExtra(EventDetailsActivity.EXTRA_EVENT_ID, event.getId());
                startActivity(detailsIntent);
            }
        });
        eventRecyclerView.setAdapter(eventAdapter);

        searchInput = findViewById(R.id.editEventSearch);
        dateFilterInput = findViewById(R.id.editEventDateFilter);
        organiserFilterInput = findViewById(R.id.editEventOrganiserFilter);
        typeFilterSpinner = findViewById(R.id.spinnerEventTypeFilter);
        statusFilterSpinner = findViewById(R.id.spinnerEventStatusFilter);
        filtersContainer = findViewById(R.id.advancedFiltersContainer);
        filtersToggleButton = findViewById(R.id.buttonToggleFilters);
        setUpFilterSpinners();

        filtersToggleButton.setOnClickListener(v -> {
            filtersExpanded = !filtersExpanded;
            filtersContainer.setVisibility(filtersExpanded ? View.VISIBLE : View.GONE);
            filtersToggleButton.setText(filtersExpanded
                    ? R.string.filters_expanded : R.string.filters_collapsed);
        });

        addFilterTextListener(searchInput);
        addFilterTextListener(dateFilterInput);
        addFilterTextListener(organiserFilterInput);
        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                applyFilters();
            }
        };
        typeFilterSpinner.setOnItemSelectedListener(filterListener);
        statusFilterSpinner.setOnItemSelectedListener(filterListener);

        findViewById(R.id.buttonResetEventFilters).setOnClickListener(v -> {
            searchInput.setText("");
            dateFilterInput.setText("");
            organiserFilterInput.setText("");
            typeFilterSpinner.setSelection(0);
            statusFilterSpinner.setSelection(0);
            applyFilters();
        });

        addEventLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Intent data = result.getData();
                        String status = data.getStringExtra(AddEventActivity.EXTRA_EVENT_STATUS);
                        if (status == null) {
                            status = "Upcoming";
                        }
                        int eventId = data.getIntExtra(AddEventActivity.EXTRA_EVENT_ID, -1);
                        Event event = new Event(
                                eventId,
                                data.getStringExtra(AddEventActivity.EXTRA_EVENT_NAME),
                                data.getStringExtra(AddEventActivity.EXTRA_EVENT_DATE),
                                data.getStringExtra(AddEventActivity.EXTRA_EVENT_LOCATION),
                                data.getStringExtra(AddEventActivity.EXTRA_EVENT_ORGANISER),
                                data.getStringExtra(AddEventActivity.EXTRA_EVENT_TYPE),
                                status,
                                data.getStringExtra(AddEventActivity.EXTRA_EVENT_DESCRIPTION),
                                data.getStringExtra(AddEventActivity.EXTRA_EVENT_CONTACT_EMAIL),
                                data.getStringExtra(AddEventActivity.EXTRA_EVENT_CONTACT_PHONE)
                        );
                        try {
                            if (eventId >= 0) {
                                int updatedRows = databaseHelper.updateEvent(event);
                                if (updatedRows > 0) {
                                    reloadEventList();
                                    Toast.makeText(this, "Event updated successfully.", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(this, "Could not update event. Please try again.", Toast.LENGTH_LONG).show();
                                }
                            } else {
                                long insertedId = databaseHelper.insertEvent(event);
                                if (insertedId > 0) {
                                    reloadEventList();
                                    Toast.makeText(this, "Event added successfully.", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(this, "Could not save event. Please try again.", Toast.LENGTH_LONG).show();
                                }
                            }
                        } catch (SQLiteException exception) {
                            Toast.makeText(this, "Database error: could not save or update event.", Toast.LENGTH_LONG).show();
                        }
                    }
                }
        );

        reloadEventList();

        Button addEventButton = findViewById(R.id.buttonAddEvent);
        addEventButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEventActivity.class);
            addEventLauncher.launch(intent);
        });
        findViewById(R.id.buttonLogout).setOnClickListener(v -> confirmLogout());
        uploadButton = findViewById(R.id.buttonUploadFirebase);
        uploadProgress = findViewById(R.id.progressUploadFirebase);
        uploadButton.setOnClickListener(v -> confirmFirebaseUpload());
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_confirmation)
                .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                .setPositiveButton(R.string.logout_action, (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    openLoginActivity();
                })
                .show();
    }

    private void openLoginActivity() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void confirmFirebaseUpload() {
        if (!AdminAccess.requireAuthorized(this)) {
            return;
        }
        if (!hasInternetConnection()) {
            Toast.makeText(this, R.string.firebase_upload_network_error,
                    Toast.LENGTH_LONG).show();
            return;
        }

        try {
            ArrayList<Event> events = databaseHelper.getAllEvents();
            ArrayList<Session> sessions = databaseHelper.getAllSessions();
            setUploadLoading(true);
            FirebaseUploadHelper.prepareSync(
                    getString(R.string.firebase_database_url),
                    getString(R.string.authorized_admin_uid),
                    events,
                    sessions,
                    new FirebaseUploadHelper.PrepareCallback() {
                        @Override
                        public void onReady(FirebaseUploadHelper.SyncPlan plan) {
                            setUploadLoading(false);
                            if (plan.updates.isEmpty()) {
                                Toast.makeText(MainActivity.this,
                                        R.string.firebase_sync_no_changes,
                                        Toast.LENGTH_LONG).show();
                            } else {
                                showSyncConfirmation(plan);
                            }
                        }

                        @Override
                        public void onFailure(DatabaseError error) {
                            setUploadLoading(false);
                            if (isFirebaseAuthenticationError(error)) {
                                FirebaseAuth.getInstance().signOut();
                                Toast.makeText(MainActivity.this,
                                        R.string.firebase_upload_auth_error,
                                        Toast.LENGTH_LONG).show();
                                openLoginActivity();
                            } else {
                                Toast.makeText(MainActivity.this,
                                        getSyncReadErrorMessage(error),
                                        Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onInvalidLocalData() {
                            setUploadLoading(false);
                            Toast.makeText(MainActivity.this,
                                    R.string.firebase_sync_invalid_relationship,
                                    Toast.LENGTH_LONG).show();
                        }

                        @Override
                        public void onUnauthorized() {
                            setUploadLoading(false);
                            Toast.makeText(MainActivity.this,
                                    R.string.firebase_upload_auth_error,
                                    Toast.LENGTH_LONG).show();
                            openLoginActivity();
                        }
                    }
            );
        } catch (SQLiteException exception) {
            Toast.makeText(this, R.string.firebase_upload_local_read_error,
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showSyncConfirmation(FirebaseUploadHelper.SyncPlan plan) {
        String uploadEventCount = getResources().getQuantityString(
                R.plurals.firebase_event_count, plan.eventCount, plan.eventCount);
        String uploadSessionCount = getResources().getQuantityString(
                R.plurals.firebase_session_count, plan.sessionCount, plan.sessionCount);
        String deleteEventCount = getResources().getQuantityString(
                R.plurals.firebase_event_count, plan.eventsToDelete, plan.eventsToDelete);
        String deleteSessionCount = getResources().getQuantityString(
                R.plurals.firebase_session_count, plan.sessionsToDelete, plan.sessionsToDelete);
        String message = getString(R.string.firebase_upload_confirmation,
                uploadEventCount, uploadSessionCount, deleteEventCount, deleteSessionCount);

        new AlertDialog.Builder(this)
                .setTitle(R.string.firebase_upload_title)
                .setMessage(message)
                .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                .setPositiveButton(R.string.firebase_upload_action,
                        (dialog, which) -> startFirebaseUpload(plan))
                .show();
    }

    private boolean hasInternetConnection() {
        ConnectivityManager connectivityManager =
                getSystemService(ConnectivityManager.class);
        if (connectivityManager == null) {
            return false;
        }
        Network activeNetwork = connectivityManager.getActiveNetwork();
        NetworkCapabilities capabilities =
                connectivityManager.getNetworkCapabilities(activeNetwork);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void startFirebaseUpload(FirebaseUploadHelper.SyncPlan plan) {
        if (!AdminAccess.requireAuthorized(this)) {
            return;
        }
        if (!hasInternetConnection()) {
            Toast.makeText(this, R.string.firebase_upload_network_error,
                    Toast.LENGTH_LONG).show();
            return;
        }

        setUploadLoading(true);
        FirebaseUploadHelper.upload(
                getString(R.string.firebase_database_url),
                getString(R.string.authorized_admin_uid),
                plan,
                new FirebaseUploadHelper.UploadCallback() {
                    @Override
                    public void onSuccess() {
                        setUploadLoading(false);
                        AlertDialog resultDialog = new AlertDialog.Builder(MainActivity.this)
                                .setTitle(R.string.firebase_upload_success_title)
                                .setMessage(getString(R.string.firebase_upload_success,
                                        plan.eventCount, plan.sessionCount,
                                        plan.eventsToDelete, plan.sessionsToDelete))
                                .setPositiveButton(android.R.string.ok, null)
                                .create();
                        resultDialog.setOnShowListener(dialog -> resultDialog
                                .getButton(AlertDialog.BUTTON_POSITIVE)
                                .setTextColor(getColor(R.color.gothic_text_primary)));
                        resultDialog.show();
                    }

                    @Override
                    public void onFailure(DatabaseError error) {
                        setUploadLoading(false);
                        if (isFirebaseAuthenticationError(error)) {
                            FirebaseAuth.getInstance().signOut();
                            Toast.makeText(MainActivity.this,
                                    R.string.firebase_upload_auth_error,
                                    Toast.LENGTH_LONG).show();
                            openLoginActivity();
                        } else {
                            Toast.makeText(MainActivity.this,
                                    getUploadErrorMessage(error),
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onUnauthorized() {
                        setUploadLoading(false);
                        Toast.makeText(MainActivity.this,
                                R.string.firebase_upload_auth_error,
                                Toast.LENGTH_LONG).show();
                        openLoginActivity();
                    }
                }
        );
    }

    private int getUploadErrorMessage(DatabaseError error) {
        if (error.getCode() == DatabaseError.PERMISSION_DENIED) {
            return R.string.firebase_upload_permission_error;
        }
        if (error.getCode() == DatabaseError.NETWORK_ERROR) {
            return R.string.firebase_upload_network_error;
        }
        if (isFirebaseAuthenticationError(error)) {
            return R.string.firebase_upload_auth_error;
        }
        return R.string.firebase_upload_failed;
    }

    private int getSyncReadErrorMessage(DatabaseError error) {
        if (error.getCode() == DatabaseError.NETWORK_ERROR) {
            return R.string.firebase_upload_network_error;
        }
        if (isFirebaseAuthenticationError(error)) {
            return R.string.firebase_upload_auth_error;
        }
        return R.string.firebase_upload_read_error;
    }

    private boolean isFirebaseAuthenticationError(DatabaseError error) {
        return error.getCode() == DatabaseError.EXPIRED_TOKEN
                || error.getCode() == DatabaseError.INVALID_TOKEN;
    }

    private void setUploadLoading(boolean loading) {
        uploadButton.setEnabled(!loading);
        uploadProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        uploadButton.setText(loading
                ? R.string.firebase_uploading
                : R.string.firebase_upload_action);
    }

    private void confirmDelete(Event event) {
        try {
            int sessionCount = databaseHelper.getSessionCountForEvent(event.getId());
            String message;
            if (sessionCount > 0) {
                message = getResources().getQuantityString(
                        R.plurals.confirm_delete_event_with_sessions,
                        sessionCount,
                        event.getName(),
                        sessionCount
                );
            } else {
                message = getString(R.string.confirm_delete_event, event.getName());
            }
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_event_title)
                    .setMessage(message)
                    .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                    .setPositiveButton(R.string.delete_button, (dialog, which) -> deleteEvent(event))
                    .show();
        } catch (SQLiteException exception) {
            Toast.makeText(this, R.string.event_delete_count_error, Toast.LENGTH_LONG).show();
        }
    }

    private void deleteEvent(Event event) {
        try {
            int deletedRows = databaseHelper.deleteEvent(event.getId());
            if (deletedRows > 0) {
                reloadEventList();
                Toast.makeText(this, "Event deleted successfully.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Could not delete event. Please try again.", Toast.LENGTH_LONG).show();
            }
        } catch (SQLiteException exception) {
            Toast.makeText(this, "Database error: could not delete event.", Toast.LENGTH_LONG).show();
        }
    }

    private void reloadEventList() {
        try {
            ArrayList<Event> savedEvents = databaseHelper.getAllEvents();
            Map<Integer, Integer> savedSessionCounts = new HashMap<>();
            for (Event event : savedEvents) {
                savedSessionCounts.put(event.getId(),
                        databaseHelper.getSessionCountForEvent(event.getId()));
            }
            allEvents.clear();
            allEvents.addAll(savedEvents);
            sessionCounts.clear();
            sessionCounts.putAll(savedSessionCounts);
            applyFilters();
        } catch (SQLiteException exception) {
            Toast.makeText(this, "Database error: could not load events.", Toast.LENGTH_LONG).show();
        }
    }

    private void setUpFilterSpinners() {
        ArrayAdapter<CharSequence> typeAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.event_type_filters,
                R.layout.gothic_spinner_item
        );
        typeAdapter.setDropDownViewResource(R.layout.gothic_spinner_dropdown_item);
        typeFilterSpinner.setAdapter(typeAdapter);

        ArrayAdapter<CharSequence> statusAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.event_status_filters,
                R.layout.gothic_spinner_item
        );
        statusAdapter.setDropDownViewResource(R.layout.gothic_spinner_dropdown_item);
        statusFilterSpinner.setAdapter(statusAdapter);
    }

    private void addFilterTextListener(EditText input) {
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        });
    }

    private void applyFilters() {
        String keyword = searchInput == null ? "" : searchInput.getText().toString();
        String selectedType = typeFilterSpinner == null || typeFilterSpinner.getSelectedItem() == null
                ? getString(R.string.all_types)
                : typeFilterSpinner.getSelectedItem().toString();
        String selectedStatus = statusFilterSpinner == null
                || statusFilterSpinner.getSelectedItem() == null
                ? getString(R.string.all_status)
                : statusFilterSpinner.getSelectedItem().toString();

        ArrayList<Event> filteredEvents = filterEvents(
                allEvents,
                keyword,
                selectedType,
                selectedStatus,
                dateFilterInput == null ? "" : dateFilterInput.getText().toString(),
                organiserFilterInput == null ? "" : organiserFilterInput.getText().toString());
        eventList.clear();
        eventList.addAll(filteredEvents);
        eventAdapter.notifyDataSetChanged();
        updateEventCount();
        updateEmptyState();
    }

    static ArrayList<Event> filterEvents(ArrayList<Event> sourceEvents, String keyword,
                                        String selectedType, String selectedStatus) {
        return filterEvents(sourceEvents, keyword, selectedType, selectedStatus, "", "");
    }

    static ArrayList<Event> filterEvents(ArrayList<Event> sourceEvents, String keyword,
                                         String selectedType, String selectedStatus,
                                         String dateFilter, String organiserFilter) {
        ArrayList<Event> filteredEvents = new ArrayList<>();
        String normalizedKeyword = keyword == null
                ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        String normalizedDate = dateFilter == null
                ? "" : dateFilter.trim().toLowerCase(Locale.ROOT);
        String normalizedOrganiser = organiserFilter == null
                ? "" : organiserFilter.trim().toLowerCase(Locale.ROOT);

        for (Event event : sourceEvents) {
            boolean matchesKeyword = normalizedKeyword.isEmpty()
                    || containsIgnoreCase(event.getName(), normalizedKeyword)
                    || containsIgnoreCase(event.getLocation(), normalizedKeyword)
                    || containsIgnoreCase(event.getOrganiser(), normalizedKeyword)
                    || containsIgnoreCase(event.getDescription(), normalizedKeyword);
            boolean matchesDate = normalizedDate.isEmpty()
                    || containsIgnoreCase(event.getDate(), normalizedDate);
            boolean matchesOrganiser = normalizedOrganiser.isEmpty()
                    || containsIgnoreCase(event.getOrganiser(), normalizedOrganiser);
            boolean matchesType = selectedType == null
                    || selectedType.equals("All Types")
                    || selectedType.equals(event.getType());
            boolean matchesStatus = selectedStatus == null
                    || selectedStatus.equals("All Status")
                    || selectedStatus.equals(event.getStatus());

            if (matchesKeyword && matchesDate && matchesOrganiser
                    && matchesType && matchesStatus) {
                filteredEvents.add(event);
            }
        }
        return filteredEvents;
    }

    private static boolean containsIgnoreCase(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (databaseHelper != null && eventAdapter != null) {
            reloadEventList();
        }
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }

    private void updateEventCount() {
        TextView eventCount = findViewById(R.id.textEventCount);
        eventCount.setText(getResources().getQuantityString(
                R.plurals.event_count,
                eventList.size(),
                eventList.size()
        ));
    }

    private void updateEmptyState() {
        TextView emptyState = findViewById(R.id.textEmptyEvents);
        emptyState.setVisibility(eventList.isEmpty() ? View.VISIBLE : View.GONE);
        if (allEvents.isEmpty()) {
            emptyState.setText(R.string.empty_events);
        } else {
            emptyState.setText(R.string.no_matching_events);
        }
    }
}