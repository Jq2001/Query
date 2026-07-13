export class ApiClientError extends Error {
  constructor(message, { code = "REQUEST_FAILED", httpStatus = 0 } = {}) {
    super(message);
    this.name = "ApiClientError";
    this.code = code;
    this.httpStatus = httpStatus;
  }
}

async function request(path, options = {}) {
  const {
    signal: externalSignal,
    timeoutMs = 15000,
    headers,
    ...fetchOptions
  } = options;
  const controller = new AbortController();
  let timedOut = false;

  const abortFromCaller = () => controller.abort();
  if (externalSignal?.aborted) {
    controller.abort();
  } else {
    externalSignal?.addEventListener("abort", abortFromCaller, { once: true });
  }

  const timeoutId = window.setTimeout(() => {
    timedOut = true;
    controller.abort();
  }, timeoutMs);

  try {
    const response = await fetch(path, {
      ...fetchOptions,
      signal: controller.signal,
      headers: {
        "Content-Type": "application/json",
        ...(headers ?? {}),
      },
    });
    const payload = await response.json().catch(() => null);

    if (!response.ok) {
      throw new ApiClientError(
        payload?.message ?? `请求失败（HTTP ${response.status}）`,
        {
          code: payload?.code ?? "HTTP_ERROR",
          httpStatus: response.status,
        },
      );
    }

    return payload;
  } catch (error) {
    if (error?.name === "AbortError") {
      const abortError = new ApiClientError(
        timedOut ? "请求超时，请稍后重试" : "请求已取消",
        { code: timedOut ? "REQUEST_TIMEOUT" : "REQUEST_ABORTED" },
      );
      abortError.name = "AbortError";
      throw abortError;
    }

    if (error instanceof ApiClientError) throw error;
    throw new ApiClientError("无法连接查询服务，请检查后端是否已启动", {
      code: "NETWORK_ERROR",
    });
  } finally {
    window.clearTimeout(timeoutId);
    externalSignal?.removeEventListener("abort", abortFromCaller);
  }
}

export function getModules(signal) {
  return request("/api/modules", { signal, timeoutMs: 8000 });
}

export function getHealth(signal) {
  return request("/api/health", { signal, timeoutMs: 8000 });
}

export function getSuggestions(moduleKey, query, signal) {
  const params = new URLSearchParams({ q: query, limit: "8" });
  return request(
    `/api/modules/${encodeURIComponent(moduleKey)}/suggestions?${params}`,
    { signal, timeoutMs: 8000 },
  );
}

export function getRecords(moduleKey, codes, signal) {
  return request(`/api/modules/${encodeURIComponent(moduleKey)}/records`, {
    method: "POST",
    body: JSON.stringify({ codes }),
    signal,
    timeoutMs: 20000,
  });
}
