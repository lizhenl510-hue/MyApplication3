package com.example.myapplication3;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.AppointmentViewHolder> {

    private List<Appointment> appointments;
    private OnItemClickListener listener;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    public interface OnItemClickListener {
        void onItemClick(Appointment appointment);
        void onStatusClick(Appointment appointment);
        void onEditClick(Appointment appointment);
        void onCallClick(Appointment appointment);
    }

    public AppointmentAdapter(List<Appointment> appointments, OnItemClickListener listener) {
        this.appointments = appointments;
        this.listener = listener;
    }

    public void updateAppointments(List<Appointment> appointments) {
        this.appointments = appointments;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AppointmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_appointment, parent, false);
        return new AppointmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AppointmentViewHolder holder, int position) {
        Appointment appointment = appointments.get(position);
        holder.bind(appointment, listener);
    }

    @Override
    public int getItemCount() {
        return appointments.size();
    }

    static class AppointmentViewHolder extends RecyclerView.ViewHolder {
        private TextView textPatientName;
        private TextView textPatientPhone;
        private TextView textAppointmentTime;
        private TextView textTreatmentType;
        private TextView textStatus;
        private TextView textNotes;
        private Button btnEdit;
        private Button btnCall;

        public AppointmentViewHolder(@NonNull View itemView) {
            super(itemView);
            textPatientName = itemView.findViewById(R.id.textPatientName);
            textPatientPhone = itemView.findViewById(R.id.textPatientPhone);
            textAppointmentTime = itemView.findViewById(R.id.textAppointmentTime);
            textTreatmentType = itemView.findViewById(R.id.textTreatmentType);
            textStatus = itemView.findViewById(R.id.textStatus);
            textNotes = itemView.findViewById(R.id.textNotes);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnCall = itemView.findViewById(R.id.btnCall);
        }

        public void bind(final Appointment appointment, final OnItemClickListener listener) {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

            textPatientName.setText(appointment.getPatientName());
            textPatientPhone.setText(appointment.getPatientPhone());
            textAppointmentTime.setText("📅 " + dateFormat.format(appointment.getAppointmentDate()));
            textTreatmentType.setText("🦷 " + (appointment.getTreatmentType() != null ? appointment.getTreatmentType() : "未指定"));
            textStatus.setText(appointment.getStatusDisplay());
            textStatus.setBackgroundColor(appointment.getStatusColor());
            textStatus.setTextColor(Color.WHITE);

            if (appointment.getNotes() != null && !appointment.getNotes().isEmpty()) {
                textNotes.setText("📝 " + appointment.getNotes());
                textNotes.setVisibility(View.VISIBLE);
            } else {
                textNotes.setVisibility(View.GONE);
            }

            // 设置点击事件
            itemView.setOnClickListener(v -> listener.onItemClick(appointment));
            textStatus.setOnClickListener(v -> listener.onStatusClick(appointment));
            btnEdit.setOnClickListener(v -> listener.onEditClick(appointment));
            btnCall.setOnClickListener(v -> listener.onCallClick(appointment));
        }
    }
}