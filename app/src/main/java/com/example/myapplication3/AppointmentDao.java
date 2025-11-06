package com.example.myapplication3;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface AppointmentDao {

    @Insert
    void insert(Appointment appointment);

    @Update
    void update(Appointment appointment);

    @Delete
    void delete(Appointment appointment);

    @Query("SELECT * FROM appointments ORDER BY appointmentDate DESC")
    List<Appointment> getAllAppointments();

    @Query("SELECT * FROM appointments WHERE patientId = :patientId ORDER BY appointmentDate DESC")
    List<Appointment> getAppointmentsByPatientId(long patientId);

    @Query("SELECT * FROM appointments WHERE status = :status ORDER BY appointmentDate DESC")
    List<Appointment> getAppointmentsByStatus(String status);

    // 修改：使用 Long 类型而不是 Date 类型
    @Query("SELECT * FROM appointments WHERE appointmentDate BETWEEN :startDate AND :endDate ORDER BY appointmentDate")
    List<Appointment> getAppointmentsByDateRange(Long startDate, Long endDate);

    @Query("SELECT * FROM appointments WHERE id = :id")
    Appointment getAppointmentById(long id);

    @Query("DELETE FROM appointments")
    void deleteAllAppointments();

    @Query("SELECT COUNT(*) FROM appointments WHERE status = :status")
    int getAppointmentCountByStatus(String status);

    @Query("SELECT * FROM appointments WHERE patientName LIKE '%' || :query || '%' OR patientPhone LIKE '%' || :query || '%'")
    List<Appointment> searchAppointments(String query);
}