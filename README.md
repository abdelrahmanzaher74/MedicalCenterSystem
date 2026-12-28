# Medical Center System

Java web application for running a medical center: patients, doctors, appointments, staff and equipment in one place.

## Features

- Sign up, log in and log out, with pages protected for signed-in users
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
| Build and server | Maven, GlassFish |

## Project structure

```
src/main/java/com/medical/
├── controller/   Servlets for each page and action
├── dao/facade/   Data access classes
├── filter/       Login check
├── model/        Entities and DTOs
└── util/         Database and Hibernate helpers
src/main/webapp/  JSP pages, CSS and JavaScript
```

## Run it

You need JDK 11 or later, Maven, SQL Server and a GlassFish version that supports Jakarta EE 10.

1. Clone the repository:
   ```bash
   git clone https://github.com/abdelrahmanzaher74/MedicalCenterSystem.git
   ```
2. Create a SQL Server database named `MedicalCenter` with the project's tables.
3. Set your own database user and password in `src/main/resources/META-INF/persistence.xml`.
4. Build the project with `mvn clean package`.
5. Deploy the generated WAR file to GlassFish.

## Team

- [Abdelrahman Zaher](https://github.com/abdelrahmanzaher74)
- Ebraam Raafat
