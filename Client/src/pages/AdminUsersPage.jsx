import { useCallback, useEffect, useState } from 'react';
import { Search, Send, Trash2, Users } from 'lucide-react';
import AdminLayout from '../components/admin/AdminLayout';
import Badge from '../components/common/Badge';
import Button from '../components/common/Button';
import Card from '../components/common/Card';
import EmptyState from '../components/common/EmptyState';
import Modal from '../components/common/Modal';
import { channelLabel } from '../data/notificationChannels';
import { userService } from '../services/userService';

const rolesOf = (person) =>
  ['admin', 'donor', 'volunteer', 'beneficiary']
    .filter((role) => person[role])
    .map((role) => role[0].toUpperCase() + role.slice(1));

/** Every account: message one, or delete it. Deleting can't be undone, so it isn't a command. */
export default function AdminUsersPage({ user }) {
  const [people, setPeople] = useState(null); // null while loading
  const [search, setSearch] = useState('');
  const [notice, setNotice] = useState(null); // { text, isError }
  const [dialog, setDialog] = useState(null); // { type: 'MESSAGE' | 'DELETE', person }

  useEffect(() => {
    userService
      .getAllUsers()
      .then(setPeople)
      .catch((err) => setNotice({ text: `Could not load the users: ${err.message}`, isError: true }));
  }, []);

  const closeDialog = useCallback(() => setDialog(null), []);

  const sendMessage = async (person, message) => {
    await userService.sendMessage(person.id, message);
    setNotice({ text: `Message sent to ${person.name} by ${channelLabel(person.channel)}.` });
    closeDialog();
  };

  const deleteUser = async (person) => {
    await userService.deleteUser(person.id);
    setPeople((prev) => prev.filter((p) => p.id !== person.id));
    setNotice({ text: `The account of ${person.name} was deleted.` });
    closeDialog();
  };

  const term = search.trim().toLowerCase();
  const visible = (people ?? []).filter((p) => `${p.name} ${p.email}`.toLowerCase().includes(term));

  return (
    <AdminLayout user={user} subtitle="Everyone who has an account.">
      <div className="tk-admin-notice-area" role="status">
        {notice && (
          <p className={`tk-admin-notice ${notice.isError ? 'tk-admin-notice--error' : ''}`}>{notice.text}</p>
        )}
      </div>

      <Card>
        <div className="tk-lookups__head">
          <h2 className="tk-lookups__title">Users</h2>
          <label className="tk-admin-search">
            <Search size={16} aria-hidden="true" />
            <span className="tk-admin-sr-only">Search by name or email</span>
            <input
              type="search"
              placeholder="Search by name or email"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </label>
        </div>

        {!people && !notice && <p className="tk-admin-muted">Loading users...</p>}
        {people && visible.length === 0 && (
          <EmptyState icon={Users} title="Nobody found" description="Try another name or email." />
        )}
        {visible.length > 0 && (
          <div className="tk-admin-table-wrap">
            <table className="tk-admin-table">
              <thead>
                <tr>
                  <th scope="col">Name</th>
                  <th scope="col">Phone</th>
                  <th scope="col">Roles</th>
                  <th scope="col">Notified by</th>
                  <th scope="col">
                    <span className="tk-admin-sr-only">Actions</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {visible.map((person) => (
                  <tr key={person.id}>
                    <td>
                      <strong>{person.name}</strong>
                      <span className="tk-admin-table__desc">{person.email}</span>
                    </td>
                    <td>{person.phone || 'None'}</td>
                    <td>
                      <span className="tk-admin-badges">
                        {rolesOf(person).map((role) => (
                          <Badge key={role} size="sm" variant={role === 'Admin' ? 'primary' : 'default'}>
                            {role}
                          </Badge>
                        ))}
                      </span>
                    </td>
                    <td>{channelLabel(person.channel)}</td>
                    <td className="tk-admin-table__actions">
                      <button
                        type="button"
                        className="tk-admin-icon-btn"
                        aria-label={`Send a message to ${person.name}`}
                        title="Send a message"
                        onClick={() => setDialog({ type: 'MESSAGE', person })}
                      >
                        <Send size={16} />
                      </button>
                      {/* Admins delete their own account on the account page, with their password */}
                      <button
                        type="button"
                        className="tk-admin-icon-btn tk-admin-icon-btn--danger"
                        aria-label={`Delete ${person.name}`}
                        title={person.id === user.id ? 'Use your account page to delete your own account' : 'Delete'}
                        disabled={person.id === user.id}
                        onClick={() => setDialog({ type: 'DELETE', person })}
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
      </Card>

      {dialog?.type === 'MESSAGE' && (
        <ActionDialog
          title={`Message ${dialog.person.name}`}
          subtitle={`Sent by ${channelLabel(dialog.person.channel)}, the channel they chose.`}
          confirmLabel="Send message"
          withMessage
          onConfirm={(message) => sendMessage(dialog.person, message)}
          onClose={closeDialog}
        />
      )}
      {dialog?.type === 'DELETE' && (
        <ActionDialog
          title={`Delete ${dialog.person.name}?`}
          subtitle="This can't be undone. Their donations and past events stay on record without their name."
          confirmLabel="Delete account"
          onConfirm={() => deleteUser(dialog.person)}
          onClose={closeDialog}
        />
      )}
    </AdminLayout>
  );
}

/** Asks before an action, with an optional message to type. Shows the server's reason when it fails. */
function ActionDialog({ title, subtitle, confirmLabel, withMessage = false, onConfirm, onClose }) {
  const [message, setMessage] = useState('');
  const [error, setError] = useState(null);
  const [isBusy, setIsBusy] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setIsBusy(true);
    try {
      await onConfirm(message.trim());
    } catch (err) {
      setError(err.message);
      setIsBusy(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title={title} subtitle={subtitle} maxWidth="480px">
      <form className="tk-lookup-form" onSubmit={handleSubmit}>
        {withMessage && (
          <label className="tk-lookup-form__field">
            Message
            <textarea rows={4} value={message} onChange={(e) => setMessage(e.target.value)} autoFocus />
          </label>
        )}
        {error && (
          <p className="tk-admin-notice tk-admin-notice--error" role="alert">
            {error}
          </p>
        )}
        <div className="tk-lookup-form__actions">
          <Button variant="outline" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" isLoading={isBusy} disabled={withMessage && !message.trim()}>
            {confirmLabel}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
