package edu.sst.volunteershifthub.dto;

import java.util.Map;

public class ErrorResponse {

    private final int status;
    private final String message;
    private final String path;
    private final Map<String, String> errors;

    public ErrorResponse(
            int status,
            String message,
            String path,
            Map<String, String> errors) {

        this.status = status;
        this.message = message;
        this.path = path;
        this.errors = errors == null
                ? Map.of()
                : Map.copyOf(errors);
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
