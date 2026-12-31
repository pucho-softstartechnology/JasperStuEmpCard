package com.softstar.jaspercard.service;

/** The kinds of card. The code starts the names of the kind's design files. */
public enum CardKind {

    STUDENT("student"),
    EMPLOYEE("employee");

    private final String code;

    CardKind(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
