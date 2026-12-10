import { useEffect, useState } from 'react';
import {
  createAccessRequest,
  decideAccessRequest,
  listIncomingAccessRequests,
  listMyAccessRequests,
} from '../api/accessRequests.js';
import { AccessRequestsContext } from './accessRequestsContext.js';

function toRequestModel(item) {
  return {
    id: item.id,
    caseId: item.caseNumber,
    backendCaseId: item.caseId,
    requestedBy: item.requestedBy,
    role: item.requesterRole,
    assignedTo: item.assignedTo || 'Assigned Lawyer',
    access: item.requestedAccess,
    reason: item.reason,
    date: item.createdAt ? item.createdAt.slice(0, 10) : '',
    status: item.status,
  };
}

// Keeps the incoming requests and the user's own requests backed by /api/v1/access-requests.
export default function AccessRequestsProvider({ session, children }) {
  const [incoming, setIncoming] = useState([]);
  const [mine, setMine] = useState([]);

  useEffect(() => {
    if (!session?.token) return undefined;
    let active = true;
    Promise.all([listIncomingAccessRequests(session.token), listMyAccessRequests(session.token)])
      .then(([incomingData, mineData]) => {
        if (!active) return;
        setIncoming(incomingData.map(toRequestModel));
        setMine(mineData.map(toRequestModel));
      })
      .catch(() => {
        // Keep empty lists if request fails.
      });
    return () => {
      active = false;
    };
  }, [session?.token]);

  // values: { backendCaseId, caseId, assignedTo, access, reason }
  const sendRequest = async (values) => {
    const saved = await createAccessRequest(session.token, {
      caseId: values.backendCaseId,
      requestedAccess: values.access,
      reason: values.reason,
    });
    setMine((list) => [toRequestModel(saved), ...list]);
  };

  // status: 'Approved' or 'Rejected'
  const decideRequest = async (id, status) => {
    const updated = await decideAccessRequest(session.token, id, status);
    const model = toRequestModel(updated);
    setIncoming((list) => list.map((r) => (r.id === id ? model : r)));
  };

  // The user's pending request for a case, if there is one.
  const pendingRequestFor = (caseId) => mine.find((r) => r.caseId === caseId && r.status === 'Pending');

  return (
    <AccessRequestsContext.Provider value={{ incoming, mine, sendRequest, decideRequest, pendingRequestFor }}>
      {children}
    </AccessRequestsContext.Provider>
  );
}
