package com.github.yeungluhyun.core.io.services;

import com.github.yeungluhyun.service.repositry.PiIORepository;
import com.github.yeungluhyun.service.views.IoResultView;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class IoService {

    private final PiIORepository ioRepository;

    public IoService(PiIORepository ioRepository) {
        this.ioRepository = ioRepository;
    }

    public List<IoResultView> getAllIo(String driverBoard) {
        String filter = (driverBoard == null || driverBoard.isBlank()) ? null : driverBoard;
        return ioRepository.findAllWithUsed(filter);
    }
}
