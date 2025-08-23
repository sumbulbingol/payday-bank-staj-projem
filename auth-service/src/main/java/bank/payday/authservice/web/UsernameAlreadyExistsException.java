package bank.payday.authservice.web;

public class UsernameAlreadyExistsException extends RuntimeException {
    public UsernameAlreadyExistsException(String msg) { super(msg); }
}