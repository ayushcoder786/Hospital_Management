# Review Speech & Viva Script (CO-Wise)
**Project #10:** Hospital Appointment Management System (*Manage doctors, patients, appointments and availability*)  
**Team Members:**
* `2500032037` — AKASAPU VENKATA SRI SAI SIDDHU
* `2500032102` — AYUSH KUMAR
* `2500032214` — KAMIREDDY MANOJ KUMAR

---

## 0. Opening Speech (20 Seconds)

> *"Good morning Sir. Our team is presenting Project #10: **Hospital Appointment Management System**, which manages doctors, patients, appointments, and time-slot availability.*
>
> *Instead of building three separate toy programs, we built **one unified, menu-driven Java application** where CO1, CO2, and CO3 build cleanly on top of each other—from an invariant-safe domain model in CO1, to formal contracts and Liskov-substitutable role interfaces in CO2, to a SOLID, Dependency-Inverted architecture with design patterns and reflection-enforced rules in CO3. I will walk you through our design CO by CO, and then run all 16 automated tests and the live interactive menu."*

---

## 1. CO1 Speech — M1 Modelling I: Domain Model, Invariants & Types (~2 Minutes)

> *"Sir, in **CO1**, our goal was to make sure objects always hold their shape so invalid hospital data cannot exist in memory.*
>
> *First, before declaring fields, we wrote **invariants as sentences**—covering single-field, multi-field, and temporal invariants. For example, `TimeSlot` guarantees `endTime` is strictly after `startTime`; `Patient` guarantees date of birth is not in the future; and `Doctor` guarantees no two `reservedSlots` overlap.*
>
> *Second, we closed the **five guarantee doorways** and followed Tell, Don't Ask:*
> *1. Zero public `set*` setters anywhere in our entities or value objects—state changes only through domain methods like `Appointment.confirm()`, `reschedule()`, `complete()`, and `cancel()`.*  
> *2. No escaping references—collections like `Doctor.getReservedSlots()`, `Department.getAssignedDoctors()`, and `Patient.getAllergies()` return `Collections.unmodifiableList(...)`, and `Patient` defensively copies incoming collections.*  
> *3. Constructors act as gatekeepers—every invalid input fails immediately at construction.*  
>
> *Third, for **`Money`**, we avoided `double` completely because IEEE-754 binary floating point drifts on base-10 fractions like `0.1 + 0.2`. In `Money.java`, we store exact paise (`minorUnits`) as a **`long`** paired with an ISO-4217 `Currency`, supporting `plus()`, `minus()`, `times()`, and a lossless **`allocate()`** method that distributes remainder paise 1 paisa at a time—for example splitting `INR 100.00` into `33.34, 33.33, 33.33` without losing a single paisa.*
>
> *Fourth, we made **illegal states unrepresentable** using strongly **typed IDs** (`PatientId`, `DoctorId`, `DepartmentId`, `AppointmentId`, `BillId`) so swapping a `DoctorId` for a `PatientId` fails at compile time, and a **`sealed interface AppointmentState`** (`Requested`, `Confirmed`, `Completed`, `Cancelled`, `NoShow`) so clinical notes can only exist in `Completed` and cancellation reasons only in `Cancelled`.*
>
> *Finally, we separated **entity identity equality** (comparing `Patient`, `Doctor`, `Department`, and `Appointment` strictly by their typed ID) from **value equality** (comparing `Money`, `TimeSlot`, and `ContactInfo` across all fields so they act as safe `HashMap` cache keys), and used **PECS** (`? extends String` and `? super String`) in `Patient` allergy methods."*

**Files to show on screen if Sir asks:**
* `src/main/java/com/hospital/domain/value/Money.java` (`minorUnits`, `plus`, `minus`, `times`, `allocate`)
* `src/main/java/com/hospital/domain/entity/AppointmentState.java` & `Appointment.java`
* `src/main/java/com/hospital/domain/entity/Patient.java` & `Doctor.java`
* `documents/CO1_Project_Document.pdf` (Page 2 UML Class Diagram)

---

## 2. CO2 Speech — M2 Modelling II: Behavioural Contracts & LSP (~2 Minutes)

> *"Sir, in **CO2**, we focused on **contracts before code** and **Liskov Substitution**.*
>
> *A Java signature only tells the compiler parameter and return types—it hides the **six contract clauses**: preconditions, postconditions, invariants, side-effect rules, exception semantics, and nullability/collection guarantees. In `Contracts.java`, every violation tells us which clause broke and **who broke it**: `PreconditionException` blames the **caller** (`Caller broke @pre`), whereas `PostconditionException` and `InvariantException` blame the **implementer** (`Implementer broke @post` / `@invariant`).*
>
> *For choosing abstractions, we picked **`interface`** for open, zero-coupling seams (`SlotAllocator`, `FeeCalculationPolicy`, `SchedulingRule`, `NotificationChannel`), **`abstract class`** when sharing wrapped state (`FeePolicyDecorator`), and **`sealed interface`** when closing states to a fixed set (`AppointmentState`).*
>
> *To demonstrate contract-first design on availability, we wrote **`SlotAllocator.java`** in Javadoc **before any implementation**—specifying OPD working hours (`08:00–20:00`), duration bounds (`15–120` min), conflict-free postconditions, non-null `Optional` return, and a strict **pure-query side-effect ban** (must not mutate `Doctor.reservedSlots`). Then we built **three implementations**:*
> *1. `EarliestSlotAllocator` — scans forward from window start.*  
> *2. `LatestSlotAllocator` — scans backward from window end.*  
> *3. `BufferedGapSlotAllocator` — prefers a 15-minute clinical buffer around existing appointments, and falls back to an unbuffered free slot if needed. That fallback is crucial for **LSP**: returning `Optional.empty()` when a free slot existed would weaken the postcondition.*
>
> *We also enforce **LSP** across `FeeCalculationPolicy` and `NotificationChannel` (taking `Patient` so Email and SMS share the exact same precondition without adding subtype preconditions or `instanceof` checks). Then in `BehaviouralContractAndLspTest.java`, **one shared contract suite** judges all three `SlotAllocator`s and intentionally catches **three saboteurs**: a mutating `SlotAllocator` breaking the side-effect rule, a throwing `FeeCalculationPolicy` adding a senior-only precondition, and an empty/null-returning `NotificationChannel`."*

**Files to show on screen if Sir asks:**
* `src/main/java/com/hospital/policy/SlotAllocator.java` & `BufferedGapSlotAllocator.java`
* `src/main/java/com/hospital/contract/Contracts.java` & `PreconditionException.java`
* `src/test/java/com/hospital/BehaviouralContractAndLspTest.java` (Shared suite + 3 saboteurs)
* `documents/CO2_Project_Document.pdf`

---

## 3. CO3 Speech — M3 The Cost of Change: SOLID, Patterns & Reflection Checks (~2 Minutes)

> *"Sir, in **CO3**, we focused on reducing the **blast radius** of changes using coupling/cohesion, Dependency Inversion, SOLID principles, and cost-justified patterns.*
>
> *We kept our before-refactoring baseline in `MonolithicHospitalManager.java` to show the **God Class teardown**: originally one class mixed 8 unrelated collections, `if/else` pricing strings, concrete `HashMap` storage, card validation, and email logs—even leaking `INR 315.0000` scale.*
>
> *We refactored it along **Single Responsibility (one actor per service)** into `ScheduleValidationService`, `AppointmentBookingService`, and `BillingService`, unified under `HospitalAppointmentFacade` (which also rolls back the doctor's slot if payment fails).*
>
> *For **Dependency Inversion (DIP)**, all domain ports (`PatientRepository`, `DoctorRepository`, `DepartmentRepository`, `AppointmentRepository`, `NotificationChannel`, `PaymentGatewayPort`) live inward under `com.hospital.port`, while infrastructure adapters (`InMemory*Repository`, `EmailNotificationChannel`, `SmsNotificationChannel`, `CardPaymentGatewayAdapter`) live outward under `com.hospital.adapter` and depend inward. Only the **Composition Root** (`HospitalAppointmentApp`) wires them—so deleting the infrastructure package leaves the entire core compilable.*
>
> *For **Design Patterns**, we avoided pattern-itis and stateful Singletons, using only patterns where change axes demanded them:*
> *1. **Strategy as Lambdas + Decorator:** `FeeCalculationPolicy` is a `@FunctionalInterface` so new fee rules can be 1-line lambdas, while `HospitalGstTaxDecorator` and `PriorityBookingFeeDecorator` compose 2-axis pricing without an inheritance explosion—and our test proves **decorator layer order is observable** (`(1000 + 100) * 1.18 = 1298.00` vs `(1000 * 1.18) + 100 = 1280.00`).*  
> *2. **Factory:** `AppointmentFactory` sets type-specific durations (`15/30/45` min) and priorities (`1–3`).*  
> *3. **Adapter:** `CardPaymentGatewayAdapter` defends our `Money` vocabulary against an external primitive SDK (`ExternalCardSdk`).*  
> *4. **Safe Observer:** `AppointmentBookingService` publishes immutable sealed `AppointmentEvent`s synchronously in deterministic order with `try/catch` isolation so a failing observer never stops `AuditLogObserver`.*
>
> *Finally, instead of using runtime reflection magic, we created the **`@RoleContract`** annotation paired with a reflection test in `SolidAndPatternsTest.java` that turns three architectural rules into build/test failures: zero core dependencies on `adapter` or `legacy`, ISP method count `1–4` on every `@RoleContract` interface, and zero public `set*` methods on encapsulated domain classes."*

**Files to show on screen if Sir asks:**
* `src/main/java/com/hospital/legacy/MonolithicHospitalManager.java` (Before) vs `src/main/java/com/hospital/facade/HospitalAppointmentFacade.java` (After)
* `src/main/java/com/hospital/pattern/decorator/PriorityBookingFeeDecorator.java` & `HospitalGstTaxDecorator.java`
* `src/main/java/com/hospital/adapter/CardPaymentGatewayAdapter.java`
* `src/test/java/com/hospital/SolidAndPatternsTest.java` (Reflection fitness test + Decorator order + Observer isolation)
* `documents/CO3_Project_Document.pdf`

---

## 4. Live Demo Flow During Review (1 Minute)

1. **Run all 16 automated tests across CO1, CO2, and CO3:**
   ```powershell
   .\run.bat test
   ```
   Point out the summary:
   * `DomainModelTest (CO1): 5 passed, 0 failed`
   * `BehaviouralContractAndLspTest (CO2): 6 passed, 0 failed`
   * `SolidAndPatternsTest (CO3): 5 passed, 0 failed`
   * `TOTAL: 16 passed, 0 failed`

2. **Launch the interactive menu-driven application:**
   ```powershell
   .\run.bat
   ```
   Quick 4-step live demonstration:
   * Enter **`1`** → Show pre-loaded Departments, Doctors, and Patients.
   * Enter **`11`** → Pick `DOC-1001`, default date, `30` min, `09:00` to `17:00`, choice **`3`** (`BufferedGapSlotAllocator`) → Shows suggested free slot.
   * Enter **`5`** → Book & Bill `PAT-2001` with `DOC-1001`, `1` (Standard), default date, `10:00`, `"Cardiac review"`, `3` (Insurance Co-Pay), `yes` (5% GST), `TOK-1234` → Produces `BILL-5001` for `INR 315.00`.
   * Enter **`10`** → Show Email/SMS receipts and `AuditLogObserver` entries.
   * *(Optional to show contract enforcement)* Enter **`5`** again for `10:15` on `DOC-1001` → Shows `[PRECONDITION (Caller broke @pre) VIOLATION]` rejecting the overlapping booking!

---

## 5. Rapid-Fire Viva Q&A Cheat Sheet

1. **Q: Why use `long` paise instead of `double` or `BigDecimal` in `Money`?**  
   *A: `double` suffers binary expansion drift (`0.1 + 0.2 != 0.3`). Storing paise as `long` gives exact integer arithmetic, simpler `equals`/`hashCode` for cache keys, and lossless remainder distribution in `allocate()`.*
2. **Q: Give an example of an illegal state you made unrepresentable.**  
   *A: A `Requested` or `Confirmed` appointment literally has no `clinicalNotes` or `cancellationReason` field in `AppointmentState`, and passing a `DoctorId` where `PatientId` is expected won't compile.*
3. **Q: Who is blamed when `PreconditionException` vs `PostconditionException` fires?**  
   *A: `PreconditionException` means the **caller** passed invalid input or called in the wrong state (`@pre`); `PostconditionException` or `InvariantException` means the **implementer** broke its promise (`@post` / `@invariant`).*
4. **Q: Why does `BufferedGapSlotAllocator` fall back to unbuffered slots?**  
   *A: To uphold **LSP**. Returning `Optional.empty()` when a conflict-free slot exists inside `[windowStart, windowEnd]` would weaken the `SlotAllocator` postcondition.*
5. **Q: What are the four LSP violation signals, and how did your tests catch them?**  
   *A: Throwing overrides, empty overrides, added preconditions, and `instanceof` branching. Our shared contract suites caught three saboteurs exhibiting side-effect mutation, an added senior-only throwing precondition, and an empty/null return.*
6. **Q: What is the "Delete-the-Infrastructure test"?**  
   *A: If we delete `com.hospital.adapter`, all domain, policy, service, and facade classes still compile because dependencies point inward to `com.hospital.port` interfaces—verified automatically by reflection in `SolidAndPatternsTest`.*
7. **Q: Why does Decorator layer order matter in billing?**  
   *A: Applying 18% GST *after* a flat `INR 100` priority fee gives `INR 1298.00`, whereas applying GST *before* the flat fee gives `INR 1280.00`—so composition order is observable.*
8. **Q: Why did you avoid the Singleton pattern?**  
   *A: Global mutable Singletons couple every caller to shared state and break parallel/isolated unit testing. Instead, dependencies are injected cleanly from the Composition Root.*
9. **Q: What happens in your Observer if one listener crashes?**  
   *A: `AppointmentBookingService.publish()` wraps each observer in a `try/catch` so a failing listener is isolated and never prevents `AuditLogObserver` or notifications from running.*
10. **Q: How are annotations & reflection used without runtime reflection magic?**  
    *A: `@RoleContract` marks architectural interfaces so a JUnit-style reflection test verifies inward-only DIP, ISP method bounds (`1–4`), and zero public `set*` setters at test time.*
