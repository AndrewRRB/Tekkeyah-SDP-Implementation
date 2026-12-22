import { useState } from 'react';
import Button from '../common/Button';
import Modal from '../common/Modal';

const emptyDetails = (fields) =>
  Object.fromEntries(
    fields.map((f) => [f.name, f.input === 'BOOLEAN' ? 'false' : f.input === 'CHOICE' ? f.options[0] : '']),
  );

/** Add (no entry) or edit (entry given). Editing changes the name and description only. */
export default function LookupFormModal({ table, entry, onSubmit, onClose }) {
  const [name, setName] = useState(entry?.name ?? '');
  const [description, setDescription] = useState(entry?.description ?? '');
  const [details, setDetails] = useState(() => emptyDetails(table.fields));
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState(null);

  const label = table.label.toLowerCase();
  const setDetail = (field, value) => setDetails((prev) => ({ ...prev, [field]: value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setIsSaving(true);
    const problem = await onSubmit({ name, description, details });
    if (!problem) {
      onClose();
    } else {
      setError(problem);
      setIsSaving(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title={entry ? `Edit ${label}` : `Add ${label}`} maxWidth="480px">
      <form className="tk-lookup-form" onSubmit={handleSubmit}>
        <label className="tk-lookup-form__field">
          Name
          <input value={name} onChange={(e) => setName(e.target.value)} maxLength={255} required autoFocus />
        </label>
        <label className="tk-lookup-form__field">
          Description
          <input value={description} onChange={(e) => setDescription(e.target.value)} maxLength={255} />
        </label>

        {!entry &&
          table.fields.map((f) =>
            f.input === 'BOOLEAN' ? (
              <label key={f.name} className="tk-lookup-form__check">
                <input
                  type="checkbox"
                  checked={details[f.name] === 'true'}
                  onChange={(e) => setDetail(f.name, String(e.target.checked))}
                />
                {f.label}
              </label>
            ) : (
              <label key={f.name} className="tk-lookup-form__field">
                {f.label}
                {f.input === 'CHOICE' ? (
                  <select value={details[f.name]} onChange={(e) => setDetail(f.name, e.target.value)}>
                    {f.options.map((o) => (
                      <option key={o} value={o}>
                        {o.replaceAll('_', ' ').toLowerCase()}
                      </option>
                    ))}
                  </select>
                ) : (
                  <input
                    type={f.input === 'NUMBER' ? 'number' : 'text'}
                    step={f.input === 'NUMBER' ? 'any' : undefined}
                    value={details[f.name]}
                    onChange={(e) => setDetail(f.name, e.target.value)}
                    required
                  />
                )}
              </label>
            ),
          )}

        {error && (
          <p className="tk-admin-notice tk-admin-notice--error" role="alert">
            Not saved: {error}
          </p>
        )}
        <div className="tk-lookup-form__actions">
          <Button variant="outline" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" isLoading={isSaving}>
            Save
          </Button>
        </div>
      </form>
    </Modal>
  );
}
