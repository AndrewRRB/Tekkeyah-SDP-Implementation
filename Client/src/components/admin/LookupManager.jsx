import { useEffect, useState } from 'react';
import { Eye, EyeOff, Pencil, Plus, Trash2 } from 'lucide-react';
import Badge from '../common/Badge';
import Button from '../common/Button';
import Card from '../common/Card';
import EmptyState from '../common/EmptyState';
import LookupFormModal from './LookupFormModal';
import { adminService } from '../../services/adminService';

const formatDetail = (field, value) => {
  if (field.input === 'BOOLEAN') return value ? 'Yes' : 'No';
  if (field.input === 'CHOICE') return String(value).replaceAll('_', ' ').toLowerCase();
  return String(value ?? '');
};

export default function LookupManager({ version, isBusy, perform }) {
  const [types, setTypes] = useState([]);
  const [selected, setSelected] = useState(null);
  const [loaded, setLoaded] = useState({ type: null, entries: [] });
  const [error, setError] = useState(null);
  const [form, setForm] = useState(null); // null = closed, {} = add, { entry } = edit

  useEffect(() => {
    adminService
      .getLookupTypes()
      .then((all) => {
        setTypes(all);
        setSelected(all[0].type);
      })
      .catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    if (!selected) return undefined;
    let isCurrent = true; // ignore a slow answer for a table the admin already left
    adminService
      .getLookups(selected)
      .then((entries) => {
        if (!isCurrent) return;
        setLoaded({ type: selected, entries });
        setError(null);
      })
      .catch((err) => isCurrent && setError(err.message));
    return () => {
      isCurrent = false;
    };
  }, [selected, version]);

  const table = types.find((t) => t.type === selected);
  const isLoading = loaded.type !== selected;

  const submitForm = (values) =>
    perform(() =>
      form.entry ? adminService.updateLookup(form.entry.id, values) : adminService.addLookup({ type: selected, ...values }),
    );

  if (error) {
    return (
      <p className="tk-admin-notice tk-admin-notice--error" role="alert">
        Could not load the lookup tables: {error}
      </p>
    );
  }
  if (!table) return <p className="tk-admin-muted">Loading lookup tables...</p>;

  return (
    <Card padding="none" className="tk-lookups">
      <div className="tk-lookups__tables" role="group" aria-label="Lookup table">
        {types.map((t) => (
          <button
            key={t.type}
            type="button"
            aria-pressed={t.type === selected}
            className={`tk-lookups__table-btn ${t.type === selected ? 'tk-lookups__table-btn--active' : ''}`}
            onClick={() => setSelected(t.type)}
          >
            {t.pluralLabel}
          </button>
        ))}
      </div>

      <div className="tk-lookups__content">
        <div className="tk-lookups__head">
          <h2 className="tk-lookups__title">{table.pluralLabel}</h2>
          <Button size="sm" iconLeft={<Plus size={16} />} onClick={() => setForm({})}>
            Add {table.label.toLowerCase()}
          </Button>
        </div>

        {isLoading && <p className="tk-admin-muted">Loading...</p>}
        {!isLoading && loaded.entries.length === 0 && (
          <EmptyState title={`No ${table.pluralLabel.toLowerCase()}`} description="Add one, or undo your last delete." />
        )}
        {!isLoading && loaded.entries.length > 0 && (
          <div className="tk-admin-table-wrap">
            <table className="tk-admin-table">
              <thead>
                <tr>
                  <th scope="col">Name</th>
                  {table.fields.map((f) => (
                    <th key={f.name} scope="col">
                      {f.label}
                    </th>
                  ))}
                  <th scope="col">Status</th>
                  <th scope="col">
                    <span className="tk-admin-sr-only">Actions</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {loaded.entries.map((entry) => (
                  <tr key={entry.id} className={entry.active ? '' : 'tk-admin-table__row--inactive'}>
                    <td>
                      <strong>{entry.name}</strong>
                      {entry.description && <span className="tk-admin-table__desc">{entry.description}</span>}
                    </td>
                    {table.fields.map((f) => (
                      <td key={f.name}>{formatDetail(f, entry.details[f.name])}</td>
                    ))}
                    <td>
                      <Badge size="sm" variant={entry.active ? 'success' : 'default'}>
                        {entry.active ? 'Active' : 'Inactive'}
                      </Badge>
                    </td>
                    <td className="tk-admin-table__actions">
                      <button
                        type="button"
                        className="tk-admin-icon-btn"
                        aria-label={`Edit ${entry.name}`}
                        title="Edit"
                        disabled={isBusy}
                        onClick={() => setForm({ entry })}
                      >
                        <Pencil size={16} />
                      </button>
                      <button
                        type="button"
                        className="tk-admin-icon-btn"
                        aria-label={`${entry.active ? 'Deactivate' : 'Activate'} ${entry.name}`}
                        title={entry.active ? 'Deactivate' : 'Activate'}
                        disabled={isBusy}
                        onClick={() => perform(() => adminService.setLookupActive(entry.id, !entry.active))}
                      >
                        {entry.active ? <EyeOff size={16} /> : <Eye size={16} />}
                      </button>
                      <button
                        type="button"
                        className="tk-admin-icon-btn tk-admin-icon-btn--danger"
                        aria-label={`Delete ${entry.name}`}
                        title="Delete"
                        disabled={isBusy}
                        onClick={() => perform(() => adminService.deleteLookup(entry.id))}
                      >
                        <Trash2 size={16} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {form && <LookupFormModal table={table} entry={form.entry} onSubmit={submitForm} onClose={() => setForm(null)} />}
    </Card>
  );
}
