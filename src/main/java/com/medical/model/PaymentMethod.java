package com.medical.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** How a visit is paid for. */
@Entity
@Table(name = "Payment_Method")
public class PaymentMethod {

    @Id
    @Column(name = "Method_id")
    private Integer id;

    @Column(name = "Method_Name")
    private String name;

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
