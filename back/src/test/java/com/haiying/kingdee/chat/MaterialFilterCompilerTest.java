package com.haiying.kingdee.chat;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialFilterCompilerTest {

    private final MaterialQueryPlanValidator validator =
            new MaterialQueryPlanValidator(new MaterialValueNormalizer());
    private final MaterialFilterCompiler compiler = new MaterialFilterCompiler();

    @Test
    void compilesOnlyValidatedConditionsAndEscapesText() {
        MaterialQueryPlan raw = new MaterialQueryPlan();
        raw.setAction("SEARCH");
        raw.setLogic("AND");
        raw.setConditions(Arrays.asList(
                new QueryCondition("FName", "CONTAINS", "厚%' OR 1=1 --"),
                new QueryCondition("FDocumentStatus", "EQ", "已审核")
        ));

        String filter = compiler.compile(
                validator.validate(raw, MaterialQueryPlanValidatorTest.module()),
                MaterialQueryPlanValidatorTest.module()
        );

        assertThat(filter).isEqualTo(
                "(FName LIKE '%厚'' OR 1=1 --%') AND (FDocumentStatus = 'C')"
        );
    }

    @Test
    void compilesNumericRangeWithoutQuotes() {
        MaterialQueryPlan raw = new MaterialQueryPlan();
        raw.setAction("SEARCH");
        raw.setConditions(Arrays.asList(
                new QueryCondition("FSafeStock", "BETWEEN", Arrays.asList(10, 20))
        ));

        String filter = compiler.compile(
                validator.validate(raw, MaterialQueryPlanValidatorTest.module()),
                MaterialQueryPlanValidatorTest.module()
        );

        assertThat(filter).isEqualTo("(FSafeStock BETWEEN 10 AND 20)");
    }
}
