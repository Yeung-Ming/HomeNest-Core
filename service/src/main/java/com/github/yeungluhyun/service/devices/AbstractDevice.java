package com.github.yeungluhyun.service.devices;

import java.io.Serializable;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.function.Function;

import cn.hutool.core.date.DateTime;
import com.github.yeungluhyun.service.entity.*;

import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.*;


public abstract class AbstractDevice {

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("H:mm[:ss]");

    Timer temporaryOpenTimer;

    Timer temporaryCloseTimer;

    Timer openTimer;

    Timer closeTimer;

    /**
     * 设备实体
     */
   public final DeviceEntity deviceEntity;

    /**
     * 树莓派上下文
     */
    Context context;

    /**
     * 开关输出
     */
    volatile DigitalOutput switchOutput;

    /**
     * 开关输入
     */
    volatile DigitalInput switchInput;


    final Semaphore openSemaphore = new Semaphore(1);

    public AbstractDevice(DeviceEntity deviceEntity, Context context) {
        this.deviceEntity = deviceEntity;
        this.context = context;
    }

    /**
     * 开关状态
     */
    private volatile boolean deviceOpen;


    public Boolean open(boolean open) {

        if (deviceEntity.getSwitchEntity() == null)
            throw new IllegalStateException(deviceEntity.getName() + "未绑定开关");

        try {
            openSemaphore.acquire();
            // 绑定输出
            if (switchOutput == null)
                switchOutput = context.dout().create(deviceEntity.getSwitchEntity().getDoAddress().getAddress());
            // 绑定输入
            if (switchInput == null && this.deviceEntity.getSwitchEntity() != null && deviceEntity.getSwitchEntity().getDiAddress() != null) {
                switchInput = context.din().create(deviceEntity.getSwitchEntity().getDiAddress().getAddress());
                // 定义输入事件
                switchInput.addListener(this::switchListener);
            }

            switch (deviceEntity.getSwitchEntity().getDiTriggerMethod()) {
                case TriggerMethod.Height -> {
                    switchOutput = open ? switchOutput.high() : switchOutput.low();
                }
                case TriggerMethod.Low -> {
                    switchOutput = open ? switchOutput.low() : switchOutput.high();
                }
                default -> throw new IllegalStateException(
                        deviceEntity.getName() + " 未知触发方式: " + deviceEntity.getSwitchEntity().getDiTriggerMethod());
            }

            this.deviceOpen = open;


        } catch (IllegalStateException | InterruptedException exception) {
            if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new IllegalStateException(MessageFormat.format("IO开启失败:%s", exception.getMessage()));
        } finally {
            openSemaphore.release();
        }

        return open;
    }

    /**
     * 开关输入监听
     *
     * @param digitalStateChangeEvent
     */
    protected void switchListener(DigitalStateChangeEvent digitalStateChangeEvent) {
        if (TriggerMethod.isHight(this.deviceEntity.getSwitchEntity().getDiTriggerMethod())) {
            deviceOpen = digitalStateChangeEvent.state().isHigh();
        } else if (TriggerMethod.isLow(this.deviceEntity.getSwitchEntity().getDiTriggerMethod())) {
            deviceOpen = digitalStateChangeEvent.state().isLow();
        }

    }

    /**
     * 是否已经打开
     *
     * @return true 开  false 关
     */
    public Boolean isOpen() {
        return deviceOpen;
    }

    /**
     * 释放设备占用的资源：取消全部定时器，并关闭已创建的 GPIO 句柄。
     * <p>设备被 {@code evict}/重建时必须调用，否则旧实例的 Timer 会继续触发，造成“幽灵开关”。</p>
     */
    public void close() {
        cancelTimer(temporaryOpenTimer);
        temporaryOpenTimer = null;
        cancelTimer(temporaryCloseTimer);
        temporaryCloseTimer = null;
        cancelTimer(openTimer);
        openTimer = null;
        cancelTimer(closeTimer);
        closeTimer = null;

        DigitalOutput output = switchOutput;
        switchOutput = null;
        if (output != null) {
            try {
                output.shutdown(context);
            } catch (Exception ignore) {
                // 释放失败不应阻断设备失效流程
            }
        }

        DigitalInput input = switchInput;
        switchInput = null;
        if (input != null) {
            try {
                input.shutdown(context);
            } catch (Exception ignore) {
                // 释放失败不应阻断设备失效流程
            }
        }

        deviceOpen = false;
    }

    private static void cancelTimer(Timer timer) {
        if (timer != null) timer.cancel();
    }


    /**
     * 短时间内定时开关
     *
     * @param time 单位毫秒
     */
    public void temporarySwitchTimerTask(boolean open, long time) {
        if(time <=0) throw new IllegalArgumentException("time 必须 > 0");
        var timer = new Timer(this.deviceEntity.getName() + "：临时定时开关代码：" + (open ? "开" : "关") + "设备", true);
        var task = new TimerTask() {

            @Override
            public void run() {
                try {
                    open(open);
                } catch (Exception ignore) {
                }

            }
        };
        timer.schedule(task, time);

        if (open) {
            if (temporaryOpenTimer != null) temporaryOpenTimer.cancel();
            temporaryOpenTimer = timer;
        } else {
            if (temporaryCloseTimer != null) temporaryCloseTimer.cancel();
            temporaryCloseTimer = timer;
        }
    }

    /**
     * 配置定时开或者定时关 （长期）
     *
     * @param taskRule   开关规则
     * @param ignoreList 日期忽略
     * @param endThen    日期忽略结束
     */
    public void configSwitchTimerTask(List<SwitchTimerTaskRule> taskRule, List<TimerTaskIgnore> ignoreList, Consumer<TimerTaskIgnore> endThen) {
        if (taskRule == null || taskRule.isEmpty()) throw new IllegalArgumentException("taskRule不允许为空");
        final var ctx = SomeContext.current();
        taskRule.forEach(s -> {

            var t = new TimerTask() {
                @Override
                public void run() {
                    try {
                        // 按星期几忽略
                        var today = DateTime.now().dayOfWeek();
                        var isoDayToday = today == 1 ? 7 : today - 1;
                        if ((s.getDay() & (1 << (isoDayToday - 1))) == 0) {
                            return;
                        }
                        // 按照日期忽略
                        if (ignoreList != null && !ignoreList.isEmpty()) {
                            var todayIgnore = ignoreList.stream().filter(item -> {
                                var date = LocalDate.parse(item.ignoreDate, TimerTaskIgnore.dtfm);
                                return date.isEqual(DateTime.now().toLocalDateTime().toLocalDate());
                            }).findFirst().orElse(null);
                            if (todayIgnore != null) {

                                final var ignore = todayIgnore;
                                Thread.ofVirtual().start(() -> {
                                    try (AutoCloseable scope = ctx != null ? ctx.attach() : () -> {
                                    }) {
                                        if (endThen != null) endThen.accept(ignore);
                                    } catch (Throwable e) {
                                        // TODO： 打印日志
                                    }

                                });
                                return;
                            }
                        }
                        // 执行
                        var originStatus = isOpen();
                        open(s.open);
                        if (s.duration > 0) { // 持续多长时间恢复状态
                            temporarySwitchTimerTask(originStatus, s.duration);
                        }
                    } catch (Exception e) {
                        //TODO: 打印Timer中的异常日志
                    }
                }
            };
            var now = LocalDateTime.now();
            var nextRunTime = LocalDateTime.of(now.toLocalDate(), LocalTime
                    .parse(s.getTimeString(),TIME_FORMATTER));
            if (!nextRunTime.isAfter(now)) {
                nextRunTime = nextRunTime.plusDays(1);
            }
            var time = DateTime.from(nextRunTime.atZone(ZoneId.systemDefault()).toInstant());
            /*
            在有夏令时的部署环境里，切换日那天的执行时刻会偏移 ±1 小时。国内无 DST，不影响；如果将来可能部署到欧美，
            就得改成"每次 run() 里重新计算 nextRunTime 再 schedule 一次"的自我重排模式。
            */
            var timer = new Timer(true);
            timer.schedule(t, time, 86400000L);

            if (s.open) {
                if (openTimer != null) openTimer.cancel();
                openTimer = timer;
            } else {
                if (closeTimer != null) closeTimer.cancel();
                closeTimer = timer;
            }
        });
    }


    static final class SomeContext {
        private static final ThreadLocal<SomeContext> LOCAL = new ThreadLocal<>();

        private final String traceId;
        private final String userId;

        private SomeContext(String traceId, String userId) {
            this.traceId = traceId;
            this.userId = userId;
        }

        public static SomeContext current() {
            return LOCAL.get();
        }

        public String traceId() {
            return traceId;
        }

        public String userId() {
            return userId;
        }

        /**
         * 在虚拟线程里恢复当前上下文，try-with-resources 自动清理
         */
        public AutoCloseable attach() {
            SomeContext previous = LOCAL.get();
            LOCAL.set(this);
            return () -> {
                if (previous != null) LOCAL.set(previous);
                else LOCAL.remove();
            };
        }
    }
}
