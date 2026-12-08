package com.github.yeungluhyun.core.response;

import lombok.Data;

import java.io.Serializable;
@Data
public class ResponseData implements Serializable {

    public static final Integer SUCCESS_CODE = 200;
    public static final String SUCCESS_MESSAGE = "成功";
    public static final Integer ERROR_CODE = 500;
    public static final String ERROR_MESSAGE = "失败";

    private Boolean success;
    private Integer code;
    private String message;
    private Object data;


    public ResponseData(Boolean success, Integer code, String message, Object data) {
        this.success = success;
        this.code = code;
        this.message = message;
        this.data = data;
    }
}
