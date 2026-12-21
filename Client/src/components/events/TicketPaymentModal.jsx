import { useState } from 'react';
import { Banknote, CreditCard, Landmark } from 'lucide-react';
import Button from '../common/Button';
import Modal from '../common/Modal';
import CardDetailsFields from '../giving/CardDetailsFields';
import { validateCard } from '../../utils/card';
import { formatMoney } from '../../utils/event';
import './TicketPaymentModal.css';

// Each option selects one PaymentStrategy on the server
const METHODS = [
  { id: 'CARD', label: 'Card', icon: CreditCard, note: null },
  { id: 'CASH', label: 'Cash', icon: Banknote, note: 'Bring the exact amount to the event desk.' },
  { id: 'CHECK', label: 'Check', icon: Landmark, note: 'Hand your check to the event desk.' },
];

const EMPTY_CARD = { brand: 'VISA', holderName: '', number: '', expiry: '', cvv: '' };

/** Rendered only while open, so the card fields start empty every time. */
export default function TicketPaymentModal({ event, onClose, onPay }) {
  const [method, setMethod] = useState('CARD');
  const [card, setCard] = useState(EMPTY_CARD);
  const [cardErrors, setCardErrors] = useState({});
  const [error, setError] = useState(null);
  const [isPaying, setIsPaying] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    if (method === 'CARD') {
      const errors = validateCard(card);
      setCardErrors(errors);
      if (Object.keys(errors).length) return;
    }
    setIsPaying(true);
    try {
      // Card details are only checked here: the server just needs the method
      await onPay(method);
    } catch (err) {
      setError(err.message);
      setIsPaying(false);
    }
  };

  const note = METHODS.find((m) => m.id === method).note;

  return (
    <Modal isOpen onClose={onClose} title="Pay for your ticket" subtitle={event.title}>
      <form onSubmit={handleSubmit} noValidate>
        <fieldset className="tk-ticket-pay__methods">
          <legend className="tk-ticket-pay__legend">Payment method</legend>
          {METHODS.map(({ id, label, icon: Icon }) => (
            <label
              key={id}
              className={`tk-ticket-pay__method ${method === id ? 'tk-ticket-pay__method--active' : ''}`}
            >
              <input
                type="radio"
                name="ticket-payment-method"
                value={id}
                checked={method === id}
                onChange={() => setMethod(id)}
              />
              <Icon size={18} aria-hidden="true" />
              {label}
            </label>
          ))}
        </fieldset>

        {method === 'CARD' ? (
          <CardDetailsFields
            value={card}
            errors={cardErrors}
            onChange={(next) => {
              setCard(next);
              setCardErrors({});
            }}
          />
        ) : (
          <p className="tk-ticket-pay__note">{note}</p>
        )}

        {error && (
          <p className="tk-events-message tk-events-message--error tk-ticket-pay__error" role="alert">
            {error}
          </p>
        )}

        <Button type="submit" size="lg" fullWidth isLoading={isPaying} className="tk-ticket-pay__submit">
          {method === 'CARD' ? `Pay ${formatMoney(event.ticketPrice)}` : 'Reserve my seat'}
        </Button>
      </form>
    </Modal>
  );
}
