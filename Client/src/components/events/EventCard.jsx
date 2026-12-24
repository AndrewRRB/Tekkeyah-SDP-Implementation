import { Link } from 'react-router-dom';
import { Calendar, Ticket, Users } from 'lucide-react';
import Badge from '../common/Badge';
import Card from '../common/Card';
import PaymentBadge from '../common/PaymentBadge';
import { EVENT_STATUS, formatDateTime, formatPrice, formatSeats } from '../../utils/event';
import './EventCard.css';

/** With a registration ("My events"), shows that user's seat instead of the seats left. */
export default function EventCard({ event, registration }) {
  const status = EVENT_STATUS[event.status];

  return (
    <Link to={`/events/${event.id}`} className="tk-event-card-link">
      <Card elevation="sm" padding="md" hover className="tk-event-card">
        <div className="tk-event-card__badges">
          <Badge size="sm">{event.type}</Badge>
          <Badge size="sm" variant={status.variant}>
            {status.label}
          </Badge>
          <PaymentBadge status={registration?.paymentStatus} />
          {registration?.attended && (
            <Badge size="sm" variant="info">
              Attended
            </Badge>
          )}
        </div>
        <h2 className="tk-event-card__title">{event.title}</h2>
        {event.description && <p className="tk-event-card__desc">{event.description}</p>}
        <ul className="tk-event-card__facts">
          <li>
            <Calendar size={15} aria-hidden="true" /> {formatDateTime(event.startDateTime)}
          </li>
          <li>
            <Users size={15} aria-hidden="true" />
            {registration ? registration.seatNumber || 'Registered, no seat number' : formatSeats(event)}
          </li>
          <li>
            <Ticket size={15} aria-hidden="true" /> {formatPrice(registration ? registration.pricePaid : event.ticketPrice)}
          </li>
        </ul>
      </Card>
    </Link>
  );
}
