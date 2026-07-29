package com.haiying.kingdee.chat;

import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MaterialQueryPlanValidatorTest {

    private final ModuleDefinition module = module();
    private final MaterialQueryPlanValidator validator =
            new MaterialQueryPlanValidator(new MaterialValueNormalizer());

    @Test
    void appliesDefaultColumnsAndNormalizesStatus() {
        MaterialQueryPlan raw = new MaterialQueryPlan();
        raw.setAction("SEARCH");
        raw.setConditions(Arrays.asList(
                new QueryCondition("FDocumentStatus", "EQ", "已审核")
        ));

        MaterialQueryPlan validated = validator.validate(raw, module);

        assertThat(validated.getConditions().get(0).getValue()).isEqualTo("C");
        assertThat(validated.getSelectFields()).containsExactly(
                "FNumber", "FName", "F_zjk_paihao", "F_zjk_gfh", "FDocumentStatus"
        );
        assertThat(validated.getLimit()).isEqualTo(50);
    }

    @Test
    void rejectsFieldsOutsideConfiguration() {
        MaterialQueryPlan raw = new MaterialQueryPlan();
        raw.setAction("SEARCH");
        raw.setConditions(Arrays.asList(
                new QueryCondition("FID OR 1=1", "EQ", "1")
        ));

        assertThatThrownBy(() -> validator.validate(raw, module))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不允许查询字段");
    }

    static ModuleDefinition module() {
        return new ModuleDefinition(
                "materials", "物料", "BD_MATERIAL", "FMATERIALID",
                "FNumber", "FName", "物料编码 / 名称", "物料名称", "请输入物料编码",
                Arrays.asList(
                        new FieldDefinition("FNumber", "编码", "text", true),
                        new FieldDefinition("FName", "名称", "text", true),
                        new FieldDefinition("F_zjk_paihao", "牌号", "text", true),
                        new FieldDefinition("F_zjk_gfh", "规范号", "text", true),
                        new FieldDefinition("FDocumentStatus", "数据状态", "status", true),
                        new FieldDefinition("FSafeStock", "安全库存", "number", true)
                )
        );
    }
}
