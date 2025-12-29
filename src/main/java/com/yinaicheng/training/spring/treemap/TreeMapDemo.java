package com.yinaicheng.training.spring.treemap;
import java.time.LocalDateTime;
/*
场景背景（真实感）

你在做一个 计费 / 策略 / 风控系统（这类系统你应该很熟），规则会按时间生效：

每个规则有一个「生效时间点」

查询时：
👉 给定一个时间 t，要找到 t 时刻正在生效的那条规则

规则可能会动态新增、回滚、覆盖

示例数据：

生效时间	规则版本
2025-01-01 00:00	v1
2025-03-01 00:00	v2
2025-06-01 00:00	v3

如果现在时间是 2025-04-10
👉 应该返回 v2
 */
public class TreeMapDemo {

    public static void main(String[] args) {
        RuleManager manager = new RuleManager();

        manager.addRule(
                LocalDateTime.of(2025, 1, 1, 0, 0),
                new Rule("v1")
        );
        manager.addRule(
                LocalDateTime.of(2025, 3, 1, 0, 0),
                new Rule("v2")
        );
        manager.addRule(
                LocalDateTime.of(2025, 6, 1, 0, 0),
                new Rule("v3")
        );

        LocalDateTime queryTime = LocalDateTime.of(2025, 4, 10, 12, 0);

        Rule rule = manager.getRuleAt(queryTime);
        System.out.println("当前生效规则：" + rule);
    }
}
