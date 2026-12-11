package com.github.yeungluhyun.service.views;

import com.github.yeungluhyun.service.entity.IOFeature;

public interface IoResultView {

    long getId();

    int getVersion();

    Boolean getDeleted();

    Integer getAddress();

    IOFeature getFeature();

    String getDescription();

    String getDriverBoard();

    boolean isUsed();
}
