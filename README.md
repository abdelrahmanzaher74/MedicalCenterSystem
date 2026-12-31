# Medical Center System

A medical center on one website and one Android app. Patients book visits and see their prescriptions and bills, doctors see their day and do their operations, and reception and the admin run the rest. In English and Arabic.

**[Open the website](https://medical-center-demo.up.railway.app)** · **[Download the Android app](https://github.com/abdelrahmanzaher74/MedicalCenterSystem/releases/latest)**

> This is a demo. Every person in it is made up, and other visitors can see what you type, so do not enter real details.
> The website runs on a free server that sleeps when nobody uses it. The first visit after that takes a few seconds longer.

![Reception plans an operation on the day board](images/operations.png)

| The day at reception | In Arabic |
|---|---|
| ![The day board of the doctors](images/dashboard.png) | ![The same page in Arabic](images/dashboard-ar.png) |

| The waiting line | A bill | The doctor writes | The doctor's day in Arabic |
|---|---|---|---|
| <img src="images/app-waiting.png" width="200" alt="Three patients before you"> | <img src="images/app-bills.png" width="200" alt="The patient's bills"> | <img src="images/app-visit.png" width="200" alt="A prescription in a visit"> | <img src="images/app-schedule-ar.png" width="200" alt="The doctor's day in Arabic"> |

## Try it

Choose Patient, Doctor, Reception or Admin on the first page of the website, or Patient or Doctor in the app. Nothing to type.

The website and the app share one database: book a visit in the app as a new patient, and it shows up on the reception's page and in the doctor's day.

To run the website on your own computer you need only Java 17 or later:

1. Download [medical-center-demo.zip](https://github.com/abdelrahmanzaher74/MedicalCenterSystem/releases/latest/download/medical-center-demo.zip) and unzip it.
2. Run `run.bat` on Windows, or `sh run.sh` on Mac and Linux.
3. Open http://localhost:8080. The data is in memory and resets when the program stops.

Or with Docker:

```bash
docker build -t medical-center https://github.com/abdelrahmanzaher74/MedicalCenterSystem.git
docker run --rm -p 8080:8080 medical-center
```

## What each person can do

| Role | On the website | In the app |
|---|---|---|
| Patient | Sign up, see free times, book, cancel. See the place in the waiting line, prescriptions to print, operations with their instructions, and bills | The same, without printing |
| Doctor | See the day, call the next patient in, write the prescription and a note, open the files of their own patients, change diseases. Ask for an operation, start it, end it with a report | The same |
| Reception | Plan the operating rooms on a day board, book and cancel visits, say who arrived, take payments and give them back, add and edit patients | |
| Admin | All of that, plus doctors and their hours, staff, equipment, maintenance, reports and accounts | |

An operation goes through four hands. The doctor asks for it, reception gives it a room, a time and a price, the patient reads when to come and what to do before it, and the doctor starts it and writes the report. The site refuses a time when the room, the doctor or the patient is busy, and it takes the doctor's free visits away for as long as the operation lasts.

## How it is built

```
Android app (Kotlin, Compose) ── JSON over https ──┐
                                                   ├── Java program (Tomcat, Hibernate) ── PostgreSQL
Browser ── pages (JSP) ────────────────────────────┘
```

The app never talks to the database. Both doors lead to the same services, so a rule such as "a doctor opens only the files of their own patients" is written once. [docs/api.md](docs/api.md) lists every call the app makes.

| Part | Tools |
|---|---|
| Website and API | Java 17, Jakarta Servlets, JSP, Hibernate, Tomcat inside the program, Maven |
| Database | PostgreSQL on Railway. H2 in memory when you run it at home |
| Android app | Kotlin, Jetpack Compose, coroutines, OkHttp, Android 8 and later |
| Hosting | Docker on Railway, free plan |
| Tests | JUnit, a real PostgreSQL inside the tests, Robolectric, an Android emulator on GitHub Actions |

Some decisions worth a look:

- **Two people cannot take the same time.** The database itself refuses the second booking, so it holds even when both arrive at the same moment (`one_patient_per_slot` in [schema.sql](src/main/resources/db/schema.sql)).
- **A room, a doctor and a patient are never in two places.** Planning an operation and booking a visit lock the same rows in the same order, so two people at two desks cannot plan over each other ([OperationService](src/main/java/com/medical/service/OperationService.java)).
- **Everyone reads only their part.** Reception sees no notes, prescriptions or diseases. Patients never get the doctor's notes or the report of an operation, on the site or through the API.
- **Two languages from one set of pages.** The pages are written in English and [ar.txt](src/main/resources/ar.txt) holds the Arabic. A test fails when a text has no translation.
- **A page is closed unless it is opened for a role** ([SecurityFilter](src/main/java/com/medical/web/SecurityFilter.java)). A forgotten page is locked, not public.
- **Passwords are hashed with bcrypt, sign-ins are random tokens.** The database keeps only the token's hash. On the phone the token is encrypted with a key from the phone's key store.
- **The app expects a sleeping server.** It wakes the site before it sends a change, explains the wait, and never sends a booking twice ([Api.kt](android/app/src/main/kotlin/Api.kt)).
- **The pages and Java's classes are prepared while the Docker image is built**, because the free host stops the site when nobody uses it, and the next visitor waits for the start.

## Project structure

```
src/main/java/com/medical/
├── web/       Pages of the website, one class each
├── api/       The calls of the Android app
├── service/   The rules: booking, operations, bills, files, accounts, reports
├── model/     Tables as Java classes
└── util/      Database, languages, settings, passwords
src/main/webapp/       JSP pages, CSS and JavaScript
src/main/resources/db/ Tables and demo data
src/test/              Tests on a real PostgreSQL
android/               The Android app
tests/                 Uses a running site like a visitor
```

## Work on it

```bash
mvn package                       # builds and tests the website
cd target/medical-center
java -cp "WEB-INF/classes:WEB-INF/lib/*" com.medical.Main    # on Windows use ; instead of :
```

For the app, open the `android` folder in Android Studio. To connect it to the website on your computer: `./gradlew installDebug -Pserver=http://10.0.2.2:8080`.

Settings come from environment variables:

| Name | Meaning |
|---|---|
| `DATABASE_URL` | `postgresql://user:password@host/name`. Without it the data stays in memory |
| `ADMIN_USERNAME`, `ADMIN_PASSWORD` | The first admin account, made when the site starts |
| `DEMO` | `true` adds the made-up people and the demo buttons |
| `PORT` | 8080 if empty |
| `CLIENT_IP_HEADER` | The header in which the host's proxy writes the visitor's address |

## Put it online

The website and its database run on [Railway](https://railway.com), and it needs no card. A new account starts with a trial of up to 30 days. After it, choose the Free plan and deploy again.

1. Make a project on Railway and add a PostgreSQL database to it.
2. Add a service from this repository, and give it `DATABASE_URL` = `${{Postgres.DATABASE_URL}}`, `ADMIN_USERNAME`, `ADMIN_PASSWORD`, `DEMO` and `CLIENT_IP_HEADER` = `X-Real-IP`. The site makes its tables by itself.
3. In the service's settings, use `/health` as the health check, turn on Serverless, and generate a domain.
4. Put the domain in [android/gradle.properties](android/gradle.properties), so the app finds the site.

## Tests

GitHub runs all of these on every push: the website's tests on a real PostgreSQL, a visitor's tour of the finished website on Linux, Windows and Docker, the app's tests with a picture of every screen in Arabic and English, and the app on an Android 8 and an Android 16 emulator against the real website. When the public address changes, the finished app is also tried on the public site.

## Current limitations

- There is no "forgot my password" page.
- Departments, services, operating rooms and payment methods are fixed lists.
- Reception writes down the money it takes. There is no online payment.
- Only the made-up records have an Arabic version. What people type stays in the language they typed it in.
- The app needs a connection. It does not keep visits for later.

## Fonts and icons

The website and the app use [IBM Plex Sans Arabic](https://github.com/IBM/plex) (SIL Open Font License) and [Tabler Icons](https://tabler.io/icons) (MIT). Their licences are in [licenses.txt](src/main/webapp/assets/licenses.txt).

## Team

- [Abdelrahman Zaher](https://github.com/abdelrahmanzaher74)
- Ebraam Raafat
