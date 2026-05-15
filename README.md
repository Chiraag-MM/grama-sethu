# Grama-Sethu Android App

Grama-Sethu is a Kotlin Android application for monitoring rural bridge and culvert crossability during monsoon conditions in Karnataka. It turns community reports, live location, camera evidence, and AI-style safety guidance into a simple one-handed mobile experience.

## What Is Implemented

- Splash screen with the supplied Grama-Sethu logo and animated loading ring.
- First-run permission requests for camera, location, and notifications.
- Three-screen onboarding with Skip and arrow navigation.
- Language selection for English or Kannada before registration.
- Optional registration: guests can view the live map during emergencies, while reporting requires a registered profile.
- Responsive Kotlin Android UI using real layout containers so text wraps and scrolls across different phone ratios.
- Live bridge status map surface with bridge icons for Safe, Water Rising, Submerged, and Damaged.
- Karnataka live count cards plus route safety check inputs.
- Count scope picker for all Karnataka, user's live-location area, or selected/search place.
- Fullscreen map toggle and Google Maps-ready integration messaging.
- Nearby reports, bridge detail screen, recent-report photo preview, and AI safety guidance.
- Quick report flow with camera evidence and AI validation.
- Working Alerts tab and Profile tab with stored user details.

## Design System

The app uses the uploaded palette as the product language:

- Primary Navy: `#002B5B`
- Cream Background: `#F8F3E7`
- Safe Green: `#2E7D32`
- Warning Amber: `#F9A825`
- Danger Red: `#C62828`
- Submerged Blue: `#1565C0`

The contrast is intentionally high: navy text on cream for reading, white text on navy/red/green status surfaces, amber only for focused warning actions, and rounded cards with restrained shadows for an elegant government-service feel.

## Completed Architecture

```text
Android App (Kotlin)
  |
  |-- Presentation
  |     |-- Splash
  |     |-- Onboarding
  |     |-- Language Selection
  |     |-- Registration / Guest Access
  |     |-- Bridge Monitor Map
  |     |-- Bridge Details
  |     |-- Quick Report
  |     |-- AI Assistant
  |     |-- Alerts
  |     |-- Profile
  |
  |-- Domain
  |     |-- Bridge status model
  |     |-- Report status model
  |     |-- Safety guidance rules
  |     |-- Proximity warning state
  |
  |-- Device Capabilities
  |     |-- Camera capture intent
  |     |-- Fine/coarse location permissions
  |     |-- Notification permission placeholder
  |
  |-- Future Cloud Layer
        |-- Firebase Auth
        |-- Firestore bridge reports
        |-- Firebase Storage report photos
        |-- FCM monsoon alerts
        |-- Google Maps SDK
        |-- Gemini API safety assistant
```

## Recommended Production Upgrade Path

1. Add `MAPS_API_KEY` and replace the local map panel with Google Maps SDK markers.
2. Persist reports in Firestore with a listener so all users receive updates within the 3-second target.
3. Upload report photos to Firebase Storage and store their URLs in report documents.
4. Connect the AI Assistant screen to Gemini for Kannada and English emergency guidance.
5. Add offline Room cache so recent bridge status remains available without network.
6. Add FCM notifications for submerged bridges within the user's saved village or current radius.

## Live Data Requirements

Real Karnataka-wide bridge status cannot come from Google Maps alone. Production needs:

- Google Maps SDK and Places/Directions APIs for map tiles, place search, and routing.
- A verified bridge inventory dataset with latitude/longitude for rural bridges and culverts.
- A backend such as Firebase Firestore for real-time public reports and live counts.
- A Gemini API key for live AI chat responses instead of the current local guidance prompts.

## Android Studio

Open this folder in Android Studio:

```text
C:\Users\cmmde\OneDrive\Documents\Grama Sethu
```

Then run the `app` configuration. The current version is intentionally dependency-light so it can build without API keys or Firebase setup.
