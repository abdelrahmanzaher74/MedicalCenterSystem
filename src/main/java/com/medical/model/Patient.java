package com.medical.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

/** A patient. The SSN is empty until reception adds it. */
@Entity
@Table(name = "Patient")
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Patient_id")
    private Integer id;

    @Column(name = "Patient_ssn")
    private String ssn;

    @Column(name = "Patient_Name")
    private String name;

    @Column(name = "Patient_Email")
    private String email;

    @Column(name = "Patient_Phone")
    private String phone;

    @Column(name = "Patient_Gender")
    private String gender;

    @Column(name = "Patient_Marital_status")
    private String maritalStatus;

    @Column(name = "Patient_Birth_Date")
    private LocalDate birthDate;

    @Column(name = "Patient_Address")
    private String address;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Blood_Id")
    private BloodType bloodType;

    @ManyToMany
    @JoinTable(name = "Patient_Diseases",
            joinColumns = @JoinColumn(name = "Patient_id"),
            inverseJoinColumns = @JoinColumn(name = "Disease_ID"))
    @OrderBy("name")
    private Set<Disease> diseases = new LinkedHashSet<>();

    public Integer getId() {
        return id;
    }

    public String getSsn() {
        return ssn;
    }

    public void setSsn(String ssn) {
        this.ssn = ssn;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getMaritalStatus() {
        return maritalStatus;
    }

    public void setMaritalStatus(String maritalStatus) {
        this.maritalStatus = maritalStatus;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public BloodType getBloodType() {
        return bloodType;
    }

    public void setBloodType(BloodType bloodType) {
        this.bloodType = bloodType;
    }

    public Set<Disease> getDiseases() {
        return diseases;
    }
}
