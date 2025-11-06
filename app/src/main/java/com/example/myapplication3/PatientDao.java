package com.example.myapplication3;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface PatientDao {

    @Insert
    void insert(Patient patient);

    @Update
    void update(Patient patient);

    @Delete
    void delete(Patient patient);

    @Query("SELECT * FROM patients")
    List<Patient> getAllPatients();

    @Query("SELECT * FROM patients WHERE name LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR idCard LIKE '%' || :query || '%'")
    List<Patient> searchPatients(String query);

    @Query("SELECT * FROM patients WHERE id = :id")
    Patient getPatientById(int id);

    @Query("DELETE FROM patients")
    void deleteAllPatients();
}