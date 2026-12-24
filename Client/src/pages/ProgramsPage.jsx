import { useEffect, useState } from 'react';
import { HandHeart, ScrollText, PlusCircle, WifiOff } from 'lucide-react';
import Navbar from '../components/layout/Navbar';
import Footer from '../components/layout/Footer';
import Card from '../components/common/Card';
import Badge from '../components/common/Badge';
import Button from '../components/common/Button';
import EmptyState from '../components/common/EmptyState';
import HubHeader from '../components/volunteer/HubHeader';
import ProgramCard from '../components/volunteer/ProgramCard';
import { volunteerService } from '../services/volunteerService';
import { donationService } from '../services/donationService';
import { formatDateTime } from '../data/volunteerPresets';
import '../components/volunteer/VolunteerShared.css';
import './ProgramsPage.css';

export default function ProgramsPage({ user }) {
  const [activeTab, setActiveTab] = useState('PROGRAMS'); // 'PROGRAMS' | 'LOG'
  const [programs, setPrograms] = useState([]);
  const [log, setLog] = useState([]);
  const [beneficiaryFilter, setBeneficiaryFilter] = useState('');
  const [newName, setNewName] = useState('');
  const [isCreating, setIsCreating] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [offline, setOffline] = useState(false);
  const [message, setMessage] = useState(null);
  const [beneficiaries, setBeneficiaries] = useState([]); // verified beneficiaries: [{ userId, name }]

  // Only beneficiaries the admin has verified can be enrolled (the server checks this too)
  useEffect(() => {
    donationService.getBeneficiaries()
      .then(setBeneficiaries)
      .catch(() => setBeneficiaries([]));
  }, []);

  const nameOf = (userId) => beneficiaries.find((b) => b.userId === userId)?.name ?? `User #${userId}`;

  // Programs
  useEffect(() => {
    let active = true;
    volunteerService.listPrograms()
      .then((list) => {
        if (!active) return;
        setPrograms(list);
        setOffline(volunteerService.isOffline());
      })
      .catch((err) => active && setMessage({ type: 'error', text: err.message }));
    return () => {
      active = false;
    };
  }, [refreshKey]);

  // Distribution log, oldest first, optionally for one beneficiary
  useEffect(() => {
    let active = true;
    volunteerService.getDistributionLog(beneficiaryFilter || undefined)
      .then((list) => {
        if (!active) return;
        setLog(list);
        setOffline(volunteerService.isOffline());
      })
      .catch((err) => active && setMessage({ type: 'error', text: err.message }));
    return () => {
      active = false;
    };
  }, [beneficiaryFilter, refreshKey]);

  const handleCreate = async (e) => {
    e.preventDefault();
    if (!newName.trim()) return;
    setIsCreating(true);
    try {
      const created = await volunteerService.createProgram(newName.trim());
      setMessage({ type: 'success', text: `Program "${created.name}" created.` });
      setNewName('');
      setRefreshKey((k) => k + 1);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    } finally {
      setIsCreating(false);
    }
  };

  const handleEnroll = async (program, beneficiaryUserId) => {
    try {
      await volunteerService.enroll(program.id, beneficiaryUserId);
      setMessage({ type: 'success', text: `${nameOf(beneficiaryUserId)} enrolled in "${program.name}".` });
      setRefreshKey((k) => k + 1);
      return true;
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
      return false;
    }
  };

  const handleDistribute = async (program, payload) => {
    try {
      await volunteerService.distribute(program.id, payload);
      setMessage({
        type: 'success',
        text: `Recorded ${payload.quantity} × ${payload.resource} for ${nameOf(payload.beneficiaryUserId)}.`,
      });
      setRefreshKey((k) => k + 1);
      return true;
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
      return false;
    }
  };

  const tabs = [
    { id: 'PROGRAMS', label: 'Programs', icon: HandHeart, count: programs.length },
    { id: 'LOG', label: 'Distribution Log', icon: ScrollText, count: log.length },
  ];

  return (
    <div className="tk-vol-page">
      <Navbar user={user} />

      <main className="tk-vol-main">
        <div className="tk-vol-container">
          <HubHeader
            user={user}
            title="Programs & Distributions"
            subtitle="Enroll beneficiaries in aid programs and keep a dated record of everything handed out."
            tabs={tabs}
            activeTab={activeTab}
            onTabChange={setActiveTab}
          />

          {offline && (
            <div className="tk-vol-toolbar">
              <Badge variant="warning" icon={<WifiOff size={12} />}>Server offline: showing demo data</Badge>
            </div>
          )}

          {message && (
            <div className={`tk-vol-alert tk-vol-alert--${message.type} tk-programs__message`}>{message.text}</div>
          )}

          {activeTab === 'PROGRAMS' && (
            <div className="tk-vol-stack tk-vol-fade">
              <Card elevation="sm" padding="lg">
                <form className="tk-programs__create" onSubmit={handleCreate}>
                  <label className="tk-vol-field tk-programs__create-field">
                    <span className="tk-vol-field__label">New program</span>
                    <input
                      className="tk-vol-input"
                      placeholder="e.g. Ramadan Meal Boxes"
                      value={newName}
                      onChange={(e) => setNewName(e.target.value)}
                    />
                  </label>
                  <Button type="submit" iconLeft={<PlusCircle size={16} />} isLoading={isCreating}>
                    Create program
                  </Button>
                </form>
              </Card>

              {programs.length === 0 ? (
                <Card padding="lg">
                  <EmptyState
                    icon={HandHeart}
                    title="No programs yet"
                    description="Create a program, then enroll beneficiaries in it."
                  />
                </Card>
              ) : (
                <div className="tk-programs__grid">
                  {programs.map((p) => (
                    <ProgramCard
                      key={p.id}
                      program={p}
                      beneficiaries={beneficiaries}
                      nameOf={nameOf}
                      onEnroll={handleEnroll}
                      onDistribute={handleDistribute}
                    />
                  ))}
                </div>
              )}
            </div>
          )}

          {activeTab === 'LOG' && (
            <Card elevation="sm" padding="none" className="tk-vol-fade">
              <div className="tk-vol-table-card__header">
                <div>
                  <h3 className="tk-vol-card__title">Distribution log</h3>
                  <p className="tk-vol-table__muted">Every resource handed out, oldest first.</p>
                </div>
                <label className="tk-vol-toolbar__picker">
                  Beneficiary
                  <select
                    className="tk-vol-input tk-programs__filter"
                    value={beneficiaryFilter}
                    onChange={(e) => setBeneficiaryFilter(e.target.value)}
                  >
                    <option value="">All</option>
                    {beneficiaries.map((b) => (
                      <option key={b.userId} value={b.userId}>{b.name}</option>
                    ))}
                  </select>
                </label>
              </div>

              {log.length === 0 ? (
                <div className="tk-vol-empty-wrap">
                  <EmptyState
                    icon={ScrollText}
                    title="Nothing distributed yet"
                    description="Distributions recorded on a program show up here."
                  />
                </div>
              ) : (
                <div className="tk-vol-table-container">
                  <table className="tk-vol-table">
                    <thead>
                      <tr>
                        <th>Date</th>
                        <th>Program</th>
                        <th>Beneficiary</th>
                        <th>Resource</th>
                        <th>Quantity</th>
                      </tr>
                    </thead>
                    <tbody>
                      {log.map((d) => (
                        <tr key={d.id}>
                          <td>{formatDateTime(d.distributedAt)}</td>
                          <td className="tk-vol-table__strong">{d.programName}</td>
                          <td>
                            {d.beneficiaryName}{' '}
                            <span className="tk-vol-table__muted">#{d.beneficiaryUserId}</span>
                          </td>
                          <td>{d.resource}</td>
                          <td>{d.quantity}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              <div className="tk-vol-table-card__footer">
                {log.length} record{log.length === 1 ? '' : 's'}
              </div>
            </Card>
          )}
        </div>
      </main>

      <Footer />
    </div>
  );
}
