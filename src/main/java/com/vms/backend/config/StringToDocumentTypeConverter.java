package com.vms.backend.config;

import com.vms.backend.entity.DocumentType;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class StringToDocumentTypeConverter implements Converter<String, DocumentType> {

    @Override
    public DocumentType convert(String source) {
        if (source == null || source.trim().isEmpty()) {
            return null;
        }
        return DocumentType.fromString(source);
    }
}
