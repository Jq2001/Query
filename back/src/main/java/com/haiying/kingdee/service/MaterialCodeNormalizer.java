package com.haiying.kingdee.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class MaterialCodeNormalizer {

    private static final int MAX_CODE_LENGTH = 120;

    private final int maxCodes;

    public MaterialCodeNormalizer(
            @Value("${kingdee.query.max-codes-per-request:200}") int maxCodes
    ) {
        if (maxCodes <= 0 || maxCodes > 200) {
            throw new IllegalArgumentException("单次物料查询上限必须在1到200之间");
        }
        this.maxCodes = maxCodes;
    }

    public List<String> normalize(List<String> rawCodes) {
        if (rawCodes == null || rawCodes.isEmpty()) {
            throw new IllegalArgumentException("至少需要输入一个物料编码");
        }
        if (rawCodes.size() > maxCodes) {
            throw new IllegalArgumentException("单次最多查询" + maxCodes + "条记录");
        }

        Set<String> unique = new LinkedHashSet<String>();
        for (String rawCode : rawCodes) {
            if (rawCode == null) {
                throw new IllegalArgumentException("物料编码不能为空");
            }
            String code = rawCode.trim();
            if (code.isEmpty()) {
                throw new IllegalArgumentException("物料编码不能为空");
            }
            if (code.length() > MAX_CODE_LENGTH) {
                throw new IllegalArgumentException("物料编码不能超过120个字符");
            }
            unique.add(code);
        }

        return new ArrayList<String>(unique);
    }
}
