# Disaster Quick Response App

A comprehensive emergency response application for Android that connects civilians in disaster situations with registered emergency responders.

## Project Overview

The Disaster Quick Response App (DQRA) facilitates rapid communication between:
- **Civilians/Help Requesters** - People who need emergency assistance during disaster incidents
- **Emergency Responders** - Registered rescue personnel who respond to emergency calls

## Key Features

### For Civilians
- Request emergency help with automatic location detection
- Offline mode for areas with poor connectivity
- Find emergency contact numbers by municipality
- Submit detailed emergency reports with photo evidence

### For Responders
- Receive real-time emergency alerts
- View incident details and location
- Navigate to emergency sites with optimal routing
- Update incident status and add notes
- Coordinate with other responders

## Technical Details

- **Platform**: Android (Kotlin)
- **Database**: Firebase Firestore
- **Authentication**: Firebase Auth
- **Storage**: Firebase Cloud Storage
- **Messaging**: Firebase Cloud Messaging
- **Maps**: Google Maps API

## Getting Started

1. Clone this repository
2. Open the project in Android Studio
3. Connect the app to your Firebase project:
   - Create a project in the [Firebase Console](https://console.firebase.google.com/)
   - Add an Android app with package name "com.example.disasterquickresponse"
   - Download the google-services.json file and place it in the app/ directory
   - Follow the setup instructions in the Firebase console
4. Get a Google Maps API key and add it to the strings.xml file
5. Build and run the app

## Project Structure

- **model/**: Data models for the application (User, Emergency, Municipality)
- **auth/**: Authentication-related activities (Login, Register)
- **civilian/**: Activities for the civilian side of the application
- **responder/**: Activities for the responder side of the application
- **utils/**: Utility classes (Firebase, Location, SMS)
- **services/**: Background services (Location, Alert)
- **receivers/**: Broadcast receivers (SMS)

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Acknowledgments

* Developed as part of the emergency response application initiative
* Special thanks to all emergency responders and their dedicated service