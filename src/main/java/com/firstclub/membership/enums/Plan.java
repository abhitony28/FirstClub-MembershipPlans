package com.firstclub.membership.enums;

public enum Plan {
    MONTHLY(30), QUARTERLY(90), YEARLY(365);
    final int days;

    Plan(int days) {
        this.days = days;
    }

    public int getDays() {
        return days;
    }
}
