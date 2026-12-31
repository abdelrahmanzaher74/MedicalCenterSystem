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

/** One line of the prescription that a visit ended with. */
@Entity
@Table(name = "Medicine")
public class Medicine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Medicine_id")
    private Integer id;

    @Column(name = "Medicine_Name")
    private String name;

    @Column(name = "Dose")
    private String dose;

    @Column(name = "How_long")
    private String howLong;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Appointment_id")
    private Appointment visit;

    protected Medicine() {
    }

    public Medicine(Appointment visit, String name, String dose, String howLong) {
        this.visit = visit;
        this.name = name;
        this.dose = dose;
        this.howLong = howLong;
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDose() {
        return dose;
    }

    public String getHowLong() {
        return howLong;
    }

    public Appointment getVisit() {
        return visit;
    }
}
