package com.haiying.kingdee.dto;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

public class RecordRequest {

    @NotEmpty(message = "至少需要输入一个物料编码")
    @Size(max = 200, message = "单次最多查询200条记录")
    private List<String> codes;

    public List<String> getCodes() {
        return codes;
    }

    public void setCodes(List<String> codes) {
        this.codes = codes;
    }
}
