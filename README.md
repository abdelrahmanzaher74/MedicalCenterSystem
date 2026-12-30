# Medical Center System

Java web application for running a medical center: patients, doctors, appointments, staff and equipment in one place.

![Dashboard](images/dashboard.png)

## Try it

The demo needs only Java 17 or later. It has its own in-memory database, so there is no SQL Server or GlassFish to set up.

1. Download [medical-center-demo.zip](https://github.com/abdelrahmanzaher74/MedicalCenterSystem/releases/latest/download/medical-center-demo.zip) and unzip it.
2. Run `run.bat` on Windows, or `sh run.sh` on Mac and Linux.
3. Open http://localhost:8080 and sign in with `demo` and `Demo123`, or create your own account.

With Docker, no download is needed:

```bash
docker build -t medical-center https://github.com/abdelrahmanzaher74/MedicalCenterSystem.git
docker run --rm -p 8080:8080 medical-center
```

Every person in the demo is made up, and the data resets when the demo stops.

## Features

- Sign up, log in and log out, with hashed passwords and pages protected for signed-in users
- Dashboard with totals for patients, staff, appointments and equipment
- Add, update and delete patients, doctors, appointments, staff, equipment and maintenance records
- Patient profile pages
- Blood types and transfusion records
- Reports: appointments by date, appointments by doctor and most common diseases

## Built with

| Area | Tools |
|---|---|
| Backend | Java 11, Jakarta Servlets |
| Pages | JSP, JSTL, HTML, CSS, JavaScript |
| Data access | Hibernate, Jakarta Persistence (JPA) |
| Database | Microsoft SQL Server |
| Build and server | Maven, GlassFish. The demo uses Tomcat and H2 |

## Project structure

```
src/main/java/com/medical/
├── controller/   Servlets for each page and action
├── dao/facade/   Data access classes
├── filter/       Login check
├── model/        Entities and DTOs
└── util/         Database and Hibernate helpers
src/main/webapp/  JSP pages, CSS and JavaScript
database/         SQL Server schema and starter data
demo/             Scripts that start the demo
tests/            Test that uses the running demo like a visitor
```

## Run it with SQL Server

You need JDK 11 or later, Maven, SQL Server and a GlassFish version that supports Jakarta EE 10.

1. Clone the repository:
   ```bash
   git clone https://github.com/abdelrahmanzaher74/MedicalCenterSystem.git
   ```
2. Run `database/schema.sql` in SQL Server Management Studio. It creates the `MedicalCenter` database, its tables and some starter data.
3. Set these environment variables for GlassFish:
   - `DB_PASSWORD`: your SQL Server password
   - `DB_USER`: optional, the default is `sa`
   - `DB_URL`: optional, the default is a local SQL Server on port 1433

   If you already have an older database, widen the password column first: `ALTER TABLE Users ALTER COLUMN password NVARCHAR(255)`.
4. Build the project with `mvn clean package`.
5. Deploy the generated WAR file to GlassFish.

## Tests

GitHub builds the demo on every push and runs `tests/smoke_test.py` against it on Linux, Windows and Docker. The test signs in, opens every page, and adds, edits and deletes records. The SQL Server setup is not part of this test.

## Current limitations

- An appointment keeps its date, not its time.
- Every new doctor gets the same price.
- There is no page for departments. They come from the starter data.

## Team

- [Abdelrahman Zaher](https://github.com/abdelrahmanzaher74)
- Ebraam Raafat
