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

export function listCaseNotes(token, caseId) {
  return request(`/cases/${caseId}/notes`, { token });
}

export function createCaseNote(token, caseId, payload) {
  return request(`/cases/${caseId}/notes`, { method: 'POST', body: payload, token });
}

export function deleteNote(token, noteId) {
  return request(`/notes/${noteId}`, { method: 'DELETE', token });
}
