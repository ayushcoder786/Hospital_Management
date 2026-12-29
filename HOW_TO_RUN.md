# How to Run the Hospital Appointment Management System

## One-Command Run (Menu-Driven Program)

Open **PowerShell** or **Command Prompt** inside `d:\College\Sem-5\Hospital_Management` and run:

* **PowerShell:**
  ```powershell
  .\run.bat
  ```
* **Command Prompt (`cmd`):**
  ```cmd
  run.bat
  ```

This single command compiles the project and launches the interactive **menu-driven application** (`HospitalAppointmentApp`) with pre-loaded sample departments, doctors, and patients so you can choose any operation:
1. View Departments, Doctors & Patients
2. Register New Department
3. Register New Doctor
4. Register New Patient
5. Book & Bill Appointment (choose Appointment Type, Fee Strategy & GST Decorator)
6. View All Appointments & Consultation Bills
7. Reschedule Appointment
8. Complete Appointment (with clinical notes)
9. Cancel Appointment (frees doctor's slot)
10. View Dispatched Email/SMS Notifications & Audit Log
11. Check Doctor Availability (`SlotAllocator` strategies)
12. Run Automated Demo (Before vs After God Class comparison)
0. Exit

---

## Optional Modes via `run.bat`

| Mode | PowerShell Command | Description |
|---|---|---|
| **Interactive Menu (Default)** | `.\run.bat` | Compiles and opens the interactive menu-driven CLI |
| **Automated Test Suite** | `.\run.bat test` | Compiles and runs all 13 CO1–CO3 unit & contract tests |
| **Automated Demo** | `.\run.bat demo` | Compiles and runs the non-interactive CO1–CO3 walkthrough |

---

## Running Individual Test Suites Directly

After running `.\run.bat` at least once (so classes are compiled in `out/`):

* ` & "C:\Program Files\Java\jdk-27.0.1.1\bin\java.exe" -cp out com.hospital.DomainModelTest`
* ` & "C:\Program Files\Java\jdk-27.0.1.1\bin\java.exe" -cp out com.hospital.BehaviouralContractAndLspTest`
* ` & "C:\Program Files\Java\jdk-27.0.1.1\bin\java.exe" -cp out com.hospital.SolidAndPatternsTest`

---

## Running in an IDE (IntelliJ IDEA / Eclipse / VS Code)

1. Open `d:\College\Sem-5\Hospital_Management`.
2. Ensure both `src/main/java` and `src/test/java` are marked as Java Source Roots.
3. Set Project SDK to **JDK 17+** (JDK 27 is installed on this machine).
4. Run `HospitalAppointmentApp.java` for the interactive menu, or `AllTestsRunner.java` for all tests.
