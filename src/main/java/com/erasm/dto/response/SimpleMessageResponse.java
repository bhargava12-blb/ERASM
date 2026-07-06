package com.erasm.dto.response;

/** Generic wrapper used for endpoints that only need to confirm an action succeeded. */
public class SimpleMessageResponse {

    private String message;

    public SimpleMessageResponse() {
    }

    public SimpleMessageResponse(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
