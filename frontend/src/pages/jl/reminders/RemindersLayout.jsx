import { useEffect, useState } from 'react';
import { Outlet, useOutletContext } from 'react-router-dom';
import {
  createReminder as createReminderApi,
  deleteReminder as deleteReminderApi,
  listReminders,
  updateReminder as updateReminderApi,
  updateReminderStatus,
} from '../../../api/reminders.js';

function toReminderModel(item) {
  return {
    id: item.id,
    caseId: item.caseNumber || '',
    clientName: item.clientName || '',
    type: item.reminderType,
    title: item.title,
    date: item.reminderDate,
    time: item.reminderTime ? String(item.reminderTime).slice(0, 5) : '',
    notes: item.notes || '',
    status: item.status,
  };
}

function toApiPayload(values) {
  return {
    caseNumber: values.caseId || null,
    clientName: values.clientName || null,
    reminderType: values.type,
    title: values.title,
    reminderDate: values.date,
    reminderTime: values.time.length === 5 ? `${values.time}:00` : values.time,
    notes: values.notes || null,
  };
}

// Holds the reminders for the /reminders pages, backed by /api/v1/reminders.
export default function RemindersLayout() {
  const { session } = useOutletContext();
  const [reminders, setReminders] = useState([]);

  useEffect(() => {
    if (!session?.token) return undefined;
    let active = true;
    listReminders(session.token)
      .then((data) => {
        if (active) setReminders(data.map(toReminderModel));
      })
      .catch(() => {
        // Keep empty list if request fails.
      });
    return () => {
      active = false;
    };
  }, [session?.token]);

  const addReminder = async (values) => {
    const saved = await createReminderApi(session.token, toApiPayload(values));
    setReminders((list) => [toReminderModel(saved), ...list]);
  };

  const updateReminder = async (id, values) => {
    const updated = await updateReminderApi(session.token, id, toApiPayload(values));
    const model = toReminderModel(updated);
    setReminders((list) => list.map((r) => (r.id === id ? model : r)));
  };

  const completeReminder = async (id) => {
    const updated = await updateReminderStatus(session.token, id, 'Completed');
    const model = toReminderModel(updated);
    setReminders((list) => list.map((r) => (r.id === id ? model : r)));
  };

  const reopenReminder = async (id) => {
    const updated = await updateReminderStatus(session.token, id, 'Upcoming');
    const model = toReminderModel(updated);
    setReminders((list) => list.map((r) => (r.id === id ? model : r)));
  };

  const deleteReminder = async (id) => {
    await deleteReminderApi(session.token, id);
    setReminders((list) => list.filter((r) => r.id !== id));
  };

  return (
    <Outlet
      context={{ reminders, addReminder, updateReminder, completeReminder, reopenReminder, deleteReminder }}
    />
  );
}
