package com.campus.system.service.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.List;

@Component
public class CampusSites {
    public record Site(String school, String campus) {}
    private final List<Site> sites;

    public CampusSites(@Value("${campus.sites:}") String config) {
        sites = Arrays.stream(config.split(",")).filter(entry -> !entry.isBlank()).map(entry -> {
            String[] pair = entry.split("/", 2);
            return new Site(pair[0].trim(),pair.length == 1 ? "" : pair[1].trim());
        }).distinct().toList();
    }

    public List<Site> list() {
        return sites;
    }

    public Site validate(String school, String campus, String studentId) {
        if (school == null || school.isBlank() || school.contains("_") || school.length() > 100 ||
                studentId == null || !studentId.matches("[a-zA-Z0-9-]{1,50}")) {
            throw new IllegalArgumentException("请检查学校和学号，学号仅允许字母、数字和短横线");
        }
        Site site = new Site(school.trim(),campus == null ? "" : campus.trim());
        if (site.campus().length() > 80 || (!sites.isEmpty() && !sites.contains(site))) {
            throw new IllegalArgumentException("请选择本平台开放的学校和校区");
        }
        return site;
    }

    public static String phone(String value) {
        if (value == null || !value.matches("1[3-9][0-9]{9}")) throw new IllegalArgumentException("手机号格式不正确");
        return value;
    }
}
