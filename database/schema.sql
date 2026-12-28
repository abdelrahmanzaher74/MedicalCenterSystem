-- Medical Center database for Microsoft SQL Server.
-- Rebuilt from the JPA entities in com.medical.model.entities.
-- Run it on a new database. It contains no patient data.

IF DB_ID('MedicalCenter') IS NULL
    CREATE DATABASE MedicalCenter;
GO

USE MedicalCenter;
GO

CREATE TABLE Users (
    id INT IDENTITY(1,1) PRIMARY KEY,
    username NVARCHAR(255) NOT NULL UNIQUE,
    password NVARCHAR(255) NOT NULL,
    role NVARCHAR(255) NOT NULL
);

CREATE TABLE Blood_type (
    Blood_Id INT PRIMARY KEY,
    Blood_name NVARCHAR(50)
);

CREATE TABLE Transfusion (
    Donor_Id INT NOT NULL REFERENCES Blood_type(Blood_Id),
    Receiver_Id INT NOT NULL REFERENCES Blood_type(Blood_Id),
    PRIMARY KEY (Donor_Id, Receiver_Id)
);

CREATE TABLE Departments (
    Department_id INT PRIMARY KEY,
    Dep_Name NVARCHAR(50) NOT NULL,
    Dep_Phone VARCHAR(13)
);

CREATE TABLE Prices (
    Price_id INT PRIMARY KEY,
    Price_Value DECIMAL(10,2) NOT NULL
);

CREATE TABLE Payment_Method (
    Method_id INT PRIMARY KEY,
    Method_Name NVARCHAR(30) NOT NULL
);

CREATE TABLE Equipment (
    Equipment_id INT PRIMARY KEY,
    Equipment_Name NVARCHAR(80) NOT NULL,
    Equipment_Model NVARCHAR(20) NOT NULL,
    Equipment_Price DECIMAL(12,2) NOT NULL,
    Maintenance_interval NVARCHAR(15) NOT NULL
);

CREATE TABLE Maintenance_company (
    Company_id INT PRIMARY KEY,
    Company_name NVARCHAR(50)
);

CREATE TABLE Maintenance (
    Maintenance_ID INT PRIMARY KEY,
    Maintenance_Date DATE NOT NULL,
    Maintenance_Cost DECIMAL(12,2) NOT NULL,
    Maintenance_Type NVARCHAR(15) NOT NULL,
    Maintenance_Status NVARCHAR(15) NOT NULL,
    Equipment_id INT NOT NULL REFERENCES Equipment(Equipment_id),
    Company_id INT NOT NULL REFERENCES Maintenance_company(Company_id)
);

CREATE TABLE _Service (
    Service_id INT PRIMARY KEY,
    _Service_Name NVARCHAR(50) NOT NULL,
    Equipment_id INT NOT NULL REFERENCES Equipment(Equipment_id),
    Price_id INT NOT NULL REFERENCES Prices(Price_id)
);

CREATE TABLE Doctors (
    Doctor_SSN VARCHAR(14) PRIMARY KEY,
    Doctors_Name NVARCHAR(60) NOT NULL,
    Doctors_Specialization NVARCHAR(50),
    Doctors_Gender CHAR(1),
    Doctors_Email NVARCHAR(150),
    Department_id INT NOT NULL REFERENCES Departments(Department_id),
    Price_id INT NOT NULL REFERENCES Prices(Price_id)
);

CREATE TABLE Doctor_phone (
    Doc_Phone VARCHAR(13) PRIMARY KEY,
    Doctor_SSN VARCHAR(14) NOT NULL REFERENCES Doctors(Doctor_SSN)
);

CREATE TABLE Staff (
    Staff_SSN VARCHAR(14) PRIMARY KEY,
    St_Name NVARCHAR(30),
    St_Gender CHAR(1),
    St_Email NVARCHAR(30),
    St_Salary DECIMAL(12,2),
    St_Start_Date DATE,
    Department_id INT NOT NULL REFERENCES Departments(Department_id)
);

CREATE TABLE Staff_Phone (
    St_Phone VARCHAR(13) PRIMARY KEY,
    Staff_SSN VARCHAR(14) NOT NULL REFERENCES Staff(Staff_SSN)
);

CREATE TABLE Patient (
    Patient_ssn VARCHAR(14) PRIMARY KEY,
    Patient_Name NVARCHAR(255) NOT NULL,
    Patient_Email NVARCHAR(150),
    Patient_Gender CHAR(1),
    Patient_Marital_status NVARCHAR(20),
    Patient_Birth_Date DATE,
    Patient_Adress NVARCHAR(MAX),
    Blood_Id INT NOT NULL REFERENCES Blood_type(Blood_Id)
);

CREATE TABLE Patient_phone (
    Phone VARCHAR(13) PRIMARY KEY,
    Patient_ssn VARCHAR(14) NOT NULL REFERENCES Patient(Patient_ssn)
);

CREATE TABLE Diseases (
    Disease_ID INT IDENTITY(1,1) PRIMARY KEY,
    Disease_Name NVARCHAR(250) NOT NULL
);

CREATE TABLE Patient_Diseases (
    Patient_SSN VARCHAR(14) NOT NULL REFERENCES Patient(Patient_ssn),
    Disease_ID INT NOT NULL REFERENCES Diseases(Disease_ID),
    PRIMARY KEY (Patient_SSN, Disease_ID)
);

CREATE TABLE Appointment (
    Appointment_id INT PRIMARY KEY,
    Appointment_Date DATE NOT NULL,
    Service_id INT NULL REFERENCES _Service(Service_id),
    Doctor_SSN VARCHAR(14) NOT NULL REFERENCES Doctors(Doctor_SSN),
    Patient_SSN VARCHAR(14) NOT NULL REFERENCES Patient(Patient_ssn),
    Method_id INT NOT NULL REFERENCES Payment_Method(Method_id)
);
GO

-- Starter data for the form lists
INSERT INTO Blood_type (Blood_Id, Blood_name) VALUES
    (1, 'O-'), (2, 'O+'), (3, 'A-'), (4, 'A+'),
    (5, 'B-'), (6, 'B+'), (7, 'AB-'), (8, 'AB+');

INSERT INTO Transfusion (Donor_Id, Receiver_Id) VALUES
    (1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),
    (2,2),(2,4),(2,6),(2,8),
    (3,3),(3,4),(3,7),(3,8),
    (4,4),(4,8),
    (5,5),(5,6),(5,7),(5,8),
    (6,6),(6,8),
    (7,7),(7,8),
    (8,8);

INSERT INTO Payment_Method (Method_id, Method_Name) VALUES
    (1, 'Cash'), (2, 'Card');

INSERT INTO Departments (Department_id, Dep_Name) VALUES
    (1, 'General Medicine'), (2, 'Cardiology'), (3, 'Pediatrics');

INSERT INTO Prices (Price_id, Price_Value) VALUES
    (1, 200.00), (2, 350.00), (3, 500.00);

INSERT INTO Diseases (Disease_Name) VALUES
    ('Diabetes'), ('Hypertension'), ('Asthma');

INSERT INTO Maintenance_company (Company_id, Company_name) VALUES
    (1, 'Sample Maintenance Company');
GO
