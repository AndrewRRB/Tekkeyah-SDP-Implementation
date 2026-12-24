import { useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import AdminLayout from '../components/admin/AdminLayout';
import Button from '../components/common/Button';
import Card from '../components/common/Card';
import CreateEventForm from '../components/events/CreateEventForm';
import ManageEventPanel from '../components/events/ManageEventPanel';
import { eventService } from '../services/eventService';
import { EVENT_STATUS } from '../utils/event';
import '../components/events/EventsLayout.css'; // the message styles of the form and the panel
import './AdminEventsPage.css';

export default function AdminEventsPage({ user }) {
  const [events, setEvents] = useState([]);
  const [selectedId, setSelectedId] = useState(null); // null = show the create form
  const [error, setError] = useState(null);

  useEffect(() => {
    eventService
      .getEvents()
      .then(setEvents)
      .catch((err) => setError(err.message));
  }, []);

  const handleCreate = async (form) => {
    const created = await eventService.createEvent(form);
    setEvents((prev) => [...prev, created]);
    setSelectedId(created.id);
  };

  const handleChanged = (changed) => setEvents((prev) => prev.map((e) => (e.id === changed.id ? changed : e)));

  const selected = events.find((e) => e.id === selectedId);

  return (
    <AdminLayout
      user={user}
      subtitle="Schedule events and run them from start to finish."
      actions={
        selected && (
          <Button iconLeft={<Plus size={17} />} onClick={() => setSelectedId(null)}>
            New event
          </Button>
        )
      }
    >
      {error && (
        <p className="tk-admin-notice tk-admin-notice--error" role="alert">
          Could not load events: {error}
        </p>
      )}

      <div className="tk-admin-events">
        <Card padding="sm">
          {events.length === 0 && <p className="tk-admin-events__empty">Your events will be listed here.</p>}
          <ul className="tk-admin-events__list">
            {events.map((event) => (
              <li key={event.id}>
                <button
                  type="button"
                  aria-pressed={event.id === selectedId}
                  className={`tk-admin-events__item ${event.id === selectedId ? 'tk-admin-events__item--active' : ''}`}
                  onClick={() => setSelectedId(event.id)}
                >
                  <strong>{event.title}</strong>
                  <span>
                    {event.type}, {EVENT_STATUS[event.status].label.toLowerCase()}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </Card>

        <Card padding="lg">
          {selected ? (
            <ManageEventPanel key={selected.id} event={selected} onEventChanged={handleChanged} />
          ) : (
            <>
              <h2 className="tk-admin-events__form-title">New event</h2>
              <CreateEventForm onCreate={handleCreate} />
            </>
          )}
        </Card>
      </div>
    </AdminLayout>
  );
}
