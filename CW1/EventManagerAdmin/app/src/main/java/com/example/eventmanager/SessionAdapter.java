package com.example.eventmanager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.SessionViewHolder> {

    private final ArrayList<Session> sessions;
    private final OnSessionActionListener listener;

    public interface OnSessionActionListener {
        void onEditClick(Session session);
        void onDeleteClick(Session session);
        void onQrCodeClick(Session session);
    }

    public SessionAdapter(ArrayList<Session> sessions, OnSessionActionListener listener) {
        this.sessions = sessions;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_session, parent, false);
        return new SessionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        Session session = sessions.get(position);
        holder.name.setText(session.getName());
        holder.time.setText(holder.itemView.getContext().getString(
                R.string.session_time_format, session.getTime()));
        holder.speaker.setText(holder.itemView.getContext().getString(
                R.string.session_speaker_format,
                optionalValue(holder, session.getSpeaker())));
        holder.room.setText(holder.itemView.getContext().getString(
                R.string.session_room_format,
                optionalValue(holder, session.getRoom())));
        holder.type.setText(holder.itemView.getContext().getString(
                R.string.session_type_format, session.getType()));
        holder.description.setText(holder.itemView.getContext().getString(
                R.string.session_description_format,
                optionalValue(holder, session.getDescription())));

        holder.editButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(session);
            }
        });
        holder.deleteButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(session);
            }
        });
        holder.qrCodeButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQrCodeClick(session);
            }
        });
    }

    @Override
    public int getItemCount() {
        return sessions.size();
    }

    private String optionalValue(SessionViewHolder holder, String value) {
        return value == null || value.trim().isEmpty()
                ? holder.itemView.getContext().getString(R.string.not_provided)
                : value;
    }

    static class SessionViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView time;
        final TextView speaker;
        final TextView room;
        final TextView type;
        final TextView description;
        final Button editButton;
        final Button deleteButton;
        final Button qrCodeButton;

        SessionViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.textSessionName);
            time = itemView.findViewById(R.id.textSessionTime);
            speaker = itemView.findViewById(R.id.textSessionSpeaker);
            room = itemView.findViewById(R.id.textSessionRoom);
            type = itemView.findViewById(R.id.textSessionType);
            description = itemView.findViewById(R.id.textSessionDescription);
            editButton = itemView.findViewById(R.id.buttonEditSession);
            deleteButton = itemView.findViewById(R.id.buttonDeleteSession);
            qrCodeButton = itemView.findViewById(R.id.buttonSessionQr);
        }
    }
}
