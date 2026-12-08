package com.github.yeungluhyun.core.response;

public class Error extends ResponseData {
    public Error(String message) {
        super(false, ResponseData.ERROR_CODE, message, null);
    }

    public Error() {
        super(false, ResponseData.ERROR_CODE, ResponseData.ERROR_MESSAGE, null);
    }
}
