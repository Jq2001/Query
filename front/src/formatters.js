const STATUS_LABELS = {
  A: "创建",
  B: "审核中",
  C: "已审核",
  D: "重新审核",
  Z: "暂存",
};

const FORBID_STATUS_LABELS = {
  A: "否",
  B: "是",
};

const ERP_CLASS_LABELS = {
  1: "外购",
  2: "自制",
  3: "委外",
  4: "特征",
  5: "虚拟",
  6: "服务",
  7: "一次性",
};

const PLANNING_STRATEGY_LABELS = {
  1: "MRP",
  2: "MPS",
  3: "无",
};

const PLAN_MODE_LABELS = {
  0: "MTS",
  1: "MTO",
  2: "IHT",
};

const ORDER_POLICY_LABELS = {
  0: "LFL(批对批)",
  1: "FOQ(固定批量)",
  2: "POQ(期间订货)",
  3: "ROP(再订货点)",
};

export function formatValue(value, type = "text") {
  if (value === null || value === undefined || value === "") {
    return "—";
  }

  if (type === "date") {
    return String(value).split("T")[0];
  }

  if (type === "datetime") {
    return String(value).replace("T", " ").split(".")[0];
  }

  if (type === "status") {
    return STATUS_LABELS[value] ?? String(value);
  }

  if (type === "forbidStatus") {
    return FORBID_STATUS_LABELS[value] ?? String(value);
  }

  if (type === "erpClass") {
    return ERP_CLASS_LABELS[value] ?? String(value);
  }

  if (type === "planningStrategy") {
    return PLANNING_STRATEGY_LABELS[value] ?? String(value);
  }

  if (type === "planMode") {
    return PLAN_MODE_LABELS[value] ?? String(value);
  }

  if (type === "orderPolicy") {
    return ORDER_POLICY_LABELS[value] ?? String(value);
  }

  if (type === "boolean") {
    if (
      value === true ||
      value === "true" ||
      value === "True" ||
      value === "1" ||
      value === "Y"
    ) {
      return "是";
    }
    if (
      value === false ||
      value === "false" ||
      value === "False" ||
      value === "0" ||
      value === "N"
    ) {
      return "否";
    }
  }

  if (type === "number" && typeof value === "number") {
    return Number.isInteger(value) ? String(value) : String(value);
  }

  return String(value);
}

export function statusTone(value) {
  if (value === "C") return "success";
  if (value === "B") return "pending";
  return "neutral";
}
