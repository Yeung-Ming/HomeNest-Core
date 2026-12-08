package com.github.yeungluhyun.service.entity;

public enum TriggerMethod {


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


}
