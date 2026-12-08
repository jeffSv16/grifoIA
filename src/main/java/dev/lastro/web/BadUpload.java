package dev.lastro.web;

public class BadUpload extends RuntimeException {

    public BadUpload(String message) {
        super(message);
    }
}
