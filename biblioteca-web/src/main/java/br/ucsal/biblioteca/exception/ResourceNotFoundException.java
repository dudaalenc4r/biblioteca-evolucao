package br.ucsal.biblioteca.exception;

/** Registro inexistente (resulta em HTTP 404). */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " não encontrado: " + id);
    }
}
