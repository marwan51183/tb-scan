# TB Scan

**TB Scan** is a preliminary respiratory health and tuberculosis (TB) screening prototype that combines cough audio recording/quality checks with a 5-item clinical symptom questionnaire to estimate risk level and guide users toward appropriate follow-up, reminders, chest care centers, and preliminary AI-assisted guidance.

> **Medical Disclaimer:** TB Scan is a preliminary screening support tool and does **not** replace a licensed physician, clinical diagnosis, or laboratory testing.

## Key Features
* **Bilingual & Adaptive UI:** Supports Arabic (RTL) and English (LTR) switching, along with Automatic, Light, and Dark themes.
* **Cough Audio Capture & Local Quality Check:** Records cough audio and evaluates sample quality (duration, signal level, and background noise).
* **Clinical Symptom Assessment:** Evaluates 5 core symptoms (persistent cough > 2 weeks, fever, night sweats, unexplained weight/appetite loss, and prior TB contact) plus optional age and sex.
* **Dual Analysis Mode:** Supports a **Temporary Simulation Mode** for immediate end-to-end testing as well as a **Direct Model (`VeriCough V6`)** endpoint option.
* **Structured Results & Action Shortcuts:** Displays risk level, reference ID, contributing factors, next-step guidance, follow-up/medication reminders, chest hospitals & emergency numbers, and an AI medical consultation chat (`Gemini`).

## Tools & Technologies
* **Application & Logic:** Built and structured around Flutter / Dart workflows and Python-based analysis logic, developed using VS Code and assisted by AI development tools (`Google AI Studio` and `Gemini`).
* **Local Persistence:** Stores scan history, reminders, and user preferences locally.

## How to Test Quickly
1. Open the app/prototype and accept the **Medical Disclaimer**.
2. Keep **Temporary Simulation Mode** enabled if you want instant testing without waiting for an external model server.
3. Start a scan, record a cough sample or select symptoms, and run the analysis to view the report, reminders, chest centers, and consultation screen.
