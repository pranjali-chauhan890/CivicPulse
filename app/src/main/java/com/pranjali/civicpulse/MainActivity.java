package com.pranjali.civicpulse;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        Button btnReport = findViewById(R.id.btnReport);
        Button btnReports = findViewById(R.id.btnReports);
        Button btnMap = findViewById(R.id.btnMap);
        Button btnLogout = findViewById(R.id.btnLogout);

        Button btnAnalytics = findViewById(R.id.btnAnalytics);

        btnAnalytics.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    HotspotAnalyticsActivity.class
            );
            startActivity(intent);
        });


        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();

            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        btnReport.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ReportActivity.class);
            startActivity(intent);
        });

        btnReports.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, MyReportsActivity.class);
            startActivity(intent);
        });

        btnMap.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProblemMapActivity.class);
            startActivity(intent);
        });
    }
}