package com.vms.backend.config;

import com.vms.backend.entity.DriverStatus;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class StringToDriverStatusConverter implements Converter<String, DriverStatus> {

    @Override
    public DriverStatus convert(String source) {
        if (source == null || source.trim().isEmpty()) {
            return null;
        }
        return DriverStatus.fromString(source);
    }
}
