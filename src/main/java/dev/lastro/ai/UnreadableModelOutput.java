package dev.lastro.ai;

public class UnreadableModelOutput extends RuntimeException {

    public UnreadableModelOutput(String message) {
        super(message);
    }
}
