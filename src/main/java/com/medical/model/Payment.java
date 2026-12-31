package com.medical.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Money that reception wrote down for a bill. The site only records it; no card is charged here. */
@Entity
@Table(name = "Payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Payment_id")
    private Integer id;

    @Column(name = "Amount")
    private BigDecimal amount;

    @Column(name = "Paid_at")
    private LocalDateTime paidAt;

    @Column(name = "Returned_at")
    private LocalDateTime returnedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Bill_id")
    private Bill bill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Method_id")
    private PaymentMethod method;

    protected Payment() {
    }

    public Payment(Bill bill, BigDecimal amount, PaymentMethod method, LocalDateTime paidAt) {
        this.bill = bill;
        this.amount = amount;
        this.method = method;
        this.paidAt = paidAt;
    }

    public void giveBack(LocalDateTime at) {
        returnedAt = at;
    }

    public Integer getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public LocalDateTime getReturnedAt() {
        return returnedAt;
    }

    public Bill getBill() {
        return bill;
    }

    public PaymentMethod getMethod() {
        return method;
    }
}
