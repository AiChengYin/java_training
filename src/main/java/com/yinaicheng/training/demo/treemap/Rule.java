package com.yinaicheng.training.demo.treemap;

public class Rule {
    private final String version;

    public Rule(String version) {
        this.version = version;
    }

    public String getVersion() {
        return version;
    }

    @Override
    public String toString() {
        return "Rule{version='" + version + "'}";
    }
}
