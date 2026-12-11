package com.github.yeungluhyun.service.config;

import com.github.yeungluhyun.service.entity.IOFeature;
import com.github.yeungluhyun.service.entity.PiIoEntity;
import com.github.yeungluhyun.service.repositry.DriverBoardRepository;
import com.github.yeungluhyun.service.repositry.PiIORepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
@Component
@Startup
public class ResbarypiGpioHolder implements StartUpTask{

    private static final int PIN_COUNT = 40;

    @Resource
    PiIORepository piIORepository;

    @Resource
    DriverBoardRepository driverBoardRepository;

    static final String driverBoardName = "树莓派";


    @Override
    public void execute() {
        // 以物理引脚号（address）为唯一键做 upsert：存在则更新，不存在才新增。
        // 这里用 findAll（不过滤 deleted），否则被软删的行会被当成不存在而重复插入。
        Map<Integer, PiIoEntity> existByAddress = new HashMap<>();
        Map<Integer, PiIoEntity> legacyById = new HashMap<>();
        for (var entity : piIORepository.findAll()) {
            if (entity.getAddress() != null) {
                existByAddress.putIfAbsent(entity.getAddress(), entity);
            } else {
                // 兼容旧数据：address 为空时，id 即引脚号
                legacyById.putIfAbsent(entity.id, entity);
            }
        }

        var db = driverBoardRepository.findByBoardName(driverBoardName);

        List<PiIoEntity> pinList = new ArrayList<>(PIN_COUNT);
        for (int i = 1; i <= PIN_COUNT; i++) {
            var pinEntity = existByAddress.get(i);
            if (pinEntity == null) pinEntity = legacyById.get( i);
            // 不存在才新增；id 由数据库生成，不能手动预置，否则 CrudRepository.save
            // 会走 merge 对不存在的行执行 update 而抛 StaleObjectStateException。
            if (pinEntity == null) pinEntity = new PiIoEntity();
            pinEntity.setAddress(i);
            pinEntity.setDriverBoard(db);

            switch (i){
                case 1, 2,4,17 -> pinEntity.setFeature(IOFeature.POWER);
                case 6,9,14,20,25,30,34,39 -> pinEntity.setFeature(IOFeature.GROUND);

                case 3,5,27,28 -> pinEntity.setFeature(IOFeature.I2C);
                case 7,29 -> pinEntity.setFeature(IOFeature.GPCLK);
                case 31 -> pinEntity.setFeature(IOFeature.GPCL2);
                case 8 -> pinEntity.setFeature(IOFeature.UART_TX);
                case 10 -> pinEntity.setFeature(IOFeature.UART_RX);
                case 11, 13,15,16,18,22,36,37 -> pinEntity.setFeature(IOFeature.DIDO);
                case 12,32,33,35 -> pinEntity.setFeature(IOFeature.PWM);
                case 19,21,23,24,26 -> pinEntity.setFeature(IOFeature.SPI);
                case 38 -> pinEntity.setFeature(IOFeature.PCM_IN);
                case 40 -> pinEntity.setFeature(IOFeature.PCM_OUT);
            }
            pinList.add(pinEntity);
        }
        pinList = piIORepository.saveAll(pinList);
    }
}
