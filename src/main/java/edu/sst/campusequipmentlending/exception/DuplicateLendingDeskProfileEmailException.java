package edu.sst.campusequipmentlending.exception;

public class DuplicateLendingDeskProfileEmailException extends RuntimeException {

    public DuplicateLendingDeskProfileEmailException(String email) {
        super("Contact email is already in use: " + email);
    }

    public DuplicateLendingDeskProfileEmailException(String email, Throwable cause) {
        super("Contact email is already in use: " + email, cause);
    }
}
