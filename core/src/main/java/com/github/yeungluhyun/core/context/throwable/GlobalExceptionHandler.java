package com.github.yeungluhyun.core.context.throwable;

import com.github.yeungluhyun.core.response.Error;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@SuppressWarnings("unused")
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ServiceException.class)
    public Error systemHandle(ServiceException e){
        return new Error(e.getMessage());
    }


    @ExceptionHandler(Exception.class)
    public Error serviceHandle(Exception e){
        return new Error("服务异常。:"+e.getMessage());
    }
}
