package com.haiying.kingdee.gateway;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BillQueryResponseParserTest {

    private final BillQueryResponseParser parser =
            new BillQueryResponseParser(new Gson());
    private final List<String> fields =
            Arrays.asList("FMATERIALID", "FNumber", "FName");

    @Test
    void parsesNamedObjectRows() {
        List<List<Object>> rows = parser.parse(
                "[{\"FMATERIALID\":1376340,\"FNumber\":\"100101010100001\","
                        + "\"FName\":\"X850 material\"}]",
                fields
        );

        assertEquals(1376340L, rows.get(0).get(0));
        assertEquals("100101010100001", rows.get(0).get(1));
        assertEquals("X850 material", rows.get(0).get(2));
    }

    @Test
    void parsesPositionalArrayRows() {
        List<List<Object>> rows = parser.parse(
                "[[1376340,\"100101010100001\",\"X850 material\"]]",
                fields
        );

        assertEquals("X850 material", rows.get(0).get(2));
    }

    @Test
    void parsesKeyValueRowsIgnoringFieldNameCase() {
        List<List<Object>> rows = parser.parse(
                "[[{\"Key\":\"FMATERIALID\",\"Value\":1376340},"
                        + "{\"Key\":\"FNUMBER\",\"Value\":\"100101010100001\"},"
                        + "{\"Key\":\"FNAME\",\"Value\":\"X850 material\"}]]",
                fields
        );

        assertEquals("100101010100001", rows.get(0).get(1));
        assertEquals("X850 material", rows.get(0).get(2));
    }

    @Test
    void unwrapsLocalizedValues() {
        List<List<Object>> rows = parser.parse(
                "[{\"FMATERIALID\":1,\"FNumber\":\"M001\","
                        + "\"FName\":{\"Key\":2052,\"Value\":\"Material name\"}}]",
                fields
        );

        assertEquals("Material name", rows.get(0).get(2));
    }

    @Test
    void rejectsKingdeeBusinessErrorInsteadOfTreatingItAsADataRow() {
        assertThrows(
                IllegalArgumentException.class,
                () -> parser.parse(
                        "[{\"Status\":{\"ErrorCode\":500,\"IsSuccess\":false,"
                                + "\"Errors\":[{\"Message\":\"business object not found\"}]}}]",
                        fields
                )
        );
    }
}
