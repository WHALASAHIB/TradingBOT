/** Spring Boot 3 / RFC7807 often uses `detail`; older APIs use `message`. */
export function apiErrorMessage(error, fallback = "Request failed") {
  const d = error?.response?.data;
  if (d == null) {
    return error?.message || fallback;
  }
  if (typeof d === "string") {
    return d;
  }
  if (typeof d === "object") {
    return d.detail || d.message || d.title || fallback;
  }
  return fallback;
}
