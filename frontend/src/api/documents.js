const API_ROOT = '/api/v1';

const NETWORK_ERROR = 'Cannot reach the server. Please check your connection and try again.';
const UNKNOWN_ERROR = 'Something went wrong. Please try again.';

async function request(path, { method = 'GET', body, token } = {}) {
  const headers = {};
  if (body && !(body instanceof FormData)) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${API_ROOT}${path}`, {
      method,
      headers,
      body: body instanceof FormData ? body : body ? JSON.stringify(body) : undefined,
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

export function listCaseDocuments(token, caseId) {
  return request(`/cases/${caseId}/documents`, { token });
}

export function uploadCaseDocument(token, caseId, { file, documentType, fileName }) {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('documentType', documentType);
  if (fileName) formData.append('fileName', fileName);
  return request(`/cases/${caseId}/documents`, { method: 'POST', body: formData, token });
}

export async function fetchDocumentBlobUrl(token, documentId) {
  let response;
  try {
    response = await fetch(`${API_ROOT}/documents/${documentId}/download`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
  } catch {
    throw new Error(NETWORK_ERROR);
  }
  if (!response.ok) {
    const data = await response.json().catch(() => null);
    throw new Error(data?.message ?? UNKNOWN_ERROR);
  }
  const blob = await response.blob();
  return { url: URL.createObjectURL(blob), mimeType: blob.type };
}

export function deleteDocument(token, documentId) {
  return request(`/documents/${documentId}`, { method: 'DELETE', token });
}
