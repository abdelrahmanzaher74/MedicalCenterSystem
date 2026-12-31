package com.medical.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.Set;

/** A blood type and the types that can receive it. */
@Entity
@Table(name = "Blood_type")
public class BloodType {

    @Id
    @Column(name = "Blood_Id")
    private Integer id;

    @Column(name = "Blood_name")
    private String name;

    @ManyToMany
    @JoinTable(name = "Transfusion",
            joinColumns = @JoinColumn(name = "Donor_Id"),
            inverseJoinColumns = @JoinColumn(name = "Receiver_Id"))
    private Set<BloodType> receivers;

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<BloodType> getReceivers() {
        return receivers;
    }
}
