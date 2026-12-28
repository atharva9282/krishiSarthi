const API_BASE = import.meta.env.VITE_API_BASE ?? '';

export class ApiError extends Error {
  constructor(message, { status = 0, fieldErrors = {}, cause } = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
    if (cause !== undefined) this.cause = cause;
  }
}

async function readJson(response) {
  const text = await response.text();
  if (!text) return null;

  try {
    return JSON.parse(text);
  } catch {
    throw new ApiError('Received an invalid response from the server.', {
      status: response.status,
    });
  }
}

function getFieldErrors(payload) {
  return payload?.fieldErrors && typeof payload.fieldErrors === 'object'
    ? payload.fieldErrors
    : {};
}

export async function apiRequest(path, options = {}) {
  const headers = { Accept: 'application/json', ...(options.headers ?? {}) };
  const isFormData = typeof FormData !== 'undefined' && options.body instanceof FormData;

  if (options.body !== undefined && !isFormData && !headers['Content-Type'] && !headers['content-type']) {
    headers['Content-Type'] = 'application/json';
  }

  let response;

  try {
    response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  } catch (error) {
    if (error?.name === 'AbortError') throw error;
    throw new ApiError('Network error. Check your connection and try again.', {
      status: 0,
      cause: error,
    });
  }

  const payload = await readJson(response);

  if (!response.ok) {
    const serverUnavailable = [502, 503, 504].includes(response.status);
    const fallbackMessage = serverUnavailable
      ? 'Unable to reach the server. Check your connection and try again.'
      : `Request failed with status ${response.status}.`;

    throw new ApiError(payload?.message || fallbackMessage, {
      status: response.status,
      fieldErrors: getFieldErrors(payload),
    });
  }

  if (payload?.success === false) {
    throw new ApiError(payload?.message || 'Request failed.', {
      status: response.status,
      fieldErrors: getFieldErrors(payload),
    });
  }

  return payload?.data ?? payload;
}