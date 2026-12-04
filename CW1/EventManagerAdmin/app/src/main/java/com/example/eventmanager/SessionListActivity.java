package com.example.eventmanager;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.IOException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

public class SessionListActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "session_event_id";

    private final ArrayList<Session> allSessions = new ArrayList<>();
    private final ArrayList<Session> sessions = new ArrayList<>();
    private DatabaseHelper databaseHelper;
    private SessionAdapter adapter;
    private ActivityResultLauncher<Intent> sessionFormLauncher;
    private Event selectedEvent;
    private int eventId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminAccess.requireAuthorized(this)) {
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_session_list);

        View rootView = findViewById(R.id.sessionListRoot);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left + 20, systemBars.top + 20,
                    systemBars.right + 20, systemBars.bottom + 20);
            return insets;
        });

        eventId = getIntent().getIntExtra(EXTRA_EVENT_ID, -1);
        databaseHelper = new DatabaseHelper(this);
        try {
            selectedEvent = eventId >= 0 ? databaseHelper.getEventById(eventId) : null;
        } catch (SQLiteException exception) {
            Toast.makeText(this, R.string.session_database_load_error, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (selectedEvent == null) {
            Toast.makeText(this, R.string.session_event_not_found, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        TextView eventName = findViewById(R.id.textSessionListEventName);
        eventName.setText(getString(R.string.sessions_for_event, selectedEvent.getName()));
        TextView eventDate = findViewById(R.id.textSessionListEventDate);
        eventDate.setText(getString(R.string.event_date_format, selectedEvent.getDate()));
        EditText searchInput = findViewById(R.id.editSessionSearch);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                applySessionFilter(searchInput.getText().toString());
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        });

        RecyclerView recyclerView = findViewById(R.id.sessionRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SessionAdapter(sessions, new SessionAdapter.OnSessionActionListener() {
            @Override
            public void onEditClick(Session session) {
                openSessionForm(session.getId());
            }

            @Override
            public void onDeleteClick(Session session) {
                confirmDelete(session);
            }

            @Override
            public void onQrCodeClick(Session session) {
                showSessionQrCode(session);
            }
        });
        recyclerView.setAdapter(adapter);

        sessionFormLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        reloadSessions();
                    }
                }
        );

        Button addButton = findViewById(R.id.buttonAddSession);
        addButton.setOnClickListener(v -> openSessionForm(-1));
        findViewById(R.id.buttonExportSchedule).setOnClickListener(v -> shareScheduleCsv());
        findViewById(R.id.buttonBackFromSessions).setOnClickListener(v -> finish());
        reloadSessions();
    }

    private void showSessionQrCode(Session session) {
        String content = getString(R.string.session_qr_content,
                selectedEvent.getName(),
                selectedEvent.getDate(),
                session.getName(),
                session.getTime(),
                session.getType(),
                session.getSpeaker(),
                session.getRoom(),
                session.getDescription());
        try {
            BitMatrix matrix = new QRCodeWriter().encode(
                    content, BarcodeFormat.QR_CODE, 600, 600);
            Bitmap qrBitmap = Bitmap.createBitmap(600, 600, Bitmap.Config.RGB_565);
            for (int x = 0; x < 600; x++) {
                for (int y = 0; y < 600; y++) {
                    qrBitmap.setPixel(x, y, matrix.get(x, y)
                            ? android.graphics.Color.BLACK
                            : android.graphics.Color.WHITE);
                }
            }

            ImageView image = new ImageView(this);
            image.setImageBitmap(qrBitmap);
            image.setAdjustViewBounds(true);
            image.setPadding(24, 24, 24, 24);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.qr_code_title)
                    .setView(image)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        } catch (WriterException exception) {
            Toast.makeText(this, R.string.qr_code_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void shareScheduleCsv() {
        try {
            ArrayList<Session> savedSessions = databaseHelper.getSessionsForEvent(eventId);
            String csv = ScheduleCsv.build(selectedEvent, savedSessions);
            File exportDirectory = new File(getCacheDir(), "exports");
            if (!exportDirectory.exists() && !exportDirectory.mkdirs()) {
                throw new IOException("Could not create the export folder.");
            }
            File csvFile = new File(exportDirectory, "event_schedule_" + eventId + ".csv");
            try (OutputStreamWriter writer = new OutputStreamWriter(
                    new FileOutputStream(csvFile), StandardCharsets.UTF_8)) {
                writer.write(csv);
            }

            Uri fileUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", csvFile);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/csv");
            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(
                    shareIntent, getString(R.string.csv_share_title)));
            Toast.makeText(this, R.string.csv_export_ready, Toast.LENGTH_SHORT).show();
        } catch (SQLiteException | IOException exception) {
            Toast.makeText(this, R.string.csv_export_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void openSessionForm(int sessionId) {
        Intent intent = new Intent(this, AddSessionActivity.class);
        intent.putExtra(AddSessionActivity.EXTRA_EVENT_ID, eventId);
        intent.putExtra(AddSessionActivity.EXTRA_SESSION_ID, sessionId);
        sessionFormLauncher.launch(intent);
    }

    private void confirmDelete(Session session) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_session_title)
                .setMessage(getString(R.string.confirm_delete_session, session.getName()))
                .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                .setPositiveButton(R.string.delete_button, (dialog, which) -> deleteSession(session))
                .show();
    }

    private void deleteSession(Session session) {
        try {
            int deletedRows = databaseHelper.deleteSession(session.getId());
            if (deletedRows > 0) {
                reloadSessions();
                Toast.makeText(this, R.string.session_deleted, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.session_delete_failed, Toast.LENGTH_LONG).show();
            }
        } catch (SQLiteException exception) {
            Toast.makeText(this, R.string.session_database_delete_error, Toast.LENGTH_LONG).show();
        }
    }

    private void reloadSessions() {
        try {
            ArrayList<Session> savedSessions = databaseHelper.getSessionsForEvent(eventId);
            allSessions.clear();
            allSessions.addAll(savedSessions);
            EditText searchInput = findViewById(R.id.editSessionSearch);
            applySessionFilter(searchInput.getText().toString());
            TextView sessionCount = findViewById(R.id.textSessionListCount);
            sessionCount.setText(getString(
                    R.string.sessions_count_format,
                    databaseHelper.getSessionCountForEvent(eventId)
            ));
        } catch (SQLiteException exception) {
            Toast.makeText(this, R.string.session_database_load_error, Toast.LENGTH_LONG).show();
        }
    }

    private void applySessionFilter(String searchText) {
        sessions.clear();
        sessions.addAll(filterSessions(allSessions, searchText));
        adapter.notifyDataSetChanged();

        TextView emptyState = findViewById(R.id.textEmptySessions);
        emptyState.setVisibility(sessions.isEmpty() ? View.VISIBLE : View.GONE);
        emptyState.setText(allSessions.isEmpty()
                ? R.string.empty_sessions : R.string.no_matching_sessions);
    }

    static ArrayList<Session> filterSessions(ArrayList<Session> sourceSessions,
                                             String searchText) {
        ArrayList<Session> filteredSessions = new ArrayList<>();
        String keyword = searchText == null
                ? "" : searchText.trim().toLowerCase(Locale.ROOT);
        for (Session session : sourceSessions) {
            if (keyword.isEmpty()
                    || session.getName().toLowerCase(Locale.ROOT).contains(keyword)
                    || session.getDescription().toLowerCase(Locale.ROOT).contains(keyword)) {
                filteredSessions.add(session);
            }
        }
        return filteredSessions;
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }
}
