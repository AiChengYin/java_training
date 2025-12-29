package com.yinaicheng.training.spring.treemap;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public class RuleManager {

    // key：规则生效时间
    // value：规则内容
    private final NavigableMap<LocalDateTime, Rule> ruleTimeline = new TreeMap<>();

    // 添加规则
    public void addRule(LocalDateTime effectiveTime, Rule rule) {
        ruleTimeline.put(effectiveTime, rule);
    }

    // 查询某一时刻生效的规则
    public Rule getRuleAt(LocalDateTime time) {
        // floorEntry：小于等于 time 的最大 entry
        Map.Entry<LocalDateTime, Rule> entry = ruleTimeline.floorEntry(time);
        return entry == null ? null : entry.getValue();
    }
}
