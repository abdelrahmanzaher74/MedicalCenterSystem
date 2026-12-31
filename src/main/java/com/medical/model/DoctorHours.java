package com.medical.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalTime;

/** When a doctor receives patients on one day of the week. Weekday 1 is Monday and 7 is Sunday. */
@Entity
@Table(name = "Doctor_hours")
@IdClass(DoctorHours.Key.class)
public class DoctorHours {

    @Id
    @Column(name = "Doctor_id")
    private Integer doctorId;

    @Id
    @Column(name = "Weekday")
    private Integer weekday;

    @Column(name = "Start_time")
    private LocalTime start;

    @Column(name = "End_time")
    private LocalTime end;

    protected DoctorHours() {
    }

    public DoctorHours(int doctorId, int weekday, LocalTime start, LocalTime end) {
        this.doctorId = doctorId;
        this.weekday = weekday;
        this.start = start;
        this.end = end;
    }

    public Integer getDoctorId() {
        return doctorId;
    }

    public Integer getWeekday() {
        return weekday;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    public record Key(Integer doctorId, Integer weekday) implements Serializable {
    }
}
