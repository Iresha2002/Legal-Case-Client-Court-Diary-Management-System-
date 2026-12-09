import { useEffect, useState } from 'react';
import { createCase, listCases, updateCase as updateCaseApi } from '../api/cases.js';
import { CasesContext } from './casesContext.js';

const EMPTY_DETAILS = { hearings: [], notes: [], documents: [] };

function toUiStatus(status, lifecycleStatus) {
  if (status === 'past' || lifecycleStatus === 'Closed') return 'Closed';
  if (lifecycleStatus === 'Filed' || lifecycleStatus === 'Draft') return 'Pending';
  return 'Ongoing';
}

function toBackendStatus(uiStatus) {
  if (uiStatus === 'Closed') return { status: 'past', lifecycleStatus: 'Closed' };
  if (uiStatus === 'Pending') return { status: 'ongoing', lifecycleStatus: 'Filed' };
  return { status: 'ongoing', lifecycleStatus: 'Active' };
}

function toCaseModel(apiCase, extras = {}) {
  return {
    backendId: apiCase.id,
    id: apiCase.caseNumber,
    type: apiCase.caseType,
    court: apiCase.courtName,
    status: toUiStatus(apiCase.status, apiCase.lifecycleStatus),
    lifecycleStatus: apiCase.lifecycleStatus,
    assignedToMe: apiCase.assignedToMe ?? true,
    clientId: apiCase.clientId ?? null,
    clientName: apiCase.clientName ?? null,
    lawyer: extras.lawyer ?? (apiCase.assignments?.[0]?.name || ''),
    title: extras.title ?? '',
    description: extras.description ?? '',
    filedOn: extras.filedOn ?? '',
    priority: extras.priority ?? '',
  };
}

function toApiPayload(values) {
  const { status, lifecycleStatus } = toBackendStatus(values.status);
  return {
    caseNumber: values.id,
    caseType: values.type,
    courtName: values.court,
    judge: values.judge || null,
    courtRoom: values.courtRoom || null,
    defendant: values.defendant || null,
    status,
    lifecycleStatus,
    clientId: Number(values.clientId),
    leadLawyerId: values.lawyer ? Number(values.lawyer) : null,
  };
}

// Keeps the cases, and each case's hearings, diary notes and documents, backed by /api/v1/cases.
export default function CasesProvider({ session, children }) {
  const [cases, setCases] = useState([]);
  const [details, setDetails] = useState({});
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    let active = true;
    listCases(session.token)
      .then((data) => {
        if (!active) return;
        setCases(data.map((item) => toCaseModel(item)));
        setLoadError('');
      })
      .catch((error) => {
        if (!active) return;
        setLoadError(error.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [session.token]);

  const addCase = async (values) => {
    const saved = await createCase(session.token, toApiPayload(values));
    setCases((list) => [toCaseModel(saved, values), ...list]);
  };

  const updateCase = async (oldCaseNumber, values) => {
    const existing = cases.find((item) => item.id === oldCaseNumber);
    if (!existing?.backendId) {
      throw new Error('Case not found.');
    }
    const updated = await updateCaseApi(session.token, existing.backendId, toApiPayload(values));
    setCases((list) =>
      list.map((item) => (item.id === oldCaseNumber ? toCaseModel(updated, { ...existing, ...values }) : item)),
    );
    if (values.id && values.id !== oldCaseNumber) {
      setDetails((all) => {
        if (!all[oldCaseNumber]) return all;
        const { [oldCaseNumber]: moved, ...rest } = all;
        return { ...rest, [values.id]: moved };
      });
    }
  };

  const getDetails = (caseId) => details[caseId] ?? EMPTY_DETAILS;

  const updateDetails = (caseId, updater) => {
    setDetails((all) => ({ ...all, [caseId]: updater(all[caseId] ?? EMPTY_DETAILS) }));
  };

  return (
    <CasesContext.Provider value={{ cases, loading, loadError, addCase, updateCase, getDetails, updateDetails }}>
      {children}
    </CasesContext.Provider>
  );
}
