# CivicPulse 🏙️
### AI-Powered Urban Problem Intelligence Platform

CivicPulse is an Android-based urban issue reporting and monitoring application designed to help citizens report local infrastructure problems and visualize recurring issue locations.

The project combines **Android development, Firebase, GPS-based reporting, OpenStreetMap and on-device machine learning** to explore a smarter approach to identifying and monitoring urban problems.

## ✨ Features

- **User Authentication:** Register, login, automatic session handling and password reset using Firebase Authentication.
- **Issue Reporting:** Submit reports with a category, description, photograph and GPS location.
- **AI-Based Image Detection (Experimental):** On-device TensorFlow Lite model for pothole and sewage manhole detection.
- **Duplicate Report Detection:** Identify potentially duplicate reports based on issue category and geographical proximity.
- **My Reports:** View reports submitted by the currently logged-in user.
- **Interactive Problem Map:** Visualize reported issues, potential duplicates and possible hotspots.
- **Hotspot Analytics:** View report counts, duplicate counts, category distribution and potential hotspot statistics.

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Java | Android application development |
| XML | User interface design |
| Firebase Authentication | User authentication |
| Firebase Realtime Database | Report metadata storage |
| TensorFlow Lite | On-device image detection |
| OpenStreetMap | Map data |
| OSMDroid | Android map integration |
| Android GPS APIs | Location capture |
| Gradle Kotlin DSL | Build configuration |

## 🧠 AI Integration

CivicPulse uses a TensorFlow Lite model to perform image inference directly on the Android device.

- Model input: 320 × 320 RGB image
- Input tensor: `[1, 3, 320, 320]`
- Output tensor: `[1, 6, 2100]`
- Model format: `.tflite`
- Inference: On-device using TensorFlow Lite Interpreter

**Note:** AI detection is experimental. Detection performance has not yet been independently benchmarked across diverse real-world road conditions. Predictions should not be treated as verified municipal assessments.

## 🗺️ Duplicate Detection & Hotspot Analysis

CivicPulse uses geographical proximity to identify potential duplicate reports.

- Potential duplicates: Same issue category within 50 metres.
- Potential hotspots: Three or more reports of the same category within 100 metres.

These are prototype heuristics, not verified incident clusters. Duplicate reports can influence hotspot counts.

## 🎨 UI Design

The application uses a consistent visual theme with deep purple, muted violet, warm peach, dusty rose and cream colours.

The interface is designed around rounded cards, clear navigation and readable information layouts.

## 🚀 Getting Started

### Prerequisites

- Android Studio
- JDK compatible with the project's Gradle configuration
- Android device or emulator (API 24 or above)
- Firebase account

### Installation

1. Clone this repository:

   ```bash
   git clone https://github.com/pranjali-chauhan890/CivicPulse.git
   ```

2. Open the project in Android Studio.

3. Create your own Firebase project.

4. Register an Android app in Firebase using:

   ```text
   com.pranjali.civicpulse
   ```

5. Enable **Email/Password Authentication** and create a Realtime Database.

6. Download your Firebase `google-services.json` file and place it inside the `app/` directory.

7. Configure the Realtime Database URL in the application code to point to your own database.

8. Sync Gradle and run the application.

**Important:** The Firebase configuration file is intentionally excluded from this public repository. You must configure your own Firebase project before running the app.

## 📁 Project Structure

```text
CivicPulse/
├── app/
│   └── src/
│       └── main/
│           ├── assets/
│           │   └── pothole2v.tflite
│           ├── java/
│           │   └── com/pranjali/civicpulse/
│           ├── res/
│           │   ├── drawable/
│           │   ├── layout/
│           │   └── values/
│           └── AndroidManifest.xml
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 🔒 Current Limitations

- Report photographs are currently stored in the app's local cache; image upload and remote image hosting are not implemented.
- AI predictions require further validation using diverse real-world images.
- Duplicate detection is based on category and GPS distance, not image similarity.
- Hotspot detection currently uses a simple distance-based heuristic.
- A dedicated web-based authority dashboard is planned, not yet implemented.

## 🔮 Future Scope

- Improve AI detection accuracy and evaluate additional models.
- Add image similarity-based duplicate detection.
- Develop a dedicated authority dashboard.
- Introduce area-wise trend analysis and reporting.
- Improve hotspot clustering and prioritization.
- Add more urban issue categories.

## 👩‍💻 Developer

**Pranjali Chauhan**

Computer Engineering Student | Android Developer

- GitHub: https://github.com/pranjali-chauhan890

## 📌 Project Status

**In Development**

CivicPulse is an ongoing project. Features and implementation details may evolve as development continues.
