import { useCallback, useEffect, useState } from 'react';
import { createCase, listCases, updateCase as updateCaseApi } from '../api/cases.js';
import {
  fetchDocumentBlobUrl,
  listCaseDocuments,
  uploadCaseDocument,
} from '../api/documents.js';
import { createCaseHearing, listCalendarHearings, updateHearing } from '../api/hearings.js';
import { createCaseNote, deleteNote as deleteNoteApi, listCaseNotes } from '../api/notes.js';
import { formatFileSize } from '../utils/format.js';
import { CasesContext } from './casesContext.js';

const EMPTY_DETAILS = { hearings: [], notes: [], documents: [] };

function serializeNoteText(values) {
  return JSON.stringify({
    title: values.title || '',
    date: values.date || '',
    tag: values.tag || '',
    content: values.content || '',
  });
}

function toNoteModel(apiNote) {
  const createdDate = apiNote.createdAt ? apiNote.createdAt.slice(0, 10) : '';
  try {
    const parsed = JSON.parse(apiNote.noteText);
    if (parsed && typeof parsed === 'object' && 'content' in parsed) {
      return {
        id: apiNote.id,
        title: parsed.title || 'Diary Note',
        date: parsed.date || createdDate,
        tag: parsed.tag || 'General',
        content: parsed.content || '',
        writtenByName: apiNote.writtenByName,
      };
    }
  } catch {
    // Plain-text note saved directly via API
  }
  return {
    id: apiNote.id,
    title: 'Diary Note',
    date: createdDate,
    tag: 'General',
    content: apiNote.noteText || '',
    writtenByName: apiNote.writtenByName,
  };
}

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
  const lead = apiCase.assignments?.[0];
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
    lawyerId: lead?.userId != null ? String(lead.userId) : (extras.lawyerId ?? ''),
    lawyer: lead?.name || extras.lawyerName || '',
    title: extras.title ?? '',
    description: extras.description ?? '',
    filedOn: extras.filedOn ?? '',
    priority: extras.priority ?? '',
  };
}

function toHearingModel(apiHearing) {
  const time = apiHearing.hearingTime ? String(apiHearing.hearingTime).slice(0, 5) : '';
  return {
    id: apiHearing.id,
    date: apiHearing.hearingDate,
    time,
    courtRoom: apiHearing.courtRoomNo ?? '',
    judge: apiHearing.judge ?? '',
    summary: apiHearing.purpose ?? '',
    status: apiHearing.purpose ? 'Completed' : 'Upcoming',
    assignedToMe: apiHearing.assignedToMe ?? true,
    assignedLawyer: apiHearing.assignedLawyer ?? '',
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

// Keeps the cases, and each case's hearings, diary notes and documents, backed by /api/v1/cases & /api/v1/hearings.
export default function CasesProvider({ session, children }) {
  const [cases, setCases] = useState([]);
  const [details, setDetails] = useState({});
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    let active = true;
    Promise.all([listCases(session.token), listCalendarHearings(session.token)])
      .then(([caseData, hearingData]) => {
        if (!active) return;
        setCases(caseData.map((item) => toCaseModel(item)));
        const nextDetails = {};
        hearingData.forEach((h) => {
          const key = h.caseNumber;
          if (!nextDetails[key]) nextDetails[key] = { ...EMPTY_DETAILS, hearings: [] };
          nextDetails[key].hearings.push(toHearingModel(h));
        });
        setDetails(nextDetails);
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

  const addHearing = async (caseNumber, values) => {
    const existing = cases.find((item) => item.id === caseNumber);
    if (!existing?.backendId) {
      throw new Error('Case not found.');
    }
    const saved = await createCaseHearing(session.token, existing.backendId, {
      hearingDate: values.date,
      hearingTime: values.time.length === 5 ? `${values.time}:00` : values.time,
      courtRoomNo: values.courtRoom,
      judge: values.judge,
      purpose: null,
    });
    const model = toHearingModel(saved);
    setDetails((all) => {
      const current = all[caseNumber] ?? EMPTY_DETAILS;
      return { ...all, [caseNumber]: { ...current, hearings: [...current.hearings, model] } };
    });
  };

  const updateHearingSummary = async (caseNumber, hearing, summary) => {
    const updated = await updateHearing(session.token, hearing.id, {
      hearingDate: hearing.date,
      hearingTime: hearing.time.length === 5 ? `${hearing.time}:00` : hearing.time,
      courtRoomNo: hearing.courtRoom,
      judge: hearing.judge,
      purpose: summary,
    });
    const model = toHearingModel(updated);
    setDetails((all) => {
      const current = all[caseNumber] ?? EMPTY_DETAILS;
      return {
        ...all,
        [caseNumber]: {
          ...current,
          hearings: current.hearings.map((h) => (h.id === hearing.id ? model : h)),
        },
      };
    });
  };

  const loadCaseNotes = useCallback(
    async (caseNumber) => {
      const existing = cases.find((item) => item.id === caseNumber);
      if (!existing?.backendId) return;
      const data = await listCaseNotes(session.token, existing.backendId);
      const models = data.map((n) => toNoteModel(n));
      setDetails((all) => {
        const current = all[caseNumber] ?? EMPTY_DETAILS;
        return { ...all, [caseNumber]: { ...current, notes: models } };
      });
    },
    [cases, session.token],
  );

  const addNote = async (caseNumber, values) => {
    const existing = cases.find((item) => item.id === caseNumber);
    if (!existing?.backendId) {
      throw new Error('Case not found.');
    }
    const saved = await createCaseNote(session.token, existing.backendId, {
      noteText: serializeNoteText(values),
      hearingId: null,
    });
    const model = toNoteModel(saved);
    setDetails((all) => {
      const current = all[caseNumber] ?? EMPTY_DETAILS;
      return { ...all, [caseNumber]: { ...current, notes: [model, ...current.notes] } };
    });
  };

  const removeNote = async (caseNumber, noteId) => {
    await deleteNoteApi(session.token, noteId);
    setDetails((all) => {
      const current = all[caseNumber] ?? EMPTY_DETAILS;
      return {
        ...all,
        [caseNumber]: { ...current, notes: current.notes.filter((n) => n.id !== noteId) },
      };
    });
  };

  const loadCaseDocuments = useCallback(
    async (caseNumber) => {
      const existing = cases.find((item) => item.id === caseNumber);
      if (!existing?.backendId) return;
      const data = await listCaseDocuments(session.token, existing.backendId);
      const models = data.map((d) => ({
        id: d.id,
        name: d.fileName,
        type: d.documentTypeName,
        size: formatFileSize(d.fileSize),
        uploadedOn: d.uploadedAt ? d.uploadedAt.slice(0, 10) : '',
        url: null,
        mimeType: '',
      }));
      setDetails((all) => {
        const current = all[caseNumber] ?? EMPTY_DETAILS;
        return { ...all, [caseNumber]: { ...current, documents: models } };
      });
    },
    [cases, session.token],
  );

  const addDocument = async (caseNumber, values) => {
    const existing = cases.find((item) => item.id === caseNumber);
    if (!existing?.backendId) {
      throw new Error('Case not found.');
    }
    const saved = await uploadCaseDocument(session.token, existing.backendId, {
      file: values.file,
      documentType: values.type,
      fileName: values.name,
    });
    const model = {
      id: saved.id,
      name: saved.fileName,
      type: saved.documentTypeName,
      size: formatFileSize(saved.fileSize),
      uploadedOn: saved.uploadedAt ? saved.uploadedAt.slice(0, 10) : values.uploadedOn,
      url: values.url,
      mimeType: values.mimeType,
    };
    setDetails((all) => {
      const current = all[caseNumber] ?? EMPTY_DETAILS;
      return { ...all, [caseNumber]: { ...current, documents: [model, ...current.documents] } };
    });
  };

  const loadDocumentFile = async (caseNumber, doc) => {
    if (doc.url) return doc;
    const { url, mimeType } = await fetchDocumentBlobUrl(session.token, doc.id);
    const updated = { ...doc, url, mimeType };
    setDetails((all) => {
      const current = all[caseNumber] ?? EMPTY_DETAILS;
      return {
        ...all,
        [caseNumber]: {
          ...current,
          documents: current.documents.map((d) => (d.id === doc.id ? updated : d)),
        },
      };
    });
    return updated;
  };

  const getDetails = (caseId) => details[caseId] ?? EMPTY_DETAILS;

  const updateDetails = (caseId, updater) => {
    setDetails((all) => ({ ...all, [caseId]: updater(all[caseId] ?? EMPTY_DETAILS) }));
  };

  return (
    <CasesContext.Provider
      value={{
        cases,
        loading,
        loadError,
        addCase,
        updateCase,
        addHearing,
        updateHearingSummary,
        loadCaseNotes,
        addNote,
        removeNote,
        loadCaseDocuments,
        addDocument,
        loadDocumentFile,
        getDetails,
        updateDetails,
      }}
    >
      {children}
    </CasesContext.Provider>
  );
}
