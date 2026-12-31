package com.medical.model;

/** REQUESTED by the doctor, then PLANNED by reception, then RUNNING and DONE. */
public enum OperationStatus {
    REQUESTED, PLANNED, RUNNING, DONE, CANCELLED
}
