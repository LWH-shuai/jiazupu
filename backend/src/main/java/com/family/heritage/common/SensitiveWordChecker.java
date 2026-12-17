package com.family.heritage.common;

import com.family.heritage.exception.BizException;

import java.util.Set;

/**
 * 敏感词校验：内置基础词库，投稿/评论/留言等内容提交前统一调用。
 * 命中敏感词直接抛业务异常，给出友好提示（而非数据库报错或 500）。
 */
public final class SensitiveWordChecker {

    /** 基础敏感词库（可按需扩充；统一小写/简体，匹配时原文包含即命中） */
    private static final Set<String> WORDS = Set.of(
            // 赌博类
            "赌博", "博彩", "赌场", "网赌", "下注", "老虎机", "轮盘", "六合彩", "外围球",
            // 色情低俗类
            "裸聊", "援交", "卖淫", "嫖娼", "约炮", "一夜情", "色情服务",
            // 毒品违禁类
            "冰毒", "摇头丸", "大麻", "吸毒", "贩毒", "买毒品", "枪支", "弹药", "军火", "买卖枪",
            // 诈骗传销类
            "刷单", "刷信誉", "诈骗", "传销", "洗钱", "跑分", "套路贷", "裸贷", "杀猪盘",
            // 黑产广告类
            "代开发票", "办证刻章", "监听", "跟踪定位服务", "买凶", "代报复",
            // 其他违法类
            "器官买卖", "代孕", "买卖人口", "封建迷信算命转账",
            // 辱骂脏话类（选词避开高误伤组合，如单独"妈的"会拦住"我妈的遗物"）
            "傻逼", "煞笔", "沙雕", "傻卵", "憨批", "二逼", "装逼", "脑残", "弱智", "白痴",
            "蠢货", "蠢猪", "废物", "废柴", "混蛋", "王八蛋", "滚蛋", "滚你妈的",
            "杂种", "野种", "畜生", "畜牲", "狗东西", "狗日的", "狗屁", "狗屎", "放狗屁",
            // 侮辱称呼类
            "贱人", "贱货", "婊子", "婊砸", "骚货", "浪货", "破鞋", "绿茶婊", "心机婊",
            "人渣", "渣滓", "败类", "老不死", "死胖子", "丑八怪",
            // 涉及家人与威胁恐吓类
            "他妈的", "你妈的", "特么的", "尼玛", "泥马", "卧槽", "我操", "操你", "操你妈",
            "草泥马", "草你妈", "干你娘", "干你妈", "艹你妈", "日你妈", "你大爷",
            "去死", "找死", "该死", "打死你", "砍死你", "弄死你", "杀了你"
    );

    /** 命中提示语 */
    private static final String MESSAGE = "内容包含违规词汇，请修改后重试";

    /**
     * 否定/禁止前缀豁免：命中词的前一个字为以下字符时，视为正当表述而非违规，
     * 跳过该处命中。如家训族规中的"戒赌博""禁争讼"，以及"反诈骗""防传销""拒绝博彩"等。
     */
    private static final String EXEMPT_PREFIXES = "戒禁反防拒无别莫勿非不";

    private SensitiveWordChecker() {
    }

    /**
     * 校验一个或多个文本字段，任一命中敏感词即抛业务异常。
     * 例：SensitiveWordChecker.check(dto.getTitle(), dto.getContent(), dto.getTags())
     */
    public static void check(String... texts) {
        if (texts == null) {
            return;
        }
        for (String text : texts) {
            if (text == null || text.isBlank()) {
                continue;
            }
            for (String word : WORDS) {
                int from = 0;
                int idx;
                // 逐处判断：带否定前缀的出现（如"戒赌博"）豁免，其余出现仍拦截
                while ((idx = text.indexOf(word, from)) >= 0) {
                    if (!isExempted(text, idx)) {
                        throw new BizException(ResultCode.PARAM_ERROR, MESSAGE);
                    }
                    from = idx + 1;
                }
            }
        }
    }

    /** 判断 text 中 wordStart 处开始的敏感词出现是否被否定前缀豁免（true=豁免跳过） */
    private static boolean isExempted(String text, int wordStart) {
        if (wordStart <= 0) {
            return false;
        }
        return EXEMPT_PREFIXES.indexOf(text.charAt(wordStart - 1)) >= 0;
    }
}
