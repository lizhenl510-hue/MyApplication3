package com.example.myapplication3;

import androidx.room.TypeConverter;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.Date;
import java.util.List;

public class MedicalRecordConverter {
    private static Gson gson = new Gson();

    @TypeConverter
    public static List<MedicalRecord> fromString(String value) {
        if (value == null) return null;
        Type listType = new TypeToken<List<MedicalRecord>>() {}.getType();
        return gson.fromJson(value, listType);
    }

    @TypeConverter
    public static String fromList(List<MedicalRecord> list) {
        if (list == null) return null;
        return gson.toJson(list);
    }

    @TypeConverter
    public static Date fromTimestamp(Long value) {
        return value == null ? null : new Date(value);
    }

    @TypeConverter
    public static Long dateToTimestamp(Date date) {
        return date == null ? null : date.getTime();
    }
}