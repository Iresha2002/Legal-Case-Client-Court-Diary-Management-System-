import { useEffect, useState } from 'react';
import { Link, useOutletContext } from 'react-router-dom';
import {
  ArrowUpRight,
  Bell,
  BriefcaseBusiness,
  Building2,
  CalendarDays,
  FileText,
  Gavel,
  Scale,
  Users,
} from 'lucide-react';
import { listActivityHistory } from '../../api/activity.js';
import { listReminders } from '../../api/reminders.js';
import Card from '../../components/ui/Card.jsx';
import StatCard from '../../components/ui/StatCard.jsx';
import CasesOverview from '../../components/dashboard/CasesOverview.jsx';
import RecentActivity from '../../components/dashboard/RecentActivity.jsx';
import MiniCalendar from '../../components/dashboard/MiniCalendar.jsx';
import { useCases } from '../../state/casesContext.js';
import { formatDate, toDateValue } from '../../utils/format.js';
import { fromDateValue } from './calendar/calendarHelpers.js';
import { reminderStatus } from './reminders/reminderOptions.js';

// Icons for each case type, as in the Figma "Cases by Type" card.
const TYPE_ICONS = {
  civil: Scale,
  criminal: Gavel,
  family: Users,
  land: FileText,
  administrative: Building2,
};

const DASHBOARD_TYPES = [
  { type: 'civil', label: 'Civil' },
  { type: 'criminal', label: 'Criminal' },
  { type: 'family', label: 'Family' },
  { type: 'land', label: 'Land' },
  { type: 'administrative', label: 'Administrative' },
];

// "Tuesday, 22 September 2026"
function formatToday() {
  return new Date().toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
}

function CaseTypeCard({ type, label, count }) {
  const Icon = TYPE_ICONS[type];
  return (
    <Link
      to={`/cases?type=${type}`}
      className="group flex flex-col gap-4 rounded-sm border border-border-default bg-bg-surface p-4 transition-colors hover:bg-border-default"
    >
      <span className="flex items-center gap-2 text-body font-medium text-text-primary">
        {Icon && <Icon size={18} aria-hidden="true" />}
        {label}
      </span>
      <span className="flex items-end justify-between gap-2">
        <span className="flex flex-col">
          <span className="text-[32px] leading-[40px] font-bold text-text-primary">{count}</span>
          <span className="text-caption text-text-secondary">{count === 1 ? 'case' : 'cases'}</span>
        </span>
        <span className="mb-3 flex size-[30px] items-center justify-center rounded-full border border-border-default bg-bg-surface">
          <ArrowUpRight size={15} aria-hidden="true" />
        </span>
      </span>
    </Link>
  );
}

// Figma "JL 01 Dashboard". Computes stats, charts, calendar dates, and recent activity from live APIs.
export default function DashboardPage() {
  const { session } = useOutletContext();
  const { cases, getDetails } = useCases();
  const [reminders, setReminders] = useState([]);
  const [recentActivity, setRecentActivity] = useState([]);

  useEffect(() => {
    if (!session?.token) return undefined;
    let active = true;
    Promise.all([listReminders(session.token), listActivityHistory(session.token)])
      .then(([reminderData, activityData]) => {
        if (!active) return;
        setReminders(reminderData);
        setRecentActivity(
          activityData.slice(0, 5).map((item) => ({
            id: item.id,
            title: item.newValue || item.activity,
            description: item.caseNumber ? `${item.caseNumber} · ${item.userName}` : item.userName,
            time: `${formatDate(item.date, { short: true })}, ${String(item.time || '').slice(0, 5)}`,
          })),
        );
      })
      .catch(() => {
        // Keep empty lists if request fails.
      });
    return () => {
      active = false;
    };
  }, [session?.token]);

  const now = new Date();
  const todayStr = toDateValue(now);

  const myCases = cases.filter((c) => c.assignedToMe);
  const totalClients = new Set(myCases.map((c) => c.clientId).filter(Boolean)).size;

  const allMyHearings = myCases.flatMap((c) => getDetails(c.id).hearings);
  const upcomingHearings = allMyHearings.filter((h) => h.status !== 'Completed');
  const hearingsToday = upcomingHearings.filter((h) => h.date === todayStr).length;
  const hearingDates = allMyHearings.map((h) => fromDateValue(h.date)).filter(Boolean);

  const reminderModels = reminders.map((r) => ({
    date: r.reminderDate,
    time: r.reminderTime ? String(r.reminderTime).slice(0, 5) : '',
    status: r.status,
  }));
  const openReminders = reminderModels.filter((r) => r.status !== 'Completed');
  const overdueReminders = openReminders.filter((r) => reminderStatus(r, now) === 'Overdue').length;

  const casesByType = DASHBOARD_TYPES.map((t) => ({
    ...t,
    count: myCases.filter((c) => c.type?.toLowerCase() === t.type).length,
  }));

  const casesByStatus = [
    { status: 'ongoing', label: 'Ongoing', count: myCases.filter((c) => c.status === 'Ongoing').length },
    { status: 'pending', label: 'Pending', count: myCases.filter((c) => c.status === 'Pending').length },
    { status: 'closed', label: 'Closed', count: myCases.filter((c) => c.status === 'Closed').length },
  ];

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-[28px] leading-[36px] font-bold text-text-primary">Dashboard</h1>
        <p className="flex items-center gap-2 rounded-sm border border-border-default bg-bg-surface px-4 py-3 text-body font-medium text-text-primary">
          <CalendarDays size={20} aria-hidden="true" />
          {formatToday()}
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Total Cases" value={myCases.length} note="Assigned to you" icon={BriefcaseBusiness} />
        <StatCard label="Total Clients" value={totalClients} note="Across your cases" icon={Users} />
        <StatCard
          label="Upcoming Hearings"
          value={upcomingHearings.length}
          note={`${hearingsToday} scheduled today`}
          icon={CalendarDays}
        />
        <StatCard
          label="Open Reminders"
          value={openReminders.length}
          note={`${overdueReminders} overdue`}
          icon={Bell}
        />
      </div>

      <Card title="Cases by Type">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
          {casesByType.map((item) => (
            <CaseTypeCard key={item.type} {...item} />
          ))}
        </div>
      </Card>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2 xl:grid-cols-[304fr_452fr_388fr]">
        <Card title="Cases Overview">
          <CasesOverview items={casesByStatus} />
        </Card>
        <Card title="Recent Activity">
          <RecentActivity items={recentActivity} />
        </Card>
        <Card
          title="Court Calendar"
          action={
            <Link to="/calendar" className="text-caption font-medium text-text-primary hover:underline">
              Full calendar
            </Link>
          }
        >
          <MiniCalendar markedDates={hearingDates} />
        </Card>
      </div>
    </div>
  );
}
