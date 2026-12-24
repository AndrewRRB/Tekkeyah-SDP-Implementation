import { useState } from 'react';
import Button from '../common/Button';
import './CreateEventForm.css';

const EMPTY = {
  type: 'FUNDRAISER',
  title: '',
  description: '',
  startDateTime: '',
  endDateTime: '',
  capacity: '50',
  ticketPrice: '0',
  fundTarget: '',
  targetCommunity: '',
  topic: '',
  instructor: '',
};

const validate = (form) => {
  if (!form.title.trim()) return 'Enter a title.';
  if (!form.startDateTime || !form.endDateTime) return 'Choose a start and an end time.';
  if (form.endDateTime <= form.startDateTime) return 'The event must end after it starts.';
  if (!Number.isInteger(Number(form.capacity)) || Number(form.capacity) < 1) return 'Capacity must be at least 1.';
  if (form.ticketPrice === '' || Number(form.ticketPrice) < 0) return 'Ticket price must be 0 or more.';
  return null;
};

/** type picks the EventCreator on the server (Factory Method). */
export default function CreateEventForm({ onCreate }) {
  const [form, setForm] = useState(EMPTY);
  const [error, setError] = useState(null);
  const [isSaving, setIsSaving] = useState(false);

  const field = (name) => ({
    id: `event-${name}`,
    value: form[name],
    onChange: (e) => setForm((prev) => ({ ...prev, [name]: e.target.value })),
  });

  const handleSubmit = async (e) => {
    e.preventDefault();
    const problem = validate(form);
    setError(problem);
    if (problem) return;
    setIsSaving(true);
    try {
      await onCreate({
        ...form,
        capacity: Number(form.capacity),
        ticketPrice: Number(form.ticketPrice),
        fundTarget: Number(form.fundTarget || 0),
      });
    } catch (err) {
      setError(err.message);
      setIsSaving(false);
    }
  };

  return (
    <form className="tk-event-form" onSubmit={handleSubmit} noValidate>
      <label htmlFor="event-type">
        Type
        <select {...field('type')}>
          <option value="FUNDRAISER">Fundraiser</option>
          <option value="OUTREACH">Outreach</option>
          <option value="WORKSHOP">Workshop</option>
        </select>
      </label>
      <label htmlFor="event-title">
        Title
        <input type="text" maxLength={255} {...field('title')} />
      </label>
      <label htmlFor="event-description">
        Description
        <textarea rows={3} maxLength={255} {...field('description')} />
      </label>
      <div className="tk-event-form__pair">
        <label htmlFor="event-startDateTime">
          Starts
          <input type="datetime-local" {...field('startDateTime')} />
        </label>
        <label htmlFor="event-endDateTime">
          Ends
          <input type="datetime-local" {...field('endDateTime')} />
        </label>
      </div>
      <div className="tk-event-form__pair">
        <label htmlFor="event-capacity">
          Capacity
          <input type="number" min="1" step="1" {...field('capacity')} />
        </label>
        <label htmlFor="event-ticketPrice">
          Ticket price ($, 0 = free)
          <input type="number" min="0" step="0.01" {...field('ticketPrice')} />
        </label>
      </div>

      {form.type === 'FUNDRAISER' && (
        <label htmlFor="event-fundTarget">
          Fund target ($)
          <input type="number" min="0" {...field('fundTarget')} />
        </label>
      )}
      {form.type === 'OUTREACH' && (
        <label htmlFor="event-targetCommunity">
          Target community
          <input type="text" {...field('targetCommunity')} />
        </label>
      )}
      {form.type === 'WORKSHOP' && (
        <div className="tk-event-form__pair">
          <label htmlFor="event-topic">
            Topic
            <input type="text" {...field('topic')} />
          </label>
          <label htmlFor="event-instructor">
            Instructor
            <input type="text" {...field('instructor')} />
          </label>
        </div>
      )}

      {error && (
        <p className="tk-events-message tk-events-message--error" role="alert">
          {error}
        </p>
      )}
      <Button type="submit" fullWidth isLoading={isSaving}>
        Create event
      </Button>
    </form>
  );
}
