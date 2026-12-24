import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import Badge from '../common/Badge';
import Button from '../common/Button';
import Modal from '../common/Modal';
import { eventService } from '../../services/eventService';
import { EVENT_STATUS, formatDateTime, formatSeats } from '../../utils/event';
import './ManageEventPanel.css';

/** Status, reminders and attendance for one event. */
export default function ManageEventPanel({ event, onEventChanged }) {
  const [registrations, setRegistrations] = useState(null);
  const [message, setMessage] = useState(null); // { type: 'success' | 'error', text }
  const [isBusy, setIsBusy] = useState(false);
  const [isConfirmingCancel, setIsConfirmingCancel] = useState(false);
  const [cancelReason, setCancelReason] = useState('');
  const closeConfirm = useCallback(() => setIsConfirmingCancel(false), []);

  useEffect(() => {
    eventService
      .getRegistrations(event.id)
      .then(setRegistrations)
      .catch((err) => setMessage({ type: 'error', text: err.message }));
  }, [event.id]);

  const run = async (action, successText) => {
    setIsBusy(true);
    setMessage(null);
    try {
      await action();
      setMessage({ type: 'success', text: successText });
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    } finally {
      setIsBusy(false);
    }
  };

  const changeEvent = (action, successText) => run(async () => onEventChanged(await action()), successText);

  const cancelEvent = () =>
    run(async () => {
      const cancelled = await eventService.cancelEvent(event.id, cancelReason);
      onEventChanged(cancelled);
      if (cancelled.failedRefunds > 0) {
        throw new Error(`Event cancelled, but the bank did not refund ${cancelled.failedRefunds} ticket(s).`);
      }
    }, 'Event cancelled. Attendees were notified and paid tickets refunded.');

  const markAttended = (registration) =>
    run(async () => {
      const saved = await eventService.recordAttendance(event.id, registration.userId);
      setRegistrations((prev) => prev.map((r) => (r.registrationId === saved.registrationId ? saved : r)));
    }, `${registration.userName} marked as attended.`);

  const status = EVENT_STATUS[event.status];
  // Same rules as the EventState classes on the server
  const isActive = event.status === 'SCHEDULED' || event.status === 'ONGOING';
  const canRecordAttendance = event.status === 'ONGOING';

  return (
    <div>
      <div className="tk-manage-event__head">
        <h2 className="tk-manage-event__title">{event.title}</h2>
        <Badge size="sm" variant={status.variant}>
          {status.label}
        </Badge>
      </div>
      <p className="tk-manage-event__meta">
        {formatDateTime(event.startDateTime)}, {formatSeats(event).toLowerCase()}.{' '}
        <Link to={`/events/${event.id}`}>View event page</Link>
      </p>

      {isActive && (
        <div className="tk-manage-event__actions">
          {event.status === 'SCHEDULED' && (
            <>
              <Button size="sm" disabled={isBusy} onClick={() => changeEvent(() => eventService.startEvent(event.id), 'Event started.')}>
                Start event
              </Button>
              <Button
                size="sm"
                variant="outline"
                disabled={isBusy}
                onClick={() => run(() => eventService.sendReminders(event.id), 'Reminders sent.')}
              >
                Send reminders
              </Button>
            </>
          )}
          {event.status === 'ONGOING' && (
            <Button size="sm" disabled={isBusy} onClick={() => changeEvent(() => eventService.completeEvent(event.id), 'Event completed.')}>
              Complete event
            </Button>
          )}
          <Button size="sm" variant="outline" disabled={isBusy} onClick={() => setIsConfirmingCancel(true)}>
            Cancel event
          </Button>
        </div>
      )}

      <div aria-live="polite">
        {message && <p className={`tk-events-message tk-events-message--${message.type}`}>{message.text}</p>}
      </div>

      <h3 className="tk-manage-event__subtitle">Attendees</h3>
      {registrations?.length === 0 && <p className="tk-manage-event__meta">Nobody has registered yet.</p>}
      {event.status === 'SCHEDULED' && registrations?.length > 0 && (
        <p className="tk-manage-event__meta">You can mark attendance once the event starts.</p>
      )}
      <ul className="tk-manage-event__attendees">
        {(registrations || []).map((r) => (
          <li key={r.registrationId}>
            <div>
              <strong>{r.userName}</strong>
              <span>{r.seatNumber || 'Free entry'}</span>
            </div>
            {r.attended ? (
              <Badge size="sm" variant="success">
                Attended
              </Badge>
            ) : (
              canRecordAttendance && (
                <Button
                  size="sm"
                  variant="outline"
                  disabled={isBusy}
                  aria-label={`Mark ${r.userName} as attended`}
                  onClick={() => markAttended(r)}
                >
                  Mark attended
                </Button>
              )
            )}
          </li>
        ))}
      </ul>

      <Modal
        isOpen={isConfirmingCancel}
        onClose={closeConfirm}
        title="Cancel this event?"
        subtitle="Everyone registered is notified and paid tickets are refunded. This can't be undone."
      >
        <label className="tk-manage-event__reason" htmlFor="cancel-reason">
          Reason (optional, sent to attendees)
          <textarea
            id="cancel-reason"
            rows={2}
            maxLength={200}
            value={cancelReason}
            onChange={(e) => setCancelReason(e.target.value)}
          />
        </label>
        <div className="tk-manage-event__confirm">
          <Button variant="outline" onClick={closeConfirm}>
            Keep event
          </Button>
          <Button
            onClick={() => {
              closeConfirm();
              cancelEvent();
            }}
          >
            Yes, cancel event
          </Button>
        </div>
      </Modal>
    </div>
  );
}
