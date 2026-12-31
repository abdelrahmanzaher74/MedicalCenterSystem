package com.medical.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** What a patient owes for one visit or one operation. */
@Entity
@Table(name = "Bill")
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Bill_id")
    private Integer id;

    @Column(name = "Amount")
    private BigDecimal amount;

    @Column(name = "Created_at")
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Patient_id")
    private Patient patient;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Appointment_id")
    private Appointment visit;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Operation_id")
    private Operation operation;

    @OneToMany(mappedBy = "bill")
    @OrderBy("id")
    private List<Payment> payments = new ArrayList<>();

    protected Bill() {
    }

    public Bill(Appointment visit, BigDecimal amount, LocalDateTime createdAt) {
        this.visit = visit;
        this.patient = visit.getPatient();
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public Bill(Operation operation, LocalDateTime createdAt) {
        this.operation = operation;
        this.patient = operation.getPatient();
        this.amount = operation.getPrice();
        this.createdAt = createdAt;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    /** The money the center holds now. Money that was given back does not count. */
    public BigDecimal getPaid() {
        return payments.stream().filter(p -> p.getReturnedAt() == null).map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getLeft() {
        return amount.subtract(getPaid());
    }

    public boolean isSettled() {
        return getLeft().signum() <= 0;
    }

    public Doctor getDoctor() {
        return visit != null ? visit.getDoctor() : operation.getDoctor();
    }

    public Integer getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Patient getPatient() {
        return patient;
    }

    public Appointment getVisit() {
        return visit;
    }

    public Operation getOperation() {
        return operation;
    }

    public List<Payment> getPayments() {
        return payments;
    }
}
