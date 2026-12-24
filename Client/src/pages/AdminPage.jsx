import { useEffect, useState } from 'react';
import { Navigate, useParams } from 'react-router-dom';
import { Redo2, Undo2 } from 'lucide-react';
import Button from '../components/common/Button';
import AdminLayout from '../components/admin/AdminLayout';
import BeneficiaryList from '../components/admin/BeneficiaryList';
import HistoryPanel from '../components/admin/HistoryPanel';
import LookupManager from '../components/admin/LookupManager';
import { adminService } from '../services/adminService';

const SECTIONS = { lookups: LookupManager, beneficiaries: BeneficiaryList };

/** The sections whose changes are commands on the server, so they can be undone. */
export default function AdminPage({ user }) {
  const { section } = useParams();
  const [history, setHistory] = useState({ done: [], undone: [] });
  const [version, setVersion] = useState(0); // goes up after every change, so the lists reload
  const [notice, setNotice] = useState(null); // { text, isError, canUndo }
  const [isBusy, setIsBusy] = useState(false);

  useEffect(() => {
    adminService
      .getHistory()
      .then(setHistory)
      .catch((err) => setNotice({ text: `Could not load your recent actions: ${err.message}`, isError: true }));
  }, []);

  /** Runs one admin action. describe(newHistory) gives the message; resolves to the error message, or null on success. */
  const run = async (action, describe, canUndo = false) => {
    setIsBusy(true);
    try {
      const next = await action();
      setHistory(next);
      setNotice({ text: describe(next), canUndo });
      return null;
    } catch (err) {
      setNotice({ text: err.message, isError: true });
      return err.message;
    } finally {
      setVersion((v) => v + 1);
      setIsBusy(false);
    }
  };

  const perform = (action) => run(action, (next) => `Done: ${next.done[0]}`, true);
  const undo = () => run(adminService.undo, (next) => `Undone: ${next.undone[0]}`);
  const redo = () => run(adminService.redo, (next) => `Redone: ${next.done[0]}`, true);

  const Section = SECTIONS[section];
  if (!Section) return <Navigate to="/admin/lookups" replace />;

  return (
    <AdminLayout
      user={user}
      subtitle="Every change here can be undone, one step at a time."
      actions={
        <>
          <Button
            variant="outline"
            iconLeft={<Undo2 size={17} />}
            disabled={isBusy || history.done.length === 0}
            title={history.done[0]}
            onClick={undo}
          >
            Undo
          </Button>
          <Button
            variant="outline"
            iconLeft={<Redo2 size={17} />}
            disabled={isBusy || history.undone.length === 0}
            title={history.undone[0]}
            onClick={redo}
          >
            Redo
          </Button>
        </>
      }
    >
      <div className="tk-admin-notice-area" role="status">
        {notice && (
          <p className={`tk-admin-notice ${notice.isError ? 'tk-admin-notice--error' : ''}`}>
            <span>{notice.text}</span>
            {notice.canUndo && (
              <button type="button" className="tk-admin-notice__undo" disabled={isBusy} onClick={undo}>
                Undo
              </button>
            )}
          </p>
        )}
      </div>

      <div className="tk-admin-layout">
        <Section version={version} isBusy={isBusy} perform={perform} />
        <HistoryPanel history={history} />
      </div>
    </AdminLayout>
  );
}
