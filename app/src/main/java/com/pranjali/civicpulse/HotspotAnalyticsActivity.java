package com.pranjali.civicpulse;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class HotspotAnalyticsActivity extends AppCompatActivity {

    TextView tvAnalyticsTotal;
    TextView tvAnalyticsDuplicates;
    TextView tvAnalyticsHotspots;
    TextView tvAnalyticsStatus;

    LinearLayout layoutCategoryBreakdown;

    DatabaseReference reportsReference;

    private static final float HOTSPOT_RADIUS_METRES = 100f;
    private static final int HOTSPOT_MIN_REPORTS = 3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hotspot_analytics);

        tvAnalyticsTotal = findViewById(R.id.tvAnalyticsTotal);
        tvAnalyticsDuplicates = findViewById(R.id.tvAnalyticsDuplicates);
        tvAnalyticsHotspots = findViewById(R.id.tvAnalyticsHotspots);
        tvAnalyticsStatus = findViewById(R.id.tvAnalyticsStatus);

        layoutCategoryBreakdown =
                findViewById(R.id.layoutCategoryBreakdown);

        reportsReference = FirebaseDatabase.getInstance(
                "https://fir-hackathon-project-7221c-default-rtdb.firebaseio.com/"
        ).getReference("reports");

        loadAnalytics();
    }

    private void loadAnalytics() {

        reportsReference.addValueEventListener(new ValueEventListener() {

            @Override
            public void onDataChange(DataSnapshot snapshot) {

                int totalReports = 0;
                int duplicateReports = 0;
                int hotspotReports = 0;

                Map<String, Integer> categoryCounts = new HashMap<>();

                for (DataSnapshot report : snapshot.getChildren()) {

                    Double latitude = report.child("latitude")
                            .getValue(Double.class);

                    Double longitude = report.child("longitude")
                            .getValue(Double.class);

                    String category = report.child("category")
                            .getValue(String.class);

                    if (latitude == null || longitude == null
                            || category == null) {
                        continue;
                    }

                    totalReports++;

                    categoryCounts.put(
                            category,
                            categoryCounts.getOrDefault(category, 0) + 1
                    );

                    Boolean duplicateValue =
                            report.child("possibleDuplicate")
                                    .getValue(Boolean.class);

                    if (Boolean.TRUE.equals(duplicateValue)) {
                        duplicateReports++;
                    }

                    if (isPotentialHotspot(report, snapshot)) {
                        hotspotReports++;
                    }
                }

                tvAnalyticsTotal.setText(String.valueOf(totalReports));

                tvAnalyticsDuplicates.setText(
                        String.valueOf(duplicateReports)
                );

                tvAnalyticsHotspots.setText(
                        String.valueOf(hotspotReports)
                );

                showCategoryBreakdown(categoryCounts, totalReports);

                if (totalReports == 0) {
                    tvAnalyticsStatus.setText(
                            "No civic reports available yet."
                    );
                } else {
                    tvAnalyticsStatus.setText(
                            "Analytics updated from live community reports."
                    );
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {

                tvAnalyticsStatus.setText(
                        "Unable to load analytics: " + error.getMessage()
                );
            }
        });
    }

    private boolean isPotentialHotspot(
            DataSnapshot currentReport,
            DataSnapshot allReports) {

        Double latitude = currentReport.child("latitude")
                .getValue(Double.class);

        Double longitude = currentReport.child("longitude")
                .getValue(Double.class);

        String category = currentReport.child("category")
                .getValue(String.class);

        if (latitude == null || longitude == null || category == null) {
            return false;
        }

        int nearbyReports = 0;

        for (DataSnapshot otherReport : allReports.getChildren()) {

            Double otherLatitude = otherReport.child("latitude")
                    .getValue(Double.class);

            Double otherLongitude = otherReport.child("longitude")
                    .getValue(Double.class);

            String otherCategory = otherReport.child("category")
                    .getValue(String.class);

            if (otherLatitude == null || otherLongitude == null
                    || otherCategory == null) {
                continue;
            }

            if (!category.equalsIgnoreCase(otherCategory)) {
                continue;
            }

            float[] distance = new float[1];

            Location.distanceBetween(
                    latitude,
                    longitude,
                    otherLatitude,
                    otherLongitude,
                    distance
            );

            if (distance[0] <= HOTSPOT_RADIUS_METRES) {
                nearbyReports++;
            }

            if (nearbyReports >= HOTSPOT_MIN_REPORTS) {
                return true;
            }
        }

        return false;
    }

    private void showCategoryBreakdown(
            Map<String, Integer> categoryCounts,
            int totalReports) {

        layoutCategoryBreakdown.removeAllViews();

        if (categoryCounts.isEmpty()) {

            TextView emptyText = new TextView(this);
            emptyText.setText("No category data available yet.");
            emptyText.setTextColor(Color.parseColor("#777386"));
            emptyText.setTextSize(14);
            emptyText.setPadding(0, 16, 0, 8);

            layoutCategoryBreakdown.addView(emptyText);
            return;
        }

        for (Map.Entry<String, Integer> entry :
                categoryCounts.entrySet()) {

            String category = entry.getKey();
            int count = entry.getValue();

            LinearLayout itemLayout = new LinearLayout(this);
            itemLayout.setOrientation(LinearLayout.VERTICAL);

            LinearLayout.LayoutParams itemParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            itemParams.bottomMargin = dp(18);
            itemLayout.setLayoutParams(itemParams);

            LinearLayout heading = new LinearLayout(this);
            heading.setOrientation(LinearLayout.HORIZONTAL);
            heading.setGravity(Gravity.CENTER_VERTICAL);

            TextView categoryName = new TextView(this);
            categoryName.setText(category);
            categoryName.setTextColor(Color.parseColor("#48426D"));
            categoryName.setTextSize(14);
            categoryName.setTypeface(null, android.graphics.Typeface.BOLD);

            LinearLayout.LayoutParams nameParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1
                    );

            categoryName.setLayoutParams(nameParams);

            TextView categoryCount = new TextView(this);
            categoryCount.setText(String.valueOf(count));
            categoryCount.setTextColor(Color.parseColor("#312C51"));
            categoryCount.setTextSize(14);
            categoryCount.setTypeface(null, android.graphics.Typeface.BOLD);

            heading.addView(categoryName);
            heading.addView(categoryCount);

            ProgressBar progressBar = new ProgressBar(
                    this,
                    null,
                    android.R.attr.progressBarStyleHorizontal
            );

            progressBar.setMax(totalReports);
            progressBar.setProgress(count);
            progressBar.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor("#E1A9AB")
                    )
            );

            progressBar.setProgressBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor("#F0EAF0")
                    )
            );

            LinearLayout.LayoutParams progressParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(9)
                    );

            progressParams.topMargin = dp(9);
            progressBar.setLayoutParams(progressParams);

            itemLayout.addView(heading);
            itemLayout.addView(progressBar);

            layoutCategoryBreakdown.addView(itemLayout);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }
}
