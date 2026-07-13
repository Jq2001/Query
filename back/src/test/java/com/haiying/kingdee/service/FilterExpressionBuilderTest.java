package com.haiying.kingdee.service;

import com.haiying.kingdee.module.ModuleDefinition;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FilterExpressionBuilderTest {

    private final ModuleDefinition module =
            new ModuleDefinition(
                    "materials",
                    "物料",
                    "BD_Material",
                    "FMATERIALID",
                    "FNumber",
                    "FName",
                    "物料编码 / 名称",
                    "物料名称",
                    "请输入物料编码",
                    Collections.emptyList()
            );

    @Test
    void buildsContainsFilterForBusinessCodeAndName() {
        assertThat(FilterExpressionBuilder.contains(module, "1001"))
                .isEqualTo(
                        "(FNumber LIKE '%1001%' OR FName LIKE '%1001%')"
                );
    }

    @Test
    void stripsWildcardCharactersAndEscapesQuotes() {
        assertThat(FilterExpressionBuilder.contains(module, "A_%'B"))
                .isEqualTo(
                        "(FNumber LIKE '%A''B%' OR FName LIKE '%A''B%')"
                );
    }

    @Test
    void onlyAcceptsNumericFids() {
        assertThat(FilterExpressionBuilder.ids(module, Arrays.asList("100001", "100002")))
                .isEqualTo("FMATERIALID IN (100001,100002)");

        assertThatThrownBy(
                () -> FilterExpressionBuilder.ids(module, Arrays.asList("100001 OR 1=1"))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void buildsExactBusinessCodeFilter() {
        assertThat(FilterExpressionBuilder.businessCodes(
                module,
                Arrays.asList("100101010100001", "WL-'A")
        )).isEqualTo("FNumber IN ('100101010100001','WL-''A')");
    }
}
