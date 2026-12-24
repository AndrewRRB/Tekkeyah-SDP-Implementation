import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, HandHeart } from 'lucide-react';
import Badge from '../components/common/Badge';
import Button from '../components/common/Button';
import Card from '../components/common/Card';
import Modal from '../components/common/Modal';
import PaymentBadge from '../components/common/PaymentBadge';
import EventsLayout from '../components/events/EventsLayout';
import TicketPaymentModal from '../components/events/TicketPaymentModal';
import { eventService } from '../services/eventService';
import { EVENT_STATUS, formatDateTime, formatMoney, formatPrice, formatSeats } from '../utils/event';
import './EventDetailsPage.css';

// After a cancelled event, a ticket that is still COMPLETED is one the bank did not refund
const REFUND_NOTE = {
  REFUNDED: ' Your ticket was refunded.',
  COMPLETED: ' Your refund has not gone through yet.',
};

export default function EventDetailsPage({ user }) {
  const { id } = useParams();
  return (
    <EventsLayout user={user}>
      <Link to="/events" className="tk-events-back">
        <ArrowLeft size={16} aria-hidden="true" /> All events
      </Link>
      {/* key: moving to another event starts from a clean state */}
      <EventDetails key={id} id={id} user={user} />
    </EventsLayout>
  );
}

function EventDetails({ id, user }) {
  const navigate = useNavigate();
  const location = useLocation();
  const [event, setEvent] = useState(null);
  const [registration, setRegistration] = useState(null); // this user's, if any
  const [loadError, setLoadError] = useState(null);
  const [actionError, setActionError] = useState(null);
  const [notice, setNotice] = useState(null);
  const [isBusy, setIsBusy] = useState(false);
  const [dialog, setDialog] = useState(null); // 'PAY' | 'CANCEL' | null
  const userId = user?.id;

  const load = useCallback(
    () =>
      Promise.all([eventService.getEvent(id), userId ? eventService.getMyEvents(userId) : []])
        .then(([freshEvent, myEvents]) => {
          setEvent(freshEvent);
          setRegistration(myEvents.find((mine) => mine.event.id === freshEvent.id)?.registration || null);
          setLoadError(null);
        })
        .catch((err) => setLoadError(err.message)),
    [id, userId],
  );

  useEffect(() => {
    load();
  }, [load]);

  const closeDialog = useCallback(() => setDialog(null), []);

  const register = async (paymentMethod, card) => {
    const saved = await eventService.register(id, userId, paymentMethod, card);
    setDialog(null);
    setActionError(null);
    setNotice(saved.seatNumber ? `You're registered. Your seat is ${saved.seatNumber}.` : "You're registered.");
    await load();
  };

  // Runs an action from this page and shows its error here (e.g. "Event is full")
  const run = async (action) => {
    setActionError(null);
    setNotice(null);
    setIsBusy(true);
    try {
      await action();
    } catch (err) {
      setActionError(err.message);
      await load();
    } finally {
      setIsBusy(false);
    }
  };

  const handleRegister = () => {
    if (!user) navigate('/auth', { state: { from: location } });
    else if (event.ticketPrice > 0) setDialog('PAY');
    else run(() => register(null));
  };

  const handleCancel = () => {
    setDialog(null);
    run(async () => {
      await eventService.cancelRegistration(id, userId);
      setNotice(
        registration.paymentStatus === 'COMPLETED'
          ? `Registration cancelled. ${formatMoney(registration.pricePaid)} was refunded.`
          : 'Registration cancelled.',
      );
      await load();
    });
  };

  if (loadError) {
    return (
      <p className="tk-events-message tk-events-message--error" role="alert">
        Could not load this event: {loadError}
      </p>
    );
  }
  if (!event) return <p className="tk-events-loading">Loading event…</p>;

  const status = EVENT_STATUS[event.status];
  const isOpen = event.status === 'SCHEDULED';
  const isFull = event.availableSeats <= 0;
  const facts = [
    ['Starts', formatDateTime(event.startDateTime)],
    ['Ends', event.endDateTime && formatDateTime(event.endDateTime)],
    ['Community', event.targetCommunity],
    ['Topic', event.topic],
    ['Instructor', event.instructor],
  ].filter(([, value]) => value);
  const progress = event.fundTarget > 0 ? Math.min(100, Math.round((event.amountRaised / event.fundTarget) * 100)) : 0;

  return (
    <div className="tk-event-details">
      <Card padding="lg" className="tk-event-details__info">
        <div className="tk-event-details__badges">
          <Badge size="sm">{event.type}</Badge>
          <Badge size="sm" variant={status.variant}>
            {status.label}
          </Badge>
          <PaymentBadge status={registration?.paymentStatus} />
        </div>
        <h1 className="tk-events-title">{event.title}</h1>
        {event.description && <p className="tk-event-details__desc">{event.description}</p>}

        <dl className="tk-event-details__facts">
          {facts.map(([label, value]) => (
            <div key={label}>
              <dt>{label}</dt>
              <dd>{value}</dd>
            </div>
          ))}
        </dl>

        {event.fundTarget > 0 && (
          <div className="tk-event-details__funds">
            <p>
              <strong>{formatMoney(event.amountRaised)}</strong> raised of {formatMoney(event.fundTarget)}
            </p>
            <div
              className="tk-event-details__track"
              role="progressbar"
              aria-label="Funds raised"
              aria-valuenow={progress}
              aria-valuemin={0}
              aria-valuemax={100}
            >
              <div className="tk-event-details__fill" style={{ width: `${progress}%` }} />
            </div>
          </div>
        )}
        {event.type === 'Fundraiser' && (isOpen || event.status === 'ONGOING') && (
          <Button
            variant="outline"
            iconLeft={<HandHeart size={17} />}
            onClick={() => navigate('/giving-hub', { state: { fundraiserId: event.id } })}
          >
            Donate to this fundraiser
          </Button>
        )}
      </Card>

      <Card padding="lg" className="tk-event-details__ticket">
        <p className="tk-event-details__price">{formatPrice(event.ticketPrice)}</p>
        <p className="tk-event-details__seats">{formatSeats(event)}</p>

        <div aria-live="polite">
          {notice && <p className="tk-events-message tk-events-message--success">{notice}</p>}
          {actionError && <p className="tk-events-message tk-events-message--error">{actionError}</p>}
        </div>

        {registration && !notice && (
          <p className="tk-event-details__mine">
            {event.status === 'CANCELLED'
              ? `This event was cancelled.${REFUND_NOTE[registration.paymentStatus] || ''}`
              : `You're registered${registration.seatNumber ? `, seat ${registration.seatNumber}` : ''}.`}
          </p>
        )}

        {!isOpen && !registration && (
          <p className="tk-event-details__mine">Registration is closed for this event.</p>
        )}
        {isOpen && registration && (
          <Button variant="outline" fullWidth isLoading={isBusy} onClick={() => setDialog('CANCEL')}>
            Cancel my registration
          </Button>
        )}
        {isOpen && !registration && (
          <Button size="lg" fullWidth isLoading={isBusy} disabled={isFull} onClick={handleRegister}>
            {isFull ? 'Event is full' : user ? 'Register' : 'Sign in to register'}
          </Button>
        )}
      </Card>

      {dialog === 'PAY' && <TicketPaymentModal event={event} onClose={closeDialog} onPay={register} />}
      <Modal
        isOpen={dialog === 'CANCEL'}
        onClose={closeDialog}
        title="Cancel your registration?"
        subtitle={
          registration?.paymentStatus === 'COMPLETED'
            ? `You'll lose your seat and get ${formatMoney(registration.pricePaid)} back.`
            : "You'll lose your seat."
        }
      >
        <div className="tk-event-details__confirm">
          <Button variant="outline" onClick={closeDialog}>
            Keep my seat
          </Button>
          <Button onClick={handleCancel}>Cancel registration</Button>
        </div>
      </Modal>
    </div>
  );
}
