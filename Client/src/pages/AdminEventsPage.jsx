import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Plus } from 'lucide-react';
import Button from '../components/common/Button';
import Card from '../components/common/Card';
import CreateEventForm from '../components/events/CreateEventForm';
import EventsLayout from '../components/events/EventsLayout';
import ManageEventPanel from '../components/events/ManageEventPanel';
import { eventService } from '../services/eventService';
import { EVENT_STATUS } from '../utils/event';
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
    <EventsLayout user={user}>
      <Link to="/events" className="tk-events-back">
        <ArrowLeft size={16} aria-hidden="true" /> All events
      </Link>
      <div className="tk-events-header">
        <h1 className="tk-events-title">Manage events</h1>
        {selected && (
          <Button iconLeft={<Plus size={17} />} onClick={() => setSelectedId(null)}>
            New event
          </Button>
        )}
      </div>

      {error && (
        <p className="tk-events-message tk-events-message--error" role="alert">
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
    </EventsLayout>
  );
}
