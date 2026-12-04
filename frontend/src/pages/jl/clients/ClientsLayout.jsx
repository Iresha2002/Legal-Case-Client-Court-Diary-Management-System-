import { useEffect, useState } from 'react';
import { Outlet, useOutletContext } from 'react-router-dom';
import { createClient, listClients, updateClient as updateClientApi } from '../../../api/clients.js';

function toClientModel(client) {
  return {
    ...client,
    name: client.fullName,
    contactNo: client.phone ?? '',
    status: client.status ?? 'Active',
  };
}

function toApiPayload(values) {
  return {
    fullName: values.fullName,
    nicOrPassport: values.nicOrPassport,
    phone: values.contactNo,
    email: values.email || null,
    address: values.address,
  };
}

// Holds the client list for all /clients pages, backed by /api/v1/clients.
export default function ClientsLayout() {
  const { session } = useOutletContext();
  const [clients, setClients] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    let active = true;
    listClients(session.token)
      .then((data) => {
        if (!active) return;
        setClients(data.map(toClientModel));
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

  const addClient = async (values) => {
    const saved = await createClient(session.token, toApiPayload(values));
    setClients((list) => [toClientModel({ ...values, ...saved }), ...list]);
  };

  const updateClient = async (id, values) => {
    const updated = await updateClientApi(session.token, id, toApiPayload(values));
    setClients((list) =>
      list.map((c) => (c.id === id ? toClientModel({ ...c, ...values, ...updated }) : c)),
    );
  };

  return <Outlet context={{ clients, loading, loadError, addClient, updateClient }} />;
}
