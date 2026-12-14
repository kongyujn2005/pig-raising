package com.mes.common;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 统一日期时间格式：yyyy-MM-dd HH:mm:ss（兼容 ISO 的 T 分隔符输入）
 */
@Configuration
public class JacksonConfig {

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> {
            builder.serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(DATE_TIME));
            builder.deserializerByType(LocalDateTime.class, new LenientLocalDateTimeDeserializer());
            builder.serializerByType(LocalDate.class, new LocalDateSerializer(DATE));
            builder.deserializerByType(LocalDate.class, new LocalDateDeserializer(DATE));
        };
    }

    /**
     * 同时接受 "2026-12-08 09:00:00"、"2026-12-08T09:00:00" 与 "2026-12-08"
     */
    public static class LenientLocalDateTimeDeserializer extends JsonDeserializer<LocalDateTime> {
        @Override
        public LocalDateTime deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            String text = parser.getText();
            if (text == null || text.trim().isEmpty()) {
                return null;
            }
            String value = text.trim().replace('T', ' ');
            try {
                if (value.length() <= 10) {
                    return LocalDate.parse(value, DATE).atStartOfDay();
                }
                if (value.length() == 16) {
                    return LocalDateTime.parse(value + ":00", DATE_TIME);
                }
                return LocalDateTime.parse(value, DATE_TIME);
            } catch (Exception e) {
                throw new IOException("日期格式不正确：" + text, e);
            }
        }
    }
}
