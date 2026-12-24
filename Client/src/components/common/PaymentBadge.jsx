import Badge from './Badge';

// The server's PaymentStatus values
const PAYMENT_STATUS = {
  PENDING: { label: 'Payment pending', variant: 'warning' },
  COMPLETED: { label: 'Paid', variant: 'success' },
  FAILED: { label: 'Payment failed', variant: 'critical' },
  REFUNDED: { label: 'Refunded', variant: 'info' },
};

/** Shows nothing for a free event, which has no payment status. */
export default function PaymentBadge({ status }) {
  const payment = PAYMENT_STATUS[status];
  return payment ? (
    <Badge size="sm" variant={payment.variant}>
      {payment.label}
    </Badge>
  ) : null;
}
