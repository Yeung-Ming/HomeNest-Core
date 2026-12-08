package com.github.yeungluhyun.core.response;

public class Success extends ResponseData {

    public Success(Object data){
        super(true,ResponseData.SUCCESS_CODE,ResponseData.SUCCESS_MESSAGE,data);
    }

    @SuppressWarnings("unused")
    public Success(){
        super(true,ResponseData.SUCCESS_CODE,ResponseData.SUCCESS_MESSAGE,null);
    }


}
