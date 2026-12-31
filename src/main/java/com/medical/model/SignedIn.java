package com.medical.model;

/**
 * Who is asking. Every page and every API call works with this, and it is always read from the database,
 * never from what the browser or the app sends.
 */
public record SignedIn(int accountId, String username, String name, Role role,
                       Integer patientId, Integer doctorId, boolean demo) {

    public boolean is(Role... allowed) {
        for (Role each : allowed) {
            if (role == each) {
                return true;
            }
        }
        return false;
    }

    /** The passwords of the demo accounts are public, so they cannot delete. The demo admin can only look. */
    public boolean mayDelete() {
        return !demo;
    }

    public boolean mayChange() {
        return !(demo && role == Role.ADMIN);
    }

    // The pages read values through getters
    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role.name();
    }

    public boolean isDemo() {
        return demo;
    }
}
