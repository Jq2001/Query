package com.haiying.kingdee.chat;

import java.util.ArrayList;
import java.util.List;

public class MaterialQueryPlan {

    private String action;
    private String logic;
    private List<QueryCondition> conditions = new ArrayList<QueryCondition>();
    private List<String> selectFields = new ArrayList<String>();
    private Integer limit;
    private String clarificationQuestion;

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getLogic() {
        return logic;
    }

    public void setLogic(String logic) {
        this.logic = logic;
    }

    public List<QueryCondition> getConditions() {
        return conditions;
    }

    public void setConditions(List<QueryCondition> conditions) {
        this.conditions = conditions;
    }

    public List<String> getSelectFields() {
        return selectFields;
    }

    public void setSelectFields(List<String> selectFields) {
        this.selectFields = selectFields;
    }

    public Integer getLimit() {
        return limit;
    }

    public void setLimit(Integer limit) {
        this.limit = limit;
    }

    public String getClarificationQuestion() {
        return clarificationQuestion;
    }

    public void setClarificationQuestion(String clarificationQuestion) {
        this.clarificationQuestion = clarificationQuestion;
    }

    public MaterialQueryPlan copy() {
        MaterialQueryPlan result = new MaterialQueryPlan();
        result.action = action;
        result.logic = logic;
        result.limit = limit;
        result.clarificationQuestion = clarificationQuestion;
        result.selectFields = selectFields == null
                ? new ArrayList<String>()
                : new ArrayList<String>(selectFields);
        result.conditions = new ArrayList<QueryCondition>();
        if (conditions != null) {
            for (QueryCondition condition : conditions) {
                result.conditions.add(condition.copy());
            }
        }
        return result;
    }

    static Object copyValue(Object value) {
        if (value instanceof List) {
            return new ArrayList<Object>((List<?>) value);
        }
        return value;
    }
}
