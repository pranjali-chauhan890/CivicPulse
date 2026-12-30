package com.pranjali.civicpulse;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import android.util.Log;

public class PotholeDetector {

    private static final int INPUT_SIZE = 320;
    private static final int NUM_CANDIDATES = 2100;

    private static final float CONFIDENCE_THRESHOLD = 0.35f;
    private static final float IOU_THRESHOLD = 0.45f;

    private Interpreter interpreter;

    public PotholeDetector(Context context) throws IOException {

        MappedByteBuffer modelBuffer = loadModel(context);

        interpreter = new Interpreter(modelBuffer);
    }

    private MappedByteBuffer loadModel(Context context)
            throws IOException {

        AssetFileDescriptor fileDescriptor =
                context.getAssets().openFd("pothole2v.tflite");

        FileInputStream inputStream =
                new FileInputStream(fileDescriptor.getFileDescriptor());

        FileChannel fileChannel = inputStream.getChannel();

        MappedByteBuffer buffer = fileChannel.map(
                FileChannel.MapMode.READ_ONLY,
                fileDescriptor.getStartOffset(),
                fileDescriptor.getDeclaredLength()
        );

        inputStream.close();
        fileDescriptor.close();

        return buffer;
    }

    public DetectionResult detect(Bitmap originalBitmap) {

        Bitmap resizedBitmap = Bitmap.createScaledBitmap(
                originalBitmap,
                INPUT_SIZE,
                INPUT_SIZE,
                true
        );

        ByteBuffer inputBuffer = ByteBuffer.allocateDirect(
                3 * INPUT_SIZE * INPUT_SIZE * 4
        );

        inputBuffer.order(ByteOrder.nativeOrder());

        // RGB input, NCHW format, normalized from 0 to 1

        for (int channel = 0; channel < 3; channel++) {

            for (int y = 0; y < INPUT_SIZE; y++) {

                for (int x = 0; x < INPUT_SIZE; x++) {

                    int pixel = resizedBitmap.getPixel(x, y);

                    int value;

                    if (channel == 0) {
                        value = (pixel >> 16) & 0xFF;
                    } else if (channel == 1) {
                        value = (pixel >> 8) & 0xFF;
                    } else {
                        value = pixel & 0xFF;
                    }

                    inputBuffer.putFloat(value / 255.0f);
                }
            }
        }

        resizedBitmap.recycle();

        float[][][] output =
                new float[1][6][NUM_CANDIDATES];

        interpreter.run(inputBuffer, output);

        float maxPotholeScore = 0f;
        float maxManholeScore = 0f;

        for (int i = 0; i < NUM_CANDIDATES; i++) {
            maxPotholeScore = Math.max(maxPotholeScore, output[0][4][i]);
            maxManholeScore = Math.max(maxManholeScore, output[0][5][i]);
        }

        Log.d("CIVIC_AI", "Max Pothole Score: " + maxPotholeScore);
        Log.d("CIVIC_AI", "Max Manhole Score: " + maxManholeScore);

        List<Box> boxes = new ArrayList<>();

        // Decode YOLO predictions

        for (int i = 0; i < NUM_CANDIDATES; i++) {

            float potholeScore = output[0][4][i];
            float manholeScore = output[0][5][i];

            float confidence = Math.max(
                    potholeScore,
                    manholeScore
            );

            int classId = potholeScore > manholeScore ? 0 : 1;

            if (confidence < CONFIDENCE_THRESHOLD) {
                continue;
            }

            float centerX = output[0][0][i];
            float centerY = output[0][1][i];

            float width = output[0][2][i];
            float height = output[0][3][i];

            float x1 = centerX - width / 2f;
            float y1 = centerY - height / 2f;

            float x2 = centerX + width / 2f;
            float y2 = centerY + height / 2f;

            boxes.add(new Box(
                    x1, y1, x2, y2,
                    confidence,
                    classId
            ));
        }

        // Apply class-wise Non-Maximum Suppression

        List<Box> finalBoxes = applyNms(boxes);

        if (finalBoxes.isEmpty()) {

            return new DetectionResult(
                    false,
                    "No issue detected",
                    0f
            );
        }

        // Select highest-confidence remaining detection

        Box bestBox = finalBoxes.get(0);

        for (Box box : finalBoxes) {

            if (box.confidence > bestBox.confidence) {
                bestBox = box;
            }
        }

        String label = bestBox.classId == 0
                ? "Pothole"
                : "Sewage Manhole";

        return new DetectionResult(
                true,
                label,
                bestBox.confidence
        );
    }

    private List<Box> applyNms(List<Box> boxes) {

        Collections.sort(
                boxes,
                (a, b) -> Float.compare(
                        b.confidence,
                        a.confidence
                )
        );

        List<Box> selected = new ArrayList<>();

        boolean[] active = new boolean[boxes.size()];

        for (int i = 0; i < active.length; i++) {
            active[i] = true;
        }

        for (int i = 0; i < boxes.size(); i++) {

            if (!active[i]) {
                continue;
            }

            Box current = boxes.get(i);

            selected.add(current);

            for (int j = i + 1; j < boxes.size(); j++) {

                if (!active[j]) {
                    continue;
                }

                Box candidate = boxes.get(j);

                // Suppress only boxes of the same class

                if (current.classId == candidate.classId) {

                    float iou = calculateIoU(
                            current,
                            candidate
                    );

                    if (iou > IOU_THRESHOLD) {
                        active[j] = false;
                    }
                }
            }
        }

        return selected;
    }

    private float calculateIoU(Box a, Box b) {

        float x1 = Math.max(a.x1, b.x1);
        float y1 = Math.max(a.y1, b.y1);

        float x2 = Math.min(a.x2, b.x2);
        float y2 = Math.min(a.y2, b.y2);

        float intersectionWidth = Math.max(0f, x2 - x1);
        float intersectionHeight = Math.max(0f, y2 - y1);

        float intersection =
                intersectionWidth * intersectionHeight;

        float areaA = Math.max(0f, a.x2 - a.x1)
                * Math.max(0f, a.y2 - a.y1);

        float areaB = Math.max(0f, b.x2 - b.x1)
                * Math.max(0f, b.y2 - b.y1);

        float union = areaA + areaB - intersection;

        if (union <= 0f) {
            return 0f;
        }

        return intersection / union;
    }

    private static class Box {

        float x1;
        float y1;
        float x2;
        float y2;

        float confidence;
        int classId;

        Box(
                float x1,
                float y1,
                float x2,
                float y2,
                float confidence,
                int classId
        ) {

            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;

            this.confidence = confidence;
            this.classId = classId;
        }
    }

    public static class DetectionResult {

        public final boolean detected;
        public final String label;
        public final float confidence;

        public DetectionResult(
                boolean detected,
                String label,
                float confidence
        ) {

            this.detected = detected;
            this.label = label;
            this.confidence = confidence;
        }
    }

    public void close() {

        if (interpreter != null) {
            interpreter.close();
            interpreter = null;
        }
    }
}
