package com.example.silksense;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class ClimateLog {
    private String batchId;
    private float temperature;
    private float humidity;
    private String status;

    // This tells Firestore to automatically stamp the exact server time when it arrives
    @ServerTimestamp
    private Date timestamp;

    // Required empty constructor for Firebase
    public ClimateLog() {}

    public ClimateLog(String batchId, float temperature, float humidity, String status) {
        this.batchId = batchId;
        this.temperature = temperature;
        this.humidity = humidity;
        this.status = status;
    }

    // Getters
    public String getBatchId() { return batchId; }
    public float getTemperature() { return temperature; }
    public float getHumidity() { return humidity; }
    public String getStatus() { return status; }
    public Date getTimestamp() { return timestamp; }
}