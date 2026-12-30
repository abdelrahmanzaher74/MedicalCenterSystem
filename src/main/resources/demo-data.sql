-- Data for the demo only. Every person here is made up.
-- Sign in with the user "demo" and the password "Demo123".
INSERT INTO Users (username, password, role) VALUES ('demo', 'pbkdf2$600000$bWVkaWNhbC1kZW1vLXVzcg$7oXTNRte3s/1njpTKNtMQY73/4/q3rzSvH3D+7+1gh8', 'staff');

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

INSERT INTO Doctors (Doctor_SSN, Doctors_Name, Doctors_Specialization, Doctors_Gender, Doctors_Email, Department_id, Price_id) VALUES
    ('100000001', 'Dr. Sara Adel', 'Cardiology', 'F', 'sara.adel@example.com', 2, 2),
    ('100000002', 'Dr. Omar Nabil', 'Pediatrics', 'M', 'omar.nabil@example.com', 3, 1),
    ('100000003', 'Dr. Hana Samir', 'General Medicine', 'F', 'hana.samir@example.com', 1, 1);

INSERT INTO Staff (Staff_SSN, St_Name, St_Gender, St_Email, St_Salary, St_Start_Date, Department_id) VALUES
    ('200000001', 'Karim Fathy', 'M', 'karim@example.com', 9000.00, '2024-03-01', 1),
    ('200000002', 'Nour Hassan', 'F', 'nour@example.com', 9500.00, '2023-09-15', 2);

INSERT INTO Patient (Patient_ssn, Patient_Name, Patient_Email, Patient_Gender, Patient_Marital_status, Patient_Birth_Date, Patient_Adress, Blood_Id) VALUES
    ('300000001', 'Mona Ali', 'mona@example.com', 'F', 'Married', '1988-05-12', 'Nasr City, Cairo', 2),
    ('300000002', 'أحمد محمود', 'ahmed@example.com', 'M', 'Single', '1999-11-03', 'المعادي، القاهرة', 4),
    ('300000003', 'Youssef Tarek', 'youssef@example.com', 'M', 'Single', '2015-02-20', 'Dokki, Giza', 6),
    ('300000004', 'Laila Mostafa', 'laila@example.com', 'F', 'Married', '1975-08-30', 'Smouha, Alexandria', 8);

INSERT INTO Patient_phone (Phone, Patient_ssn) VALUES
    ('01000000001', '300000001'), ('01000000002', '300000002'),
    ('01000000003', '300000003'), ('01000000004', '300000004');

INSERT INTO Patient_Diseases (Patient_SSN, Disease_ID) VALUES
    ('300000001', 2), ('300000002', 3), ('300000004', 1), ('300000004', 2);

INSERT INTO Equipment (Equipment_id, Equipment_Name, Equipment_Model, Equipment_Price, Maintenance_interval) VALUES
    (1, 'ECG Machine', 'ECG-12', 45000.00, '6 months'),
    (2, 'Ultrasound', 'US-300', 180000.00, '12 months');

INSERT INTO _Service (Service_id, _Service_Name, Equipment_id, Price_id) VALUES
    (1, 'Heart check', 1, 2), (2, 'Ultrasound scan', 2, 3);

INSERT INTO Maintenance (Maintenance_ID, Maintenance_Date, Maintenance_Cost, Maintenance_Type, Maintenance_Status, Equipment_id, Company_id) VALUES
    (1, '2026-10-05', 1500.00, 'Routine', 'Completed', 1, 1),
    (2, '2027-01-15', 4000.00, 'Calibration', 'Pending', 2, 1);

INSERT INTO Appointment (Appointment_id, Appointment_Date, Service_id, Doctor_SSN, Patient_SSN, Method_id) VALUES
    (1, '2026-12-20', 1, '100000001', '300000001', 1),
    (2, '2026-12-20', NULL, '100000002', '300000003', 2),
    (3, '2026-12-22', 2, '100000003', '300000002', 1),
    (4, '2026-12-27', 1, '100000001', '300000004', 2);
