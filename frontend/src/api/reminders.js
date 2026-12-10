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

export function listReminders(token) {
  return request('/reminders', { token });
}

export function createReminder(token, payload) {
  return request('/reminders', { method: 'POST', body: payload, token });
}

export function updateReminder(token, id, payload) {
  return request(`/reminders/${id}`, { method: 'PUT', body: payload, token });
}

export function updateReminderStatus(token, id, status) {
  return request(`/reminders/${id}/status`, { method: 'PATCH', body: { status }, token });
}

export function deleteReminder(token, id) {
  return request(`/reminders/${id}`, { method: 'DELETE', token });
}
