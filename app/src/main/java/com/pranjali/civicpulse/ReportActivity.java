package com.pranjali.civicpulse;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReportActivity extends AppCompatActivity {
    File selectedPhotoFile;
    private final ExecutorService aiExecutor =
            Executors.newSingleThreadExecutor();

    Spinner spinnerCategory;
    View cardUploadPhoto;
    ImageView ivIssuePhoto;
    Button btnLocation, btnSubmitReport;
    TextView tvLocationResult;
    EditText etDescription;

    LocationManager locationManager;
    LocationListener locationListener;

    DatabaseReference reportsReference;

    double latitude = 0;
    double longitude = 0;

    boolean locationCaptured = false;

    private static final float DUPLICATE_DISTANCE_METRES = 50f;

    ActivityResultLauncher<String> photoPickerLauncher;
    ActivityResultLauncher<String[]> locationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        spinnerCategory = findViewById(R.id.spinnerCategory);
        cardUploadPhoto = findViewById(R.id.cardUploadPhoto);
        ivIssuePhoto = findViewById(R.id.ivIssuePhoto);
        btnLocation = findViewById(R.id.btnLocation);
        btnSubmitReport = findViewById(R.id.btnSubmitReport);
        tvLocationResult = findViewById(R.id.tvLocationResult);
        etDescription = findViewById(R.id.etDescription);

        locationManager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        reportsReference = FirebaseDatabase.getInstance(
                "https://fir-hackathon-project-7221c-default-rtdb.firebaseio.com/"
        ).getReference("reports");

        String[] categories = {
                "Select an issue",
                "Pothole",
                "Garbage",
                "Waterlogging",
                "Broken Streetlight",
                "Open Manhole",
                "Road Damage",
                "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCategory.setAdapter(adapter);

        photoPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {

                        try {
                            selectedPhotoFile = copyPhotoToCache(uri);

                            ivIssuePhoto.setImageURI(uri);
                            ivIssuePhoto.setVisibility(View.VISIBLE);

                            Toast.makeText(this,
                                    "Photo selected successfully!",
                                    Toast.LENGTH_SHORT).show();

                            runAiDetection(selectedPhotoFile);

                        } catch (IOException e) {

                            selectedPhotoFile = null;

                            Toast.makeText(this,
                                    "Unable to save photo: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                }
        );

        cardUploadPhoto.setOnClickListener(v ->
                photoPickerLauncher.launch("image/*")
        );

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    boolean granted =
                            Boolean.TRUE.equals(result.get(
                                    Manifest.permission.ACCESS_FINE_LOCATION))
                                    || Boolean.TRUE.equals(result.get(
                                    Manifest.permission.ACCESS_COARSE_LOCATION));

                    if (granted) {
                        captureLocation();
                    } else {
                        Toast.makeText(this,
                                "Location permission is required.",
                                Toast.LENGTH_LONG).show();
                    }
                }
        );

        btnLocation.setOnClickListener(v -> checkLocationPermission());

        btnSubmitReport.setOnClickListener(v -> submitReport());
    }

    private void checkLocationPermission() {

        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (fineGranted || coarseGranted) {
            captureLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void captureLocation() {

        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            return;
        }

        try {

            if (locationListener != null) {
                locationManager.removeUpdates(locationListener);
            }

            locationCaptured = false;
            tvLocationResult.setText("Getting your location...");

            locationListener = location -> {

                latitude = location.getLatitude();
                longitude = location.getLongitude();
                locationCaptured = true;

                tvLocationResult.setText(
                        "Location captured successfully!\n\n" +
                                "Latitude: " + latitude +
                                "\nLongitude: " + longitude
                );

                locationManager.removeUpdates(locationListener);
                locationListener = null;

                Toast.makeText(this,
                        "Location captured!",
                        Toast.LENGTH_SHORT).show();
            };

            boolean requested = false;

            if (locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER)) {

                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        1000,
                        0,
                        locationListener,
                        Looper.getMainLooper()
                );

                requested = true;
            }

            if (locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER)) {

                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        1000,
                        0,
                        locationListener,
                        Looper.getMainLooper()
                );

                requested = true;
            }

            if (!requested) {
                tvLocationResult.setText(
                        "Please enable device location."
                );
            }

        } catch (SecurityException e) {
            tvLocationResult.setText("Location permission required.");
        }
    }

    private File copyPhotoToCache(Uri uri) throws IOException {

        File photoDirectory = new File(
                getCacheDir(),
                "civicpulse_photos"
        );

        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            throw new IOException("Could not create photo folder.");
        }

        File photoFile = new File(
                photoDirectory,
                "pothole_" + System.currentTimeMillis() + ".img"
        );

        try (
                InputStream inputStream =
                        getContentResolver().openInputStream(uri);

                FileOutputStream outputStream =
                        new FileOutputStream(photoFile)
        ) {

            if (inputStream == null) {
                throw new IOException("Could not read selected image.");
            }

            byte[] buffer = new byte[8192];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            outputStream.flush();
        }

        return photoFile;
    }

    private void runAiDetection(File photoFile) {

        Toast.makeText(this,
                "AI is checking your image...",
                Toast.LENGTH_SHORT).show();

        aiExecutor.execute(() -> {

            PotholeDetector detector = null;
            Bitmap bitmap = null;

            try {
                bitmap = BitmapFactory.decodeFile(
                        photoFile.getAbsolutePath()
                );

                if (bitmap == null) {
                    throw new IOException("Unable to decode image.");
                }

                detector = new PotholeDetector(this);

                PotholeDetector.DetectionResult result =
                        detector.detect(bitmap);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    String message;

                    if (result.detected) {

                        message = result.label +
                                " detected (" +
                                String.format("%.1f",
                                        result.confidence * 100) +
                                "% confidence)";

                    } else {

                        message = "No pothole or manhole detected.";
                    }

                    Toast.makeText(this,
                            "AI Result: " + message,
                            Toast.LENGTH_LONG).show();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this,
                                "AI detection failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });

            } finally {

                if (bitmap != null) {
                    bitmap.recycle();
                }

                if (detector != null) {
                    detector.close();
                }
            }
        });
    }

    private void submitReport() {

        String category = spinnerCategory.getSelectedItem().toString();
        String description = etDescription.getText().toString().trim();

        if (spinnerCategory.getSelectedItemPosition() == 0) {
            Toast.makeText(this,
                    "Please select an issue category.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (description.isEmpty()) {
            etDescription.setError("Please describe the issue.");
            etDescription.requestFocus();
            return;
        }

        if (!locationCaptured) {
            Toast.makeText(this,
                    "Please capture your location first.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this,
                    "Please login again.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        btnSubmitReport.setEnabled(false);
        btnSubmitReport.setText("Checking nearby reports...");

        checkForDuplicate(category, description);
    }

    private void checkForDuplicate(String category, String description) {

        reportsReference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        String duplicateId = null;
                        float[] distance = new float[1];

                        for (DataSnapshot reportSnapshot :
                                snapshot.getChildren()) {

                            String existingCategory =
                                    reportSnapshot.child("category")
                                            .getValue(String.class);

                            Double existingLat =
                                    reportSnapshot.child("latitude")
                                            .getValue(Double.class);

                            Double existingLng =
                                    reportSnapshot.child("longitude")
                                            .getValue(Double.class);

                            if (existingCategory == null ||
                                    existingLat == null ||
                                    existingLng == null) {
                                continue;
                            }

                            if (!category.equalsIgnoreCase(existingCategory)) {
                                continue;
                            }

                            Location.distanceBetween(
                                    latitude,
                                    longitude,
                                    existingLat,
                                    existingLng,
                                    distance
                            );

                            if (distance[0] <= DUPLICATE_DISTANCE_METRES) {
                                duplicateId = reportSnapshot.getKey();
                                break;
                            }
                        }

                        if (duplicateId != null) {
                            showDuplicateWarning(
                                    category,
                                    description,
                                    duplicateId,
                                    distance[0]
                            );
                        } else {
                            saveReport(category, description, false, null);
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {

                        btnSubmitReport.setEnabled(true);
                        btnSubmitReport.setText("Submit Report");

                        Toast.makeText(ReportActivity.this,
                                "Could not check nearby reports: " +
                                        error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void showDuplicateWarning(
            String category,
            String description,
            String duplicateId,
            float distance
    ) {

        btnSubmitReport.setEnabled(true);
        btnSubmitReport.setText("Submit Report");

        new AlertDialog.Builder(this)
                .setTitle("Possible Duplicate Found")
                .setMessage(
                        "A similar " + category.toLowerCase() +
                                " report already exists approximately " +
                                Math.round(distance) +
                                " metres away.\n\n" +
                                "Your report can still be submitted. " +
                                "Would you like to continue?"
                )
                .setPositiveButton("Submit Anyway", (dialog, which) ->
                        saveReport(category, description, true, duplicateId)
                )
                .setNegativeButton("Cancel", (dialog, which) ->
                        dialog.dismiss()
                )
                .show();
    }

    private void saveReport(
            String category,
            String description,
            boolean possibleDuplicate,
            String duplicateReportId
    ) {

        String userId = FirebaseAuth.getInstance()
                .getCurrentUser()
                .getUid();

        btnSubmitReport.setEnabled(false);
        btnSubmitReport.setText("Submitting...");

        Map<String, Object> report = new HashMap<>();

        report.put("category", category);
        report.put("description", description);
        report.put("latitude", latitude);
        report.put("longitude", longitude);
        report.put("status", "Pending");
        report.put("createdAt", ServerValue.TIMESTAMP);
        report.put("userId", userId);
        report.put("possibleDuplicate", possibleDuplicate);

        if (duplicateReportId != null) {
            report.put("duplicateReportId", duplicateReportId);
        }

        DatabaseReference newReport = reportsReference.push();

        newReport.setValue(report)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(this,
                            possibleDuplicate
                                    ? "Report submitted with duplicate warning!"
                                    : "Report submitted successfully!",
                            Toast.LENGTH_LONG).show();

                    finish();
                })
                .addOnFailureListener(e -> {

                    btnSubmitReport.setEnabled(true);
                    btnSubmitReport.setText("Submit Report");

                    Toast.makeText(this,
                            "Submission failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        aiExecutor.shutdown();

        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
        }
    }
}
