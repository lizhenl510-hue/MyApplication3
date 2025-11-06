package com.example.myapplication3;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import android.content.Context;

@Database(entities = {Patient.class, Appointment.class}, version = 12, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract PatientDao patientDao();
    public abstract AppointmentDao appointmentDao(); // 新增

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "patient_database")
                            .allowMainThreadQueries()
                            .fallbackToDestructiveMigration() // 注意：这会清空数据，生产环境需要迁移策略
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}