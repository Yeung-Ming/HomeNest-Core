package com.github.yeungluhyun.service.entity;

public enum TriggerMethod {

    UNKNEW,
    Height,
    Low;

     TriggerMethod(){}

   public static boolean isHight(TriggerMethod method)
    {
        return method.equals(TriggerMethod.Height);
    }

    public static boolean isLow(TriggerMethod method)
    {
        return method.equals(TriggerMethod.Low);
    }

    public static boolean unKnow(TriggerMethod method){
         return method.equals(TriggerMethod.UNKNEW);
    }
}
