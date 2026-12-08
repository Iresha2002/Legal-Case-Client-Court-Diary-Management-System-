const CASES_URL = '/api/v1/cases';

const NETWORK_ERROR = 'Cannot reach the server. Please check your connection and try again.';
const UNKNOWN_ERROR = 'Something went wrong. Please try again.';

async function request(path, { method = 'GET', body, token } = {}) {
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${CASES_URL}${path}`, {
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

export function listCases(token) {
  return request('', { token });
}

export function getCase(token, id) {
  return request(`/${id}`, { token });
}

export function createCase(token, legalCase) {
  return request('', { method: 'POST', body: legalCase, token });
}

export function updateCase(token, id, legalCase) {
  return request(`/${id}`, { method: 'PUT', body: legalCase, token });
}
