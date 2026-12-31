package com.medical.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** A visit of a patient to a doctor. */
@Entity
@Table(name = "Appointment")
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Appointment_id")
    private Integer id;

    @Column(name = "Starts_at")
    private LocalDateTime startsAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status")
    private AppointmentStatus status;

    /** Same as startsAt until the visit is cancelled, then empty. The database allows each time once per doctor. */
    @Column(name = "Active_slot")
    private LocalDateTime activeSlot;

    @Column(name = "Doctor_note")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Service_id")
    private MedicalService service;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Doctor_id")
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Patient_id")
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Method_id")
    private PaymentMethod method;

    protected Appointment() {
    }

    public Appointment(Patient patient, Doctor doctor, LocalDateTime startsAt, MedicalService service, PaymentMethod method) {
        this.patient = patient;
        this.doctor = doctor;
        this.startsAt = startsAt;
        this.service = service;
        this.method = method;
        setStatus(AppointmentStatus.BOOKED);
    }

    /** Changes the status, and gives the time back to other patients when the visit is cancelled. */
    public void setStatus(AppointmentStatus status) {
        this.status = status;
        this.activeSlot = status == AppointmentStatus.CANCELLED ? null : startsAt;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Integer getId() {
        return id;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public String getNote() {
        return note;
    }

    public MedicalService getService() {
        return service;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public Patient getPatient() {
        return patient;
    }

    public PaymentMethod getMethod() {
        return method;
    }
}
