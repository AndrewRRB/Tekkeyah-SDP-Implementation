import { useState } from 'react';
import Button from '../common/Button';
import Modal from '../common/Modal';
import CardDetailsFields from '../giving/CardDetailsFields';
import { PAYMENT_METHODS } from '../../data/paymentMethods';
import { pickOption, useLookupOptions } from '../../hooks/useLookupOptions';
import { tokenizeCard, validateCard } from '../../utils/card';
import { formatMoney } from '../../utils/event';
import './TicketPaymentModal.css';

const NOTES = {
  CASH: 'Bring the exact amount to the event desk.',
  CHECK: 'Hand your check to the event desk.',
};

const EMPTY_CARD = { brand: 'VISA', holderName: '', number: '', expiry: '', cvv: '' };

/** Rendered only while open, so the card fields start empty every time. */
export default function TicketPaymentModal({ event, onClose, onPay }) {
  const methods = useLookupOptions('PAYMENT_METHOD', PAYMENT_METHODS);
  const [chosenMethod, setMethod] = useState('CARD');
  const method = pickOption(methods, chosenMethod)?.value; // undefined when the admin switched all of them off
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
      await onPay(method, method === 'CARD' ? tokenizeCard(card) : null);
    } catch (err) {
      setError(err.message);
      setIsPaying(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title="Pay for your ticket" subtitle={event.title}>
      <form onSubmit={handleSubmit} noValidate>
        <fieldset className="tk-ticket-pay__methods">
          <legend className="tk-ticket-pay__legend">Payment method</legend>
          {methods.map(({ value: id, name, icon: Icon }) => (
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
              {name}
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
          <p className="tk-ticket-pay__note">{NOTES[method] ?? 'No payment method is available right now.'}</p>
        )}

        {error && (
          <p className="tk-events-message tk-events-message--error tk-ticket-pay__error" role="alert">
            {error}
          </p>
        )}

        <Button type="submit" size="lg" fullWidth isLoading={isPaying} disabled={!method} className="tk-ticket-pay__submit">
          {method === 'CARD' ? `Pay ${formatMoney(event.ticketPrice)}` : 'Reserve my seat'}
        </Button>
      </form>
    </Modal>
  );
}
