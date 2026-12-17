package com.family.heritage.common;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * sort_year 自动提取工具：从日期信息推导数值年份，避免手填缺漏错漏
 */
public final class SortYearHelper {

    /** 文本中的 4 位年份（1900-2099） */
    private static final Pattern YEAR_PATTERN = Pattern.compile("(19|20)\\d{2}");

    private SortYearHelper() {
    }

    /**
     * 从时间描述文本（如「1960s」「1912 年民国初年」）提取首个 4 位年份；无则返回 null
     */
    public static Integer extractYear(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher matcher = YEAR_PATTERN.matcher(text);
        return matcher.find() ? Integer.valueOf(matcher.group()) : null;
    }
}
