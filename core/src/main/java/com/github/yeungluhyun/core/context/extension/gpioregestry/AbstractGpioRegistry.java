package com.github.yeungluhyun.core.context.extension.gpioregestry;

import com.github.yeungluhyun.core.context.extension.AbstractExtensionBase;
import com.pi4j.context.Context;
import com.pi4j.io.IO;

import java.util.function.Consumer;


/**
 * GPIO注册
 *
 */
@SuppressWarnings("rawtypes")
public abstract class AbstractGpioRegistry<T extends IO> extends AbstractExtensionBase {


    /**
     * GPIO注册后获得的IO对象
     */
    private T io;


    public abstract String deviceName();

    /**
     * 创建树莓派上下文的Bean在创建上下文后会调用的方法
     *
     * @param context 树莓派上下文(自动上下文)
     */
    public void registry(Context context) {
        T result = gpioRegistry(context);
        if (result == null) throw new RuntimeException("不允许GPIO注册器返回空类型");
        this.io = result;
    }

    protected abstract T gpioRegistry(Context context) throws RuntimeException;

    /**
     * 对树莓派IO进行操作时调用的方法
     *
     * @param operate 操作lambda
     */
    public void ioOperate(final Consumer<T> operate) {
        synchronized (this) {
            operate.accept(this.io);
        }
    }



}
