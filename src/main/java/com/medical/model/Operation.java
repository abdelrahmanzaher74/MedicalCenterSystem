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
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** An operation of a doctor on a patient. It has no time, room or price until reception plans it. */
@Entity
@Table(name = "Operation")
public class Operation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Operation_id")
    private Integer id;

    @Column(name = "Operation_Name")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status")
    private OperationStatus status = OperationStatus.REQUESTED;

    @Column(name = "Urgent")
    private boolean urgent;

    @Column(name = "Minutes")
    private int minutes;

    @Column(name = "Starts_at")
    private LocalDateTime startsAt;

    @Column(name = "Ends_at")
    private LocalDateTime endsAt;

    @Column(name = "Price")
    private BigDecimal price;

    /** From the doctor to reception. */
    @Column(name = "Request_note")
    private String requestNote;

    /** From reception to the patient, like when to stop eating. */
    @Column(name = "Instructions")
    private String instructions;

    /** What the doctor wrote after it. Only doctors and the admin read it. */
    @Column(name = "Report")
    private String report;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Room_id")
    private OperatingRoom room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Doctor_id")
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Patient_id")
    private Patient patient;

    protected Operation() {
    }

    public Operation(Patient patient, Doctor doctor, String name, int minutes, boolean urgent, String requestNote) {
        this.patient = patient;
        this.doctor = doctor;
        this.name = name;
        this.minutes = minutes;
        this.urgent = urgent;
        this.requestNote = requestNote;
    }

    public void plan(LocalDateTime startsAt, int minutes, OperatingRoom room, BigDecimal price, String instructions) {
        this.startsAt = startsAt;
        this.minutes = minutes;
        this.endsAt = startsAt.plusMinutes(minutes);
        this.room = room;
        this.price = price;
        this.instructions = instructions;
        this.status = OperationStatus.PLANNED;
    }

    public void setStatus(OperationStatus status) {
        this.status = status;
    }

    public void setReport(String report) {
        this.report = report;
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public OperationStatus getStatus() {
        return status;
    }

    public boolean isUrgent() {
        return urgent;
    }

    public int getMinutes() {
        return minutes;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getRequestNote() {
        return requestNote;
    }

    public String getInstructions() {
        return instructions;
    }

    public String getReport() {
        return report;
    }

    public OperatingRoom getRoom() {
        return room;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public Patient getPatient() {
        return patient;
    }
}
