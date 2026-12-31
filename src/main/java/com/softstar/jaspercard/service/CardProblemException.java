package com.softstar.jaspercard.service;

import org.springframework.http.HttpStatus;

/** A card that cannot be made for a reason the service can name, with what to do about it. */
public class CardProblemException extends RuntimeException {

    private final HttpStatus status;
    private final String whatToDo;

    public CardProblemException(HttpStatus status, String what, String whatToDo) {
        super(what);
        this.status = status;
        this.whatToDo = whatToDo;
    }

    public HttpStatus status() {
        return status;
    }

    public String whatToDo() {
        return whatToDo;
    }
}
