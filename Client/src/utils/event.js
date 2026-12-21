/** Display helpers for EventResponse objects. */
export const EVENT_STATUS = {
  SCHEDULED: { label: 'Scheduled', variant: 'success' },
  ON_GOING: { label: 'Happening now', variant: 'info' },
  COMPLETED: { label: 'Completed', variant: 'default' },
  CANCELLED: { label: 'Cancelled', variant: 'critical' },
};

export const formatMoney = (value) => `$${Number(value || 0).toLocaleString('en-US')}`;

export const formatPrice = (price) => (price > 0 ? formatMoney(price) : 'Free');

export const formatDateTime = (value) =>
  value
    ? new Date(value).toLocaleString('en-US', {
        weekday: 'short',
        month: 'short',
        day: 'numeric',
        year: 'numeric',
        hour: 'numeric',
        minute: '2-digit',
      })
    : 'Date to be announced';

export const formatSeats = ({ status, availableSeats, capacity }) => {
  if (status !== 'SCHEDULED') return `${capacity - availableSeats} registered`;
  return availableSeats > 0 ? `${availableSeats} of ${capacity} seats left` : 'Fully booked';
};
