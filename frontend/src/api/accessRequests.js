const API_ROOT = '/api/v1';

const NETWORK_ERROR = 'Cannot reach the server. Please check your connection and try again.';
const UNKNOWN_ERROR = 'Something went wrong. Please try again.';

async function request(path, { method = 'GET', body, token } = {}) {
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${API_ROOT}${path}`, {
      method,
      headers,
      body: body ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new Error(NETWORK_ERROR);
  }

  const data = response.status === 204 ? null : await response.json().catch(() => null);
  if (!response.ok) {
    throw new Error(data?.message ?? UNKNOWN_ERROR);
  }
  return data;
}

export function listIncomingAccessRequests(token) {
  return request('/access-requests/incoming', { token });
}

export function listMyAccessRequests(token) {
  return request('/access-requests/mine', { token });
}

export function createAccessRequest(token, payload) {
  return request('/access-requests', { method: 'POST', body: payload, token });
}

export function decideAccessRequest(token, id, status) {
  return request(`/access-requests/${id}`, { method: 'PATCH', body: { status }, token });
}
