package com.longcare.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 信创（国产化）四层适配矩阵声明与数据库方言解耦组件（FR-27 / NFR-15 / AC-26）。
 */
@Component
public class DialectAdapterConfig {

    public enum DbVendor {
        H2_PG, POSTGRESQL, DM8, KINGBASE_ES, OPENGAUSS
    }

    private final DbVendor activeVendor;

    public DialectAdapterConfig(@Value("${longcare.xinchuang.db-vendor:H2_PG}") String vendor) {
        this.activeVendor = DbVendor.valueOf(vendor.toUpperCase());
    }

    public DbVendor getActiveVendor() {
        return activeVendor;
    }

    public Map<String, Object> getXinchuangMatrix() {
        return Map.of(
                "activeDbVendor", activeVendor.name(),
                "cpu", List.of("x86_64", "鲲鹏 Kunpeng ARM64", "飞腾 Phytium", "海光 Hygon", "兆芯 Zhaoxin"),
                "os", List.of("Linux / Container", "银河麒麟 Kylin V10", "统信 UOS", "openEuler"),
                "database", List.of("PostgreSQL 16", "达梦 DM8", "人大金仓 KingbaseES V8/V9", "openGauss"),
                "middleware", List.of("Tomcat 10", "东方通 TongWeb", "金蝶 Apusic", "Redis / Kafka"),
                "crypto", List.of("SM2 (验签/签章)", "SM3 (摘要/防篡改哈希链)", "SM4 (传输/落盘加密)")
        );
    }
}
