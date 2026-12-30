package com.moaft.domain.material.enums;


import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class MimeTypeConverter implements AttributeConverter<MimeType, String> {

    // 저장할 때: PNG → "image/png"
    @Override
    public String convertToDatabaseColumn(MimeType mimeType) {
        return mimeType == null ? null : mimeType.getMimeType();
    }

    // 읽을 때: "image/png" → PNG
    @Override
    public MimeType convertToEntityAttribute(String value) {
        return value == null ? null : MimeType.from(value);
    }
}
