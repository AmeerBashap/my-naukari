# Agentic Job Apply AI

A full-stack mobile-ready AI Agent project for automating job applications.

## Tech Stack
- **Frontend:** React.js (Vite), React Router, Axios
- **Mobile:** Capacitor (Android ready)
- **Backend:** Django, Django REST Framework
- **Future:** AI agents, OCR, Playwright, Appium, Android Accessibility Service

## Project Structure
- `frontend/`: React application with Capacitor setup.
- `backend/`: Django project with modular app structure.
  - `jobs/`: Job management and health checks.
  - `ai_agent/`: Future AI logic.
  - `automation/`: Future automation workflows.

## Getting Started

### Backend Setup
1. Navigate to `backend/`.
2. Create a virtual environment: `python -m venv venv`.
3. Activate it: `.\venv\Scripts\activate` (Windows) or `source venv/bin/activate` (Linux/Mac).
4. Install dependencies: `pip install -r requirements.txt`.
5. Run migrations: `python manage.py migrate`.
6. Start server: `python manage.py runserver`.

Health Check: `http://localhost:8000/api/health/`

### Frontend Setup
1. Navigate to `frontend/`.
2. Install dependencies: `npm install`.
3. Start dev server: `npm run dev`.

## Phase 3: Android APK & Naukri Integration
This phase adds a native Android bridge to interact with external apps like Naukri.

### Key Features
- **Custom Native Bridge**: Built with Capacitor to check and launch Android apps.
- **Naukri Integration**: Detects if Naukri is installed and opens it (or redirects to Play Store).
- **Mobile-First UI**: Optimized dashboard for Android devices.

### APK Build Instructions
1. **Prepare Frontend**:
   ```bash
   cd frontend
   npm run build
   npx cap sync
   ```
2. **Build Debug APK**:
   ```bash
   cd android
   ./gradlew assembleDebug
   ```
   The APK will be generated at: `frontend/android/app/build/outputs/apk/debug/app-debug.apk`

3. **Install on Device**:
   Connect your Android phone via USB and run:
   ```bash
   ./gradlew installDebug
   ```

### Troubleshooting
- **Missing Android Studio**: You need Android Studio installed to use the Gradle wrapper (`./gradlew`).
- **Permissions**: Ensure USB Debugging is enabled on your phone.

## Future Roadmap
- Phase 4: AI Workflow Automation (Playwright/Appium)
- Phase 5: Accessibility Service Integration
- Phase 6: OCR & Screen Reading
