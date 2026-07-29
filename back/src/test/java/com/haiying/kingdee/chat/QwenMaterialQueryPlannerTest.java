package com.haiying.kingdee.chat;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QwenMaterialQueryPlannerTest {

    @Test
    void extractsJsonWhenModelAddsCodeFenceOrExplanation() {
        String json = QwenMaterialQueryPlanner.firstJsonObject(
                "```json\n{\"action\":\"SEARCH\",\"conditions\":[]}\n```"
        );
        assertThat(json).isEqualTo(
                "{\"action\":\"SEARCH\",\"conditions\":[]}"
        );
    }

    @Test
    void rejectsIncompleteJson() {
        assertThatThrownBy(
                () -> QwenMaterialQueryPlanner.firstJsonObject("{\"action\":\"SEARCH\"")
        ).isInstanceOf(IllegalArgumentException.class);
    }
}
