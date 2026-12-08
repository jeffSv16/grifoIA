package dev.lastro.documents;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class MissingDocument extends RuntimeException {

    public MissingDocument(String id) {
        super("Documento não encontrado: " + id);
    }
}
