package com.github.yeungluhyun.service.entity;

public enum TriggerMethod {


    Height("高电平触发"),
    Low("低电平触发");
public final String info;
     TriggerMethod(String info){this.info = info;}

   public static boolean isHight(TriggerMethod method)
    {
        return method.equals(TriggerMethod.Height);
    }

    public static boolean isLow(TriggerMethod method)
    {
        return method.equals(TriggerMethod.Low);
    }


}
