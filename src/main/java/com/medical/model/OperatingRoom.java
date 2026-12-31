package com.medical.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "Operating_room")
public class OperatingRoom {

    @Id
    @Column(name = "Room_id")
    private Integer id;

    @Column(name = "Room_Name")
    private String name;

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
