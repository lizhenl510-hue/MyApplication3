package com.example.myapplication3;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class MedicalRecordAdapter extends RecyclerView.Adapter<MedicalRecordAdapter.MedicalRecordViewHolder> {

    private List<MedicalRecord> medicalRecords;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    public MedicalRecordAdapter(List<MedicalRecord> medicalRecords) {
        this.medicalRecords = medicalRecords;
    }

    @NonNull
    @Override
    public MedicalRecordViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_medical_record, parent, false);
        return new MedicalRecordViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MedicalRecordViewHolder holder, int position) {
        MedicalRecord record = medicalRecords.get(position);
        holder.bind(record);
    }

    @Override
    public int getItemCount() {
        return medicalRecords.size();
    }

    public void updateMedicalRecords(List<MedicalRecord> medicalRecords) {
        this.medicalRecords = medicalRecords;
        notifyDataSetChanged();
    }

    static class MedicalRecordViewHolder extends RecyclerView.ViewHolder {
        private TextView textVisitDate;
        private TextView textCondition;
        private TextView textTreatment;

        public MedicalRecordViewHolder(@NonNull View itemView) {
            super(itemView);
            textVisitDate = itemView.findViewById(R.id.textVisitDate);
            textCondition = itemView.findViewById(R.id.textCondition);
            textTreatment = itemView.findViewById(R.id.textTreatment);
        }

        public void bind(MedicalRecord record) {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            textVisitDate.setText(dateFormat.format(record.getVisitDate()));
            textCondition.setText(record.getCondition());
            textTreatment.setText(record.getTreatment());
        }
    }
}