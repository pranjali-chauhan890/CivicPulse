package com.pranjali.civicpulse;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class ProblemMapActivity extends AppCompatActivity {

    MapView problemMapView;
    TextView tvMapIssueCount, tvMapStatus;

    DatabaseReference reportsReference;

    private static final float HOTSPOT_RADIUS_METRES = 100f;
    private static final int HOTSPOT_MIN_REPORTS = 3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_problem_map);

        problemMapView = findViewById(R.id.problemMapView);
        tvMapIssueCount = findViewById(R.id.tvMapIssueCount);
        tvMapStatus = findViewById(R.id.tvMapStatus);

        Configuration.getInstance().setUserAgentValue(getPackageName());

        problemMapView.setTileSource(TileSourceFactory.MAPNIK);
        problemMapView.setMultiTouchControls(true);

        problemMapView.getController().setZoom(5.0);
        problemMapView.getController().setCenter(
                new GeoPoint(20.5937, 78.9629)
        );

        reportsReference = FirebaseDatabase.getInstance(
                "https://fir-hackathon-project-7221c-default-rtdb.firebaseio.com/"
        ).getReference("reports");

        loadMapReports();
    }

    private void loadMapReports() {

        reportsReference.addValueEventListener(new ValueEventListener() {

            @Override
            public void onDataChange(DataSnapshot snapshot) {

                problemMapView.getOverlays().clear();

                int totalReports = 0;
                int duplicateReports = 0;
                int hotspotReports = 0;

                boolean firstLocation = true;

                for (DataSnapshot report : snapshot.getChildren()) {

                    Double latitude = report.child("latitude")
                            .getValue(Double.class);

                    Double longitude = report.child("longitude")
                            .getValue(Double.class);

                    String category = report.child("category")
                            .getValue(String.class);

                    String description = report.child("description")
                            .getValue(String.class);

                    String status = report.child("status")
                            .getValue(String.class);

                    String duplicateReportId =
                            report.child("duplicateReportId")
                                    .getValue(String.class);

                    Boolean duplicateValue =
                            report.child("possibleDuplicate")
                                    .getValue(Boolean.class);

                    boolean isDuplicate =
                            Boolean.TRUE.equals(duplicateValue);

                    if (latitude == null || longitude == null) {
                        continue;
                    }

                    boolean isHotspot =
                            isPotentialHotspot(report, snapshot);

                    GeoPoint point = new GeoPoint(latitude, longitude);

                    Marker marker = new Marker(problemMapView);
                    marker.setPosition(point);

                    String issueCategory =
                            category != null ? category : "Civic Issue";

                    if (isHotspot) {
                        marker.setTitle(
                                issueCategory + " - Potential Hotspot"
                        );
                    } else if (isDuplicate) {
                        marker.setTitle(
                                issueCategory + " - Possible Duplicate"
                        );
                    } else {
                        marker.setTitle(issueCategory);
                    }

                    String markerDetails =
                            (description != null
                                    ? description
                                    : "Reported issue")
                                    + "\nStatus: "
                                    + (status != null ? status : "Pending");

                    if (isDuplicate) {

                        markerDetails += "\nPossible duplicate report";

                        if (duplicateReportId != null) {
                            markerDetails +=
                                    "\nLinked report: " + duplicateReportId;
                        }
                    }

                    if (isHotspot) {
                        markerDetails +=
                                "\nPotential Recurring Hotspot";
                    }

                    marker.setSnippet(markerDetails);

                    // Marker colours

                    GradientDrawable markerIcon =
                            new GradientDrawable();

                    markerIcon.setShape(GradientDrawable.OVAL);

                    if (isHotspot) {

                        markerIcon.setColor(
                                Color.parseColor("#48426D")
                        );

                        markerIcon.setStroke(
                                5,
                                Color.parseColor("#F0C38E")
                        );

                        hotspotReports++;

                    } else if (isDuplicate) {

                        markerIcon.setColor(
                                Color.parseColor("#F0C38E")
                        );

                        markerIcon.setStroke(
                                5,
                                Color.parseColor("#D18A45")
                        );

                    } else {

                        markerIcon.setColor(
                                Color.parseColor("#E1A9AB")
                        );

                        markerIcon.setStroke(
                                5,
                                Color.parseColor("#312C51")
                        );
                    }

                    markerIcon.setSize(42, 42);

                    marker.setIcon(markerIcon);

                    marker.setAnchor(
                            Marker.ANCHOR_CENTER,
                            Marker.ANCHOR_CENTER
                    );

                    problemMapView.getOverlays().add(marker);

                    if (firstLocation) {
                        problemMapView.getController().setCenter(point);
                        firstLocation = false;
                    }

                    totalReports++;

                    if (isDuplicate) {
                        duplicateReports++;
                    }
                }

                // Automatically adjust map zoom

                if (totalReports == 1) {

                    problemMapView.getController().setZoom(15.0);

                } else if (totalReports > 1) {

                    problemMapView.post(() -> {
                        problemMapView.zoomToBoundingBox(
                                problemMapView.getBoundingBox(),
                                true,
                                80
                        );
                    });
                }

                // Update report counts

                tvMapIssueCount.setText(
                        totalReports + " reports  •  "
                                + duplicateReports + " possible duplicates"
                                + "  •  " + hotspotReports + " hotspot reports"
                );

                if (totalReports == 0) {

                    tvMapStatus.setText(
                            "No reported issues found yet."
                    );

                } else {

                    tvMapStatus.setText(
                            "Showing " + totalReports
                                    + " civic issues across reported locations."
                    );
                }

                problemMapView.invalidate();
            }

            @Override
            public void onCancelled(DatabaseError error) {

                tvMapStatus.setText(
                        "Unable to load reports: " + error.getMessage()
                );
            }
        });
    }

    // Recurring hotspot detection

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

    @Override
    protected void onResume() {
        super.onResume();
        problemMapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        problemMapView.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        problemMapView.onDetach();
    }
}
