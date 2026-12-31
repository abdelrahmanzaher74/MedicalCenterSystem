package com.medical.model;

/** What an account is allowed to do. The rules are in web/SecurityFilter, api/ApiServlet and the services. */
public enum Role {
    ADMIN, RECEPTION, DOCTOR, PATIENT
}
