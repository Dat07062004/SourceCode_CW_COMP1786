package com.example.eventmanager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Map;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    private final ArrayList<Event> events;
    private final Map<Integer, Integer> sessionCounts;
    private final OnEventActionListener eventActionListener;

    public interface OnEventActionListener {
        void onEditClick(Event event);
        void onDeleteClick(Event event);
        void onDetailsClick(Event event);
    }

    public EventAdapter(ArrayList<Event> events, Map<Integer, Integer> sessionCounts,
                        OnEventActionListener eventActionListener) {
        this.events = events;
        this.sessionCounts = sessionCounts;
        this.eventActionListener = eventActionListener;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event event = events.get(position);
        holder.name.setText(event.getName());
        holder.type.setText(event.getType());
        holder.date.setText(holder.itemView.getContext().getString(R.string.event_date_format, event.getDate()));
        holder.location.setText(holder.itemView.getContext().getString(R.string.event_location_format, event.getLocation()));
        holder.organiser.setText(holder.itemView.getContext().getString(R.string.event_organiser_format, event.getOrganiser()));
        setOptionalText(holder.description, R.string.event_description_format, event.getDescription());
        setOptionalText(holder.contactEmail, R.string.event_contact_email_format, event.getContactEmail());
        setOptionalText(holder.contactPhone, R.string.event_contact_phone_format, event.getContactPhone());

        holder.status.setText(holder.itemView.getContext().getString(R.string.event_status_format, event.getStatus()));
        int sessionCount = sessionCounts.containsKey(event.getId())
                ? sessionCounts.get(event.getId()) : 0;
        holder.sessionCount.setText(holder.itemView.getContext().getString(
                R.string.sessions_count_format, sessionCount));
        if ("Completed".equals(event.getStatus())) {
            holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_completed));
        } else if ("Cancelled".equals(event.getStatus())) {
            holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_cancelled));
        } else {
            holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_upcoming));
        }

        holder.editButton.setOnClickListener(v -> {
            if (eventActionListener != null) {
                eventActionListener.onEditClick(event);
            }
        });
        holder.deleteButton.setOnClickListener(v -> {
            if (eventActionListener != null) {
                eventActionListener.onDeleteClick(event);
            }
        });
        holder.detailsButton.setOnClickListener(v -> {
            if (eventActionListener != null) {
                eventActionListener.onDetailsClick(event);
            }
        });
        holder.itemView.setOnClickListener(v -> {
            if (eventActionListener != null) {
                eventActionListener.onDetailsClick(event);
            }
        });
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    private void setOptionalText(TextView textView, int formatResource, String value) {
        if (value == null || value.trim().isEmpty()) {
            textView.setText("");
            textView.setVisibility(View.GONE);
        } else {
            textView.setText(textView.getContext().getString(formatResource, value));
            textView.setVisibility(View.VISIBLE);
        }
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView type;
        final TextView date;
        final TextView location;
        final TextView organiser;
        final TextView status;
        final TextView sessionCount;
        final TextView description;
        final TextView contactEmail;
        final TextView contactPhone;
        final Button editButton;
        final Button deleteButton;
        final Button detailsButton;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.textEventName);
            type = itemView.findViewById(R.id.textEventType);
            date = itemView.findViewById(R.id.textEventDate);
            location = itemView.findViewById(R.id.textEventLocation);
            organiser = itemView.findViewById(R.id.textEventOrganiser);
            status = itemView.findViewById(R.id.textEventStatus);
            sessionCount = itemView.findViewById(R.id.textEventSessionCount);
            description = itemView.findViewById(R.id.textEventDescription);
            contactEmail = itemView.findViewById(R.id.textEventContactEmail);
            contactPhone = itemView.findViewById(R.id.textEventContactPhone);
            editButton = itemView.findViewById(R.id.buttonEditEvent);
            deleteButton = itemView.findViewById(R.id.buttonDeleteEvent);
            detailsButton = itemView.findViewById(R.id.buttonViewEventDetails);
        }
    }
}
