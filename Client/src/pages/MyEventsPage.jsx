import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, CalendarX } from 'lucide-react';
import EmptyState from '../components/common/EmptyState';
import EventCard from '../components/events/EventCard';
import EventsLayout from '../components/events/EventsLayout';
import { eventService } from '../services/eventService';
import './EventsPage.css';
import './MyEventsPage.css';

const isActive = ({ event }) => event.status === 'SCHEDULED' || event.status === 'ON_GOING';

/** Events the signed-in user is registered for. Cancelling is done on the event page. */
export default function MyEventsPage({ user }) {
  const [myEvents, setMyEvents] = useState(null); // null while loading
  const [error, setError] = useState(null);

  useEffect(() => {
    eventService
      .getMyEvents(user.id)
      .then(setMyEvents)
      .catch((err) => setError(err.message));
  }, [user.id]);

  const sections = [
    { title: 'Upcoming', items: (myEvents || []).filter(isActive) },
    { title: 'Past and cancelled', items: (myEvents || []).filter((item) => !isActive(item)) },
  ].filter(({ items }) => items.length > 0);

  return (
    <EventsLayout user={user}>
      <Link to="/events" className="tk-events-back">
        <ArrowLeft size={16} aria-hidden="true" /> All events
      </Link>
      <div className="tk-events-header">
        <div>
          <h1 className="tk-events-title">My events</h1>
          <p className="tk-events-subtitle">Open an event to see its details or cancel your registration.</p>
        </div>
      </div>

      {error && (
        <p className="tk-events-message tk-events-message--error" role="alert">
          Could not load your events: {error}
        </p>
      )}
      {!myEvents && !error && <p className="tk-events-loading">Loading your events…</p>}
      {myEvents?.length === 0 && (
        <EmptyState
          icon={CalendarX}
          title="You haven't registered for any events"
          description="Events you register for will be listed here."
          action={
            <Link to="/events" className="tk-events-manage-link">
              Browse events
            </Link>
          }
        />
      )}
      {sections.map(({ title, items }) => (
        <section key={title} className="tk-my-events__section">
          <h2 className="tk-my-events__heading">{title}</h2>
          <div className="tk-events-grid">
            {items.map(({ event, registration }) => (
              <EventCard key={registration.registrationId} event={event} registration={registration} />
            ))}
          </div>
        </section>
      ))}
    </EventsLayout>
  );
}
