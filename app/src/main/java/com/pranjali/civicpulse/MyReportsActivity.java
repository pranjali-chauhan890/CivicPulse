package com.pranjali.civicpulse;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MyReportsActivity extends AppCompatActivity {

    LinearLayout layoutReports;
    TextView tvReportCount, tvEmptyReports;

    DatabaseReference reportsReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reports);

        layoutReports = findViewById(R.id.layoutReports);
        tvReportCount = findViewById(R.id.tvReportCount);
        tvEmptyReports = findViewById(R.id.tvEmptyReports);

        reportsReference = FirebaseDatabase.getInstance(
                "https://fir-hackathon-project-7221c-default-rtdb.firebaseio.com/"
        ).getReference("reports");

        loadReports();
    }

    private void loadReports() {

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            tvEmptyReports.setVisibility(View.VISIBLE);
            tvEmptyReports.setText("Please login to view your reports.");
            return;
        }

        String userId = FirebaseAuth.getInstance()
                .getCurrentUser()
                .getUid();

        reportsReference.orderByChild("userId")
                .equalTo(userId)
                .addValueEventListener(new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        layoutReports.removeAllViews();

                        int count = (int) snapshot.getChildrenCount();

                        tvReportCount.setText("Your submissions (" + count + ")");

                        if (!snapshot.exists()) {
                            tvEmptyReports.setVisibility(View.VISIBLE);
                            tvEmptyReports.setText("No reports submitted yet.");
                            return;
                        }

                        tvEmptyReports.setVisibility(View.GONE);

                        for (DataSnapshot report : snapshot.getChildren()) {

                            String category = report.child("category")
                                    .getValue(String.class);

                            String description = report.child("description")
                                    .getValue(String.class);

                            String status = report.child("status")
                                    .getValue(String.class);

                            Double latitude = report.child("latitude")
                                    .getValue(Double.class);

                            Double longitude = report.child("longitude")
                                    .getValue(Double.class);

                            Long createdAt = report.child("createdAt")
                                    .getValue(Long.class);

                            Boolean duplicateValue = report.child("possibleDuplicate")
                                    .getValue(Boolean.class);

                            boolean possibleDuplicate =
                                    Boolean.TRUE.equals(duplicateValue);

                            String duplicateReportId =
                                    report.child("duplicateReportId")
                                            .getValue(String.class);

                            addReportCard(
                                    category,
                                    description,
                                    status,
                                    latitude,
                                    longitude,
                                    createdAt,
                                    possibleDuplicate,
                                    duplicateReportId
                            );
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        tvEmptyReports.setVisibility(View.VISIBLE);
                        tvEmptyReports.setText(
                                "Unable to load reports: " + error.getMessage()
                        );
                    }
                });
    }

    private void addReportCard(
            String category,
            String description,
            String status,
            Double latitude,
            Double longitude,
            Long createdAt,
            boolean possibleDuplicate,
            String duplicateReportId
    ) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(24, 24, 24, 24);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, 20);
        card.setLayoutParams(cardParams);

        android.graphics.drawable.GradientDrawable background =
                new android.graphics.drawable.GradientDrawable();

        background.setColor(android.graphics.Color.WHITE);
        background.setCornerRadius(dp(24));
        background.setStroke(
                dp(1),
                android.graphics.Color.parseColor("#E1A9AB")
        );

        card.setBackground(background);
        card.setElevation(dp(4));

        // Category
        TextView tvCategory = createText(
                category != null ? category : "Civic Issue",
                "#312C51", 20, true
        );

        card.addView(tvCategory);

        // Status badge
        TextView tvStatus = createBadge(
                "Status: " + (status != null ? status : "Pending"),
                "#F0C38E",
                "#312C51"
        );

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        statusParams.setMargins(0, dp(14), 0, dp(10));
        tvStatus.setLayoutParams(statusParams);

        card.addView(tvStatus);

        // Duplicate indicator
        if (possibleDuplicate) {

            TextView tvDuplicate = createBadge(
                    "⚠ Possible Duplicate",
                    "#E1A9AB",
                    "#312C51"
            );

            LinearLayout.LayoutParams duplicateParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            duplicateParams.setMargins(0, 0, 0, dp(12));
            tvDuplicate.setLayoutParams(duplicateParams);

            card.addView(tvDuplicate);

            if (duplicateReportId != null &&
                    !duplicateReportId.isEmpty()) {

                TextView tvLinkedReport = createText(
                        "Linked report ID: " + duplicateReportId,
                        "#48426D", 12, false
                );

                tvLinkedReport.setPadding(0, 0, 0, dp(12));
                card.addView(tvLinkedReport);
            }
        }

        // Description
        TextView tvDescription = createText(
                description != null ? description : "No description",
                "#777386", 14, false
        );

        card.addView(tvDescription);

        // Location
        if (latitude != null && longitude != null) {

            TextView tvLocation = createText(
                    String.format(
                            Locale.getDefault(),
                            "Location: %.5f, %.5f",
                            latitude,
                            longitude
                    ),
                    "#48426D", 13, false
            );

            tvLocation.setPadding(0, dp(14), 0, 0);
            card.addView(tvLocation);
        }

        // Submission date
        if (createdAt != null) {

            String date = new SimpleDateFormat(
                    "dd MMM yyyy, hh:mm a",
                    Locale.getDefault()
            ).format(new Date(createdAt));

            TextView tvDate = createText(
                    "Submitted: " + date,
                    "#777386", 12, false
            );

            tvDate.setPadding(0, dp(12), 0, 0);
            card.addView(tvDate);
        }

        layoutReports.addView(card);
    }

    private TextView createBadge(
            String value,
            String backgroundColor,
            String textColor
    ) {

        TextView textView = createText(
                value, textColor, 12, true
        );

        textView.setPadding(
                dp(12), dp(8), dp(12), dp(8)
        );

        android.graphics.drawable.GradientDrawable badgeBackground =
                new android.graphics.drawable.GradientDrawable();

        badgeBackground.setColor(
                android.graphics.Color.parseColor(backgroundColor)
        );

        badgeBackground.setCornerRadius(dp(30));

        textView.setBackground(badgeBackground);

        return textView;
    }

    private TextView createText(
            String value,
            String color,
            int size,
            boolean bold
    ) {

        TextView textView = new TextView(this);

        textView.setText(value);
        textView.setTextColor(
                android.graphics.Color.parseColor(color)
        );
        textView.setTextSize(size);

        if (bold) {
            textView.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
        }

        return textView;
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }
}
