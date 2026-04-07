package com.bigleagues.data;

public enum StatusCode {

    JSON_EXCEPTION(-10),
    UNKNOWN(-1),
    BAD_REQUEST(400),
    UNAUTHORIZED(401),
    PAYMENT_REQUIRED(402),
    FORBIDDEN(403),
    NOT_FOUND(404),
    REQUEST_TIMEOUT(408),
    CONFLICT(409),
    GONE(410),
    IM_A_TEAPOT(418);


    private int code;

    public int getCode(){
        return code;
    }

    private StatusCode(int code){
        this.code = code;
    }

}
