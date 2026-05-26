package com.calligraphy.common.constant;

import java.util.LinkedHashMap;
import java.util.Map;

public final class BizConstants {

    private BizConstants() {}

    // ── 阶段 ──
    public static final String STAGE_TRAINING = "training_camp";
    public static final String STAGE_COMPANION = "companion_camp";
    public static final String STAGE_MEMBER = "member_service";

    public static final String[] STAGES = {STAGE_TRAINING, STAGE_COMPANION, STAGE_MEMBER};

    private static final Map<String, String> STAGE_NAME_MAP = new LinkedHashMap<>() {{
        put(STAGE_TRAINING, "训练营");
        put(STAGE_COMPANION, "陪伴营");
        put(STAGE_MEMBER, "会员服务");
    }};

    public static String stageName(String code) {
        return STAGE_NAME_MAP.getOrDefault(code, code);
    }

    public static String[] stageNames() {
        return STAGE_NAME_MAP.values().toArray(new String[0]);
    }

    // ── 产品类型 ──
    public static final String PRODUCT_980 = "980套餐";
    public static final String PRODUCT_3980 = "3980套餐";

    // ── 成交状态 ──
    public static final String DEAL_NONE = "none";
    public static final String DEAL_980 = "deal_980";
    public static final String DEAL_3980 = "deal_3980";
    public static final String DEAL_REPEAT = "repeat";

    private static final Map<String, String> DEAL_NAME_MAP = new LinkedHashMap<>() {{
        put(DEAL_NONE, "未成交");
        put(DEAL_980, "980 成交");
        put(DEAL_3980, "3980 成交");
        put(DEAL_REPEAT, "复购");
    }};

    public static String dealName(String code) {
        return DEAL_NAME_MAP.getOrDefault(code, code);
    }

    // ── 阶段递进 ──
    public static String nextStage(String currentStage) {
        if (STAGE_TRAINING.equals(currentStage)) return STAGE_COMPANION;
        if (STAGE_COMPANION.equals(currentStage)) return STAGE_MEMBER;
        return STAGE_TRAINING;
    }

    public static String stageFromTeamName(String teamName) {
        if (teamName == null) return STAGE_TRAINING;
        if (teamName.contains("训练营")) return STAGE_TRAINING;
        if (teamName.contains("陪伴营")) return STAGE_COMPANION;
        if (teamName.contains("会员")) return STAGE_MEMBER;
        return STAGE_TRAINING;
    }
}
