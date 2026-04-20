package com.example.medicinereminder;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.*;

public class MainActivity extends AppCompatActivity {

    EditText medicineName;
    TimePicker timePicker;
    Button setReminder;
    TextView status;

    ListView medicineList;
    ArrayList<String> listItems;
    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        medicineName = findViewById(R.id.medicineName);
        timePicker = findViewById(R.id.timePicker);
        setReminder = findViewById(R.id.setReminder);
        status = findViewById(R.id.status);

        medicineList = findViewById(R.id.medicineList);
        listItems = new ArrayList<>();

        adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                listItems);

        medicineList.setAdapter(adapter);

        // 🔔 Notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        }

        setReminder.setOnClickListener(v -> {

            String medName = medicineName.getText().toString().trim();

            // ✅ 1. Prevent empty input
            if (medName.isEmpty()) {
                Toast.makeText(this, "Enter medicine name", Toast.LENGTH_SHORT).show();
                return;
            }

            // ✅ 2. TimePicker compatibility (important for some phones)
            int hour, minute;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                hour = timePicker.getHour();
                minute = timePicker.getMinute();
            } else {
                hour = timePicker.getCurrentHour();
                minute = timePicker.getCurrentMinute();
            }

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);

            if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_MONTH, 1);
            }

            Intent intent = new Intent(MainActivity.this, ReminderReceiver.class);
            intent.putExtra("medicine", medName);

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    MainActivity.this,
                    (int) System.currentTimeMillis(),
                    intent,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
            );

            // ✅ 3. Safe AlarmManager handling (fixes Vivo crash)
            AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);

            if (alarmManager == null) {
                Toast.makeText(this, "Alarm not available", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                } else {
                    alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                }
            } catch (SecurityException e) {
                e.printStackTrace();

                // 🔥 fallback (prevents crash)
                alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );

                Toast.makeText(this,
                        "Limited alarm permission on this device",
                        Toast.LENGTH_LONG).show();
            }

            // ✅ 4. Update UI
            listItems.add(medName + " - " + hour + ":" + minute);
            adapter.notifyDataSetChanged();

            status.setText("Reminder set for " + medName);
        });
    }
}