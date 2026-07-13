package com.haiying.kingdee.service;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MaterialCodeNormalizerTest {

    private final MaterialCodeNormalizer normalizer = new MaterialCodeNormalizer(200);

    @Test
    void trimsAndDeduplicatesWhileKeepingOrder() {
        List<String> result = normalizer.normalize(
                Arrays.asList(" 100002 ", "100001", "100002")
        );

        assertEquals(Arrays.asList("100002", "100001"), result);
    }

    @Test
    void rejectsBlankCode() {
        assertThrows(
                IllegalArgumentException.class,
                () -> normalizer.normalize(Arrays.asList("100001", " "))
        );
    }

    @Test
    void acceptsTwoHundredInputs() {
        String[] values = new String[200];
        Arrays.fill(values, "100001");

        assertEquals(1, normalizer.normalize(Arrays.asList(values)).size());
    }

    @Test
    void rejectsMoreThanTwoHundredInputsBeforeDeduplication() {
        String[] values = new String[201];
        Arrays.fill(values, "100001");

        assertThrows(
                IllegalArgumentException.class,
                () -> normalizer.normalize(Arrays.asList(values))
        );
    }
}
