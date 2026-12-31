-- More made-up people for the demo, for the operating rooms. Loaded after demo.sql, and on demos that started before this file.

INSERT INTO Departments (Dep_Name) SELECT 'Surgery' WHERE NOT EXISTS (SELECT 1 FROM Departments WHERE Dep_Name = 'Surgery');

INSERT INTO Doctors (Doctor_id, Doctor_SSN, Doctors_Name, Doctors_Specialization, Doctors_Gender, Doctors_Email, Doctors_Phone, Visit_Price, Department_id)
SELECT 6, '100000006', 'Dr. Khaled Mansour', 'General surgeon', 'M', 'khaled.mansour@example.com', '01900000106', 400.00, Department_id FROM Departments WHERE Dep_Name = 'Surgery';

INSERT INTO Doctor_hours (Doctor_id, Weekday, Start_time, End_time) VALUES
    (6, 1, '17:00', '20:00'), (6, 3, '17:00', '20:00'), (6, 6, '17:00', '20:00');

INSERT INTO Patient (Patient_id, Patient_ssn, Patient_Name, Patient_Email, Patient_Phone, Patient_Gender, Patient_Marital_status, Patient_Birth_Date, Patient_Address, Blood_Id) VALUES
    (9, '300000009', 'سلمى حسن', 'salma.h@example.com', '01900000009', 'F', 'Married', '1983-03-14', 'مدينة نصر، القاهرة', 2),
    (10, '300000010', 'Mahmoud Saeed', 'mahmoud@example.com', '01900000010', 'M', 'Married', '1971-09-02', 'Mansoura, Dakahlia', 4),
    (11, '300000011', 'هالة عبد الله', 'hala@example.com', '01900000011', 'F', 'Widowed', '1960-06-21', 'المنيل، القاهرة', 2),
    (12, '300000012', 'Kareem Wael', 'kareem@example.com', '01900000012', 'M', 'Single', '1996-12-11', 'New Cairo, Cairo', 6),
    (13, '300000013', 'Dina Ashraf', 'dina@example.com', '01900000013', 'F', 'Married', '1990-02-27', 'Miami, Alexandria', 8),
    (14, '300000014', 'إبراهيم سالم', 'ibrahim@example.com', '01900000014', 'M', 'Married', '1954-10-08', 'بنها، القليوبية', 4),
    (15, '300000015', 'Rania Fekry', 'rania@example.com', '01900000015', 'F', 'Divorced', '1979-07-19', 'Mohandessin, Giza', 3),
    (16, '300000016', 'عمرو جمال', 'amr@example.com', '01900000016', 'M', 'Married', '1986-01-30', 'شبرا، القاهرة', 2),
    (17, '300000017', 'Sherine Magdy', 'sherine@example.com', '01900000017', 'F', 'Married', '1966-04-05', 'Ismailia', 1),
    (18, '300000018', 'Hossam Badr', 'hossam@example.com', '01900000018', 'M', 'Single', '1993-08-16', 'Faisal, Giza', 6);

INSERT INTO Patient_Diseases (Patient_id, Disease_ID)
SELECT p.Patient_id, d.Disease_ID FROM Patient p JOIN Diseases d ON
    (p.Patient_id = 11 AND d.Disease_Name = 'Diabetes') OR (p.Patient_id = 14 AND d.Disease_Name = 'Hypertension') OR (p.Patient_id = 17 AND d.Disease_Name = 'Anemia');
