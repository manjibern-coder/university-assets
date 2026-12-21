package com.manji.universityassets.common;

import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

/**
 * 单据/资产编码生成工具
 */
public final class BillCodeUtils {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private BillCodeUtils() {
    }

    /**
     * 生成「前缀 + yyyyMMdd + 4位流水号」格式编码
     */
    public static String nextDailyCode(String prefixTag, Function<String, String> maxCodeFinder) {
        String prefix = prefixTag + LocalDate.now().format(DATE_FORMAT);
        String maxCode = maxCodeFinder.apply(prefix);
        int nextSeq = 1;
        if (StringUtils.hasText(maxCode) && maxCode.length() > prefix.length()) {
            try {
                nextSeq = Integer.parseInt(maxCode.substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                nextSeq = 1;
            }
        }
        return String.format("%s%04d", prefix, nextSeq);
    }
}
