-- Data for the demo. Every person here is made up.
-- The phone numbers start with 019 because no mobile in Egypt does
-- The password of the four demo accounts is Demo123. It is public on purpose, and these accounts cannot delete anything.
-- Appointments are not here: service/DemoData adds them around today's date.
-- Numbers below 100 are demo records. New records start at 100.

INSERT INTO Doctors (Doctor_id, Doctor_SSN, Doctors_Name, Doctors_Specialization, Doctors_Gender, Doctors_Email, Doctors_Phone, Visit_Price, Department_id) VALUES
    (1, '100000001', 'Dr. Sara Adel', 'Cardiologist', 'F', 'sara.adel@example.com', '01900000101', 500.00, 2),
    (2, '100000002', 'Dr. Omar Nabil', 'Pediatrician', 'M', 'omar.nabil@example.com', '01900000102', 350.00, 3),
    (3, '100000003', 'Dr. Hana Samir', 'Family doctor', 'F', 'hana.samir@example.com', '01900000103', 200.00, 1),
    (4, '100000004', 'Dr. Tarek Fouad', 'Dermatologist', 'M', 'tarek.fouad@example.com', '01900000104', 350.00, 4),
    (5, '100000005', 'Dr. Mariam Lotfy', 'Orthopedic surgeon', 'F', 'mariam.lotfy@example.com', '01900000105', 450.00, 5);
ALTER TABLE Doctors ALTER COLUMN Doctor_id RESTART WITH 100;

INSERT INTO Doctor_hours (Doctor_id, Weekday, Start_time, End_time) VALUES
    (1, 1, '10:00', '15:00'), (1, 2, '10:00', '15:00'), (1, 3, '10:00', '15:00'), (1, 4, '10:00', '15:00'), (1, 5, '14:00', '18:00'), (1, 6, '10:00', '15:00'), (1, 7, '10:00', '15:00'),
    (2, 1, '16:00', '20:00'), (2, 3, '16:00', '20:00'), (2, 6, '10:00', '14:00'), (2, 7, '16:00', '20:00'),
    (3, 1, '09:00', '14:00'), (3, 2, '09:00', '14:00'), (3, 3, '09:00', '14:00'), (3, 4, '09:00', '14:00'), (3, 7, '09:00', '14:00'),
    (4, 2, '17:00', '21:00'), (4, 4, '17:00', '21:00'), (4, 6, '12:00', '16:00'),
    (5, 1, '12:00', '17:00'), (5, 3, '12:00', '17:00'), (5, 7, '12:00', '17:00');

INSERT INTO Staff (Staff_id, Staff_SSN, St_Name, St_Gender, St_Email, St_Phone, St_Salary, St_Start_Date, Department_id) VALUES
    (1, '200000001', 'Karim Fathy', 'M', 'karim@example.com', '01900000201', 9000.00, '2024-03-01', 1),
    (2, '200000002', 'Nour Hassan', 'F', 'nour@example.com', '01900000202', 9500.00, '2023-09-15', 2),
    (3, '200000003', 'Salma Reda', 'F', 'salma@example.com', '01900000203', 8800.00, '2025-01-10', 3);
ALTER TABLE Staff ALTER COLUMN Staff_id RESTART WITH 100;

INSERT INTO Patient (Patient_id, Patient_ssn, Patient_Name, Patient_Email, Patient_Phone, Patient_Gender, Patient_Marital_status, Patient_Birth_Date, Patient_Address, Blood_Id) VALUES
    (1, '300000001', 'Mona Ali', 'mona@example.com', '01900000001', 'F', 'Married', '1988-05-12', 'Nasr City, Cairo', 2),
    (2, '300000002', 'أحمد محمود', 'ahmed@example.com', '01900000002', 'M', 'Single', '1999-11-03', 'المعادي، القاهرة', 4),
    (3, '300000003', 'Youssef Tarek', 'youssef@example.com', '01900000003', 'M', 'Single', '2015-02-20', 'Dokki, Giza', 6),
    (4, '300000004', 'Laila Mostafa', 'laila@example.com', '01900000004', 'F', 'Married', '1975-08-30', 'Smouha, Alexandria', 8),
    (5, '300000005', 'Hassan Gamal', 'hassan@example.com', '01900000005', 'M', 'Married', '1968-01-17', 'Heliopolis, Cairo', 1),
    (6, '300000006', 'فاطمة إبراهيم', 'fatma@example.com', '01900000006', 'F', 'Widowed', '1957-12-25', 'طنطا، الغربية', 3),
    (7, '300000007', 'Nada Sherif', 'nada@example.com', '01900000007', 'F', 'Single', '2003-07-09', 'Zamalek, Cairo', 2),
    (8, '300000008', 'Adam Khaled', 'adam@example.com', '01900000008', 'M', 'Single', '2019-04-02', '6th of October, Giza', 4);
ALTER TABLE Patient ALTER COLUMN Patient_id RESTART WITH 100;

INSERT INTO Patient_Diseases (Patient_id, Disease_ID)
SELECT p.Patient_id, d.Disease_ID FROM Patient p JOIN Diseases d ON
    (p.Patient_id = 1 AND d.Disease_Name = 'Hypertension') OR (p.Patient_id = 2 AND d.Disease_Name = 'Asthma')
    OR (p.Patient_id = 4 AND d.Disease_Name IN ('Diabetes', 'Hypertension')) OR (p.Patient_id = 5 AND d.Disease_Name = 'Diabetes')
    OR (p.Patient_id = 6 AND d.Disease_Name IN ('Arthritis', 'Hypertension')) OR (p.Patient_id = 7 AND d.Disease_Name = 'Migraine');

INSERT INTO Equipment (Equipment_id, Equipment_Name, Equipment_Model, Equipment_Price, Maintenance_interval) VALUES
    (1, 'ECG machine', 'ECG-12', 45000.00, '6 months'),
    (2, 'Ultrasound', 'US-300', 180000.00, '12 months'),
    (3, 'X-ray machine', 'XR-50', 320000.00, '12 months');
ALTER TABLE Equipment ALTER COLUMN Equipment_id RESTART WITH 100;

INSERT INTO Services (Service_id, Service_Name, Service_Price, Equipment_id) VALUES
    (1, 'Heart check (ECG)', 350.00, 1), (2, 'Ultrasound scan', 500.00, 2), (3, 'X-ray', 400.00, 3);
ALTER TABLE Services ALTER COLUMN Service_id RESTART WITH 100;

INSERT INTO Maintenance (Maintenance_ID, Maintenance_Date, Maintenance_Cost, Maintenance_Type, Maintenance_Status, Equipment_id, Company_id)
SELECT 1, DATE '2026-10-05', 1500.00, 'Routine', 'Completed', 1, MIN(Company_id) FROM Maintenance_company;
INSERT INTO Maintenance (Maintenance_ID, Maintenance_Date, Maintenance_Cost, Maintenance_Type, Maintenance_Status, Equipment_id, Company_id)
SELECT 2, DATE '2027-01-15', 4000.00, 'Calibration', 'Pending', 2, MIN(Company_id) FROM Maintenance_company;
ALTER TABLE Maintenance ALTER COLUMN Maintenance_ID RESTART WITH 100;

INSERT INTO Users (User_id, Username, Password, Role, Demo, Patient_id, Doctor_id) VALUES
    (1, 'demo-patient', '$2a$10$PC6W2alL6FbUAnPhde.y/urei/D6R1cbOpBy0Z.1s1yG03qAd1HgK', 'PATIENT', TRUE, 1, NULL),
    (2, 'demo-doctor', '$2a$10$PC6W2alL6FbUAnPhde.y/urei/D6R1cbOpBy0Z.1s1yG03qAd1HgK', 'DOCTOR', TRUE, NULL, 1),
    (3, 'demo-reception', '$2a$10$PC6W2alL6FbUAnPhde.y/urei/D6R1cbOpBy0Z.1s1yG03qAd1HgK', 'RECEPTION', TRUE, NULL, NULL),
    (4, 'demo-admin', '$2a$10$PC6W2alL6FbUAnPhde.y/urei/D6R1cbOpBy0Z.1s1yG03qAd1HgK', 'ADMIN', TRUE, NULL, NULL);
ALTER TABLE Users ALTER COLUMN User_id RESTART WITH 100;
