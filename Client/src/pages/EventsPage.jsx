import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarX } from 'lucide-react';
import EmptyState from '../components/common/EmptyState';
import EventCard from '../components/events/EventCard';
import EventsLayout from '../components/events/EventsLayout';
import { eventService } from '../services/eventService';
import './EventsPage.css';

const FILTERS = [
  { id: 'ALL', label: 'All events' },
  { id: 'Fundraiser', label: 'Fundraisers' },
  { id: 'Outreach', label: 'Outreach' },
  { id: 'Workshop', label: 'Workshops' },
];

export default function EventsPage({ user }) {
  const [events, setEvents] = useState(null); // null while loading
  const [error, setError] = useState(null);
  const [filter, setFilter] = useState('ALL');

  useEffect(() => {
    eventService
      .getUpcomingEvents()
      .then(setEvents)
      .catch((err) => setError(err.message));
  }, []);

  const visible = (events || []).filter((e) => filter === 'ALL' || e.type === filter);

  return (
    <EventsLayout user={user}>
      <div className="tk-events-header">
        <div>
          <h1 className="tk-events-title">Community events</h1>
          <p className="tk-events-subtitle">Find an event and reserve your seat.</p>
        </div>
        {user && (
          <div className="tk-events-links">
            <Link to="/my-events" className="tk-events-manage-link">
              My events
            </Link>
            {user.admin && (
              <Link to="/admin/events" className="tk-events-manage-link">
                Manage events
              </Link>
            )}
          </div>
        )}
      </div>

      <div className="tk-events-filters" role="group" aria-label="Filter by event type">
        {FILTERS.map(({ id, label }) => (
          <button
            key={id}
            type="button"
            aria-pressed={filter === id}
            className={`tk-events-filter ${filter === id ? 'tk-events-filter--active' : ''}`}
            onClick={() => setFilter(id)}
          >
            {label}
          </button>
        ))}
      </div>

      {error && (
        <p className="tk-events-message tk-events-message--error" role="alert">
          Could not load events: {error}
        </p>
      )}
      {!events && !error && <p className="tk-events-loading">Loading events…</p>}
      {events && visible.length === 0 && (
        <EmptyState icon={CalendarX} title="No events here yet" description="Try another type or check back soon." />
      )}
      <div className="tk-events-grid">
        {visible.map((event) => (
          <EventCard key={event.id} event={event} />
        ))}
      </div>
    </EventsLayout>
  );
}
