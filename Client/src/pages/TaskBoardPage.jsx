import { useEffect, useState } from 'react';
import { ClipboardList, PlusCircle, MapPin, Users, BellRing, CheckCircle2, Heart, WifiOff } from 'lucide-react';
import Navbar from '../components/layout/Navbar';
import Footer from '../components/layout/Footer';
import Card from '../components/common/Card';
import Badge from '../components/common/Badge';
import Button from '../components/common/Button';
import EmptyState from '../components/common/EmptyState';
import HubHeader from '../components/volunteer/HubHeader';
import { volunteerService } from '../services/volunteerService';
import { eventService } from '../services/eventService';
import { useVolunteerLookups } from '../hooks/useVolunteerLookups';
import { MATCHING_ORDERS, skillLabel, formatLocation, formatDateTime } from '../data/volunteerPresets';
import '../components/volunteer/VolunteerShared.css';
import './TaskBoardPage.css';

const EMPTY_FORM = {
  title: '',
  eventId: '',
  requiredSkills: [],
  slots: 1,
  address: '',
  city: '',
  latitude: '',
  longitude: '',
};

const toNumberOrNull = (v) => (v === '' || v === null || v === undefined ? null : Number(v));

export default function TaskBoardPage({ user }) {
  const [activeTab, setActiveTab] = useState('BOARD'); // 'BOARD' | 'NEW'
  const [tasks, setTasks] = useState([]);
  const [showCompleted, setShowCompleted] = useState(false);
  const [selectedTaskId, setSelectedTaskId] = useState(null);
  const [order, setOrder] = useState('preferred');
  const [maxKm, setMaxKm] = useState('');
  const [matches, setMatches] = useState([]);
  const [isMatching, setIsMatching] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [offline, setOffline] = useState(false);
  const [message, setMessage] = useState(null);
  const [isNotifying, setIsNotifying] = useState(false);
  const [form, setForm] = useState(EMPTY_FORM);
  const [isCreating, setIsCreating] = useState(false);
  const [events, setEvents] = useState([]); // events a new task can belong to
  const { skills: skillOptions } = useVolunteerLookups();

  // Events that have not finished yet, for the New Task form
  useEffect(() => {
    eventService.getEvents()
      .then((list) => setEvents(list.filter((e) => e.status === 'SCHEDULED' || e.status === 'ONGOING')))
      .catch(() => setEvents([]));
  }, []);

  // Load tasks
  useEffect(() => {
    let active = true;
    volunteerService.listTasks(!showCompleted)
      .then((list) => {
        if (!active) return;
        setTasks(list);
        setOffline(volunteerService.isOffline());
        setSelectedTaskId((current) => (list.some((t) => t.id === current) ? current : list[0]?.id ?? null));
      })
      .catch((err) => active && setMessage({ type: 'error', text: err.message }));
    return () => {
      active = false;
    };
  }, [showCompleted, refreshKey]);

  // Rank the eligible volunteers for the selected task with the chosen strategy
  useEffect(() => {
    if (selectedTaskId === null) return undefined;
    let active = true;
    Promise.resolve()
      .then(() => {
        if (active) setIsMatching(true);
        return volunteerService.getEligible(selectedTaskId, order, toNumberOrNull(maxKm));
      })
      .then((list) => {
        if (!active) return;
        setMatches(list);
        setOffline(volunteerService.isOffline());
      })
      .catch((err) => active && setMessage({ type: 'error', text: err.message }))
      .finally(() => active && setIsMatching(false));
    return () => {
      active = false;
    };
  }, [selectedTaskId, order, maxKm, refreshKey]);

  const selectedTask = tasks.find((t) => t.id === selectedTaskId) || null;
  const orderInfo = MATCHING_ORDERS.find((o) => o.value === order);

  const handleNotify = async () => {
    setIsNotifying(true);
    try {
      const notified = await volunteerService.notifyVolunteers(selectedTaskId, order, toNumberOrNull(maxKm));
      setMessage({
        type: 'success',
        text: notified.length
          ? `Notified ${notified.length} volunteer(s): ${notified.map((m) => m.name).join(', ')}.`
          : 'Nobody to notify for this task.',
      });
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    } finally {
      setIsNotifying(false);
    }
  };

  const handleComplete = async () => {
    try {
      await volunteerService.completeTask(selectedTaskId);
      setMessage({ type: 'success', text: `"${selectedTask.title}" is completed. Volunteer hours were logged.` });
      setRefreshKey((k) => k + 1);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    setIsCreating(true);
    setMessage(null);
    try {
      const hasLocation = form.address || form.city || form.latitude !== '' || form.longitude !== '';
      const created = await volunteerService.createTask({
        title: form.title.trim(),
        eventId: toNumberOrNull(form.eventId),
        requiredSkills: form.requiredSkills,
        slots: Number(form.slots) || 1,
        location: hasLocation
          ? {
            address: form.address || null,
            city: form.city || null,
            latitude: toNumberOrNull(form.latitude),
            longitude: toNumberOrNull(form.longitude),
          }
          : null,
      });
      setMessage({ type: 'success', text: `Task "${created.title}" created.` });
      setForm(EMPTY_FORM);
      setSelectedTaskId(created.id);
      setRefreshKey((k) => k + 1);
      setActiveTab('BOARD');
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    } finally {
      setIsCreating(false);
    }
  };

  const setField = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));
  const toggleSkill = (value) => setForm((f) => ({
    ...f,
    requiredSkills: f.requiredSkills.includes(value)
      ? f.requiredSkills.filter((s) => s !== value)
      : [...f.requiredSkills, value],
  }));

  const tabs = [
    { id: 'BOARD', label: 'Task Board', icon: ClipboardList, count: tasks.length },
    { id: 'NEW', label: 'New Task', icon: PlusCircle },
  ];

  return (
    <div className="tk-vol-page">
      <Navbar user={user} />

      <main className="tk-vol-main">
        <div className="tk-vol-container">
          <HubHeader
            user={user}
            title="Task Board"
            subtitle="Pick a task to see which volunteers can take it, ranked by the matching order you choose."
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
            <div className={`tk-vol-alert tk-vol-alert--${message.type} tk-task-board__message`}>{message.text}</div>
          )}

          {activeTab === 'BOARD' && (
            <div className="tk-vol-grid tk-vol-grid--wide-right tk-vol-fade">
              {/* Left: task list */}
              <div className="tk-vol-stack">
                <div className="tk-vol-section__row">
                  <span className="tk-vol-section__label">Tasks</span>
                  <div className="tk-vol-toggle">
                    <button
                      type="button"
                      className={`tk-vol-toggle__btn ${!showCompleted ? 'tk-vol-toggle__btn--active' : ''}`}
                      onClick={() => setShowCompleted(false)}
                    >
                      Open
                    </button>
                    <button
                      type="button"
                      className={`tk-vol-toggle__btn ${showCompleted ? 'tk-vol-toggle__btn--active' : ''}`}
                      onClick={() => setShowCompleted(true)}
                    >
                      All
                    </button>
                  </div>
                </div>

                {tasks.length === 0 ? (
                  <Card padding="lg">
                    <EmptyState
                      icon={ClipboardList}
                      title="No tasks yet"
                      description="Create a task and the board will rank volunteers for it."
                      action={<Button variant="outline" onClick={() => setActiveTab('NEW')}>New task</Button>}
                    />
                  </Card>
                ) : (
                  <div className="tk-vol-list">
                    {tasks.map((task) => (
                      <button
                        key={task.id}
                        type="button"
                        className={`tk-vol-item ${task.id === selectedTaskId ? 'tk-vol-item--active' : ''}`}
                        onClick={() => setSelectedTaskId(task.id)}
                      >
                        <span className="tk-vol-item__title">{task.title}</span>
                        <span className="tk-vol-item__meta">
                          {task.completed && <Badge variant="success" size="sm">Completed</Badge>}
                          {task.eventType && <Badge variant="info" size="sm">{task.eventType}</Badge>}
                          {(task.requiredSkills || []).map((s) => (
                            <Badge key={s} variant="outline" size="sm">{skillLabel(s)}</Badge>
                          ))}
                        </span>
                        <span className="tk-vol-item__meta">
                          <Users size={13} /> {task.assigneeUserIds.length}/{task.slots} spots
                          <MapPin size={13} /> {formatLocation(task.location)}
                        </span>
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Right: ranked eligible volunteers */}
              <Card elevation="sm" padding="none">
                <div className="tk-vol-table-card__header">
                  <div>
                    <h3 className="tk-vol-card__title">Eligible volunteers</h3>
                    <p className="tk-vol-table__muted">
                      {selectedTask ? selectedTask.title : 'Select a task'}
                    </p>
                  </div>
                  <div className="tk-vol-toggle" role="radiogroup" aria-label="Matching order">
                    {MATCHING_ORDERS.map((o) => (
                      <button
                        key={o.value}
                        type="button"
                        role="radio"
                        aria-checked={order === o.value}
                        className={`tk-vol-toggle__btn ${order === o.value ? 'tk-vol-toggle__btn--active' : ''}`}
                        onClick={() => setOrder(o.value)}
                      >
                        {o.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="tk-task-board__controls">
                  <span className="tk-vol-table__muted">{orderInfo?.hint}</span>
                  <label className="tk-vol-toolbar__picker">
                    Within
                    <input
                      className="tk-vol-input tk-task-board__km"
                      type="number"
                      min="1"
                      placeholder="50"
                      value={maxKm}
                      onChange={(e) => setMaxKm(e.target.value)}
                    />
                    km
                  </label>
                </div>

                {matches.length === 0 || !selectedTask ? (
                  <div className="tk-vol-empty-wrap">
                    <EmptyState
                      icon={Users}
                      title={isMatching ? 'Ranking volunteers…' : 'No eligible volunteers'}
                      description={selectedTask?.completed
                        ? 'This task is completed.'
                        : 'Nobody available has the required skills within this distance, or the task is full.'}
                    />
                  </div>
                ) : (
                  <div className="tk-vol-table-container">
                    <table className="tk-vol-table">
                      <thead>
                        <tr>
                          <th>#</th>
                          <th>Volunteer</th>
                          <th>Role</th>
                          <th>Distance</th>
                          <th>Likes this event type</th>
                        </tr>
                      </thead>
                      <tbody>
                        {matches.map((m) => (
                          <tr key={m.userId}>
                            <td><span className="tk-vol-table__rank">{m.rank}</span></td>
                            <td className="tk-vol-table__strong">{m.name}</td>
                            <td>{m.roleTitle}</td>
                            <td>
                              {m.distanceKm === null || m.distanceKm === undefined || !Number.isFinite(m.distanceKm)
                                ? '—'
                                : `${Number(m.distanceKm).toFixed(1)} km`}
                            </td>
                            <td>
                              {m.prefersEventType
                                ? <Badge variant="primary" size="sm" icon={<Heart size={11} />}>Yes</Badge>
                                : <span className="tk-vol-table__muted">No</span>}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}

                {selectedTask && !selectedTask.completed && (
                  <div className="tk-vol-table-card__footer tk-task-board__footer">
                    <Button
                      variant="outline"
                      size="sm"
                      iconLeft={<CheckCircle2 size={15} />}
                      onClick={handleComplete}
                    >
                      Mark completed
                    </Button>
                    <Button
                      size="sm"
                      iconLeft={<BellRing size={15} />}
                      isLoading={isNotifying}
                      disabled={matches.length === 0}
                      onClick={handleNotify}
                    >
                      Notify in this order
                    </Button>
                  </div>
                )}
              </Card>
            </div>
          )}

          {activeTab === 'NEW' && (
            <Card elevation="sm" padding="lg" className="tk-vol-fade tk-task-board__form-card">
              <h3 className="tk-vol-card__title">New task</h3>
              <p className="tk-vol-card__subtitle">
                Volunteers need at least one of the required skills to be matched to the task.
                A task linked to an event takes its time and type from that event.
              </p>
              <form onSubmit={handleCreate}>
                <div className="tk-vol-section">
                  <div className="tk-vol-fields">
                    <label className="tk-vol-field tk-vol-field--full">
                      <span className="tk-vol-field__label">Title</span>
                      <input className="tk-vol-input" required value={form.title} onChange={setField('title')} />
                    </label>
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">Event (optional)</span>
                      <select className="tk-vol-input" value={form.eventId} onChange={setField('eventId')}>
                        <option value="">No event</option>
                        {events.map((ev) => (
                          <option key={ev.id} value={ev.id}>
                            {ev.title} ({ev.type}, {formatDateTime(ev.startDateTime)})
                          </option>
                        ))}
                      </select>
                    </label>
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">Volunteers needed</span>
                      <input className="tk-vol-input" type="number" min="1" required value={form.slots} onChange={setField('slots')} />
                    </label>
                  </div>
                </div>

                <div className="tk-vol-section">
                  <span className="tk-vol-section__label">Required skills</span>
                  <div className="tk-vol-chips">
                    {skillOptions.map((s) => (
                      <button
                        key={s.value}
                        type="button"
                        className={`tk-vol-chip ${form.requiredSkills.includes(s.value) ? 'tk-vol-chip--active' : ''}`}
                        onClick={() => toggleSkill(s.value)}
                      >
                        {s.name}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="tk-vol-section">
                  <span className="tk-vol-section__label">Location</span>
                  <div className="tk-vol-fields">
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">Address</span>
                      <input className="tk-vol-input" value={form.address} onChange={setField('address')} />
                    </label>
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">City</span>
                      <input className="tk-vol-input" value={form.city} onChange={setField('city')} />
                    </label>
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">Latitude</span>
                      <input className="tk-vol-input" type="number" step="any" value={form.latitude} onChange={setField('latitude')} />
                    </label>
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">Longitude</span>
                      <input className="tk-vol-input" type="number" step="any" value={form.longitude} onChange={setField('longitude')} />
                    </label>
                  </div>
                </div>

                <div className="tk-vol-actions">
                  <Button variant="ghost" onClick={() => setForm(EMPTY_FORM)}>Clear</Button>
                  <Button type="submit" iconLeft={<PlusCircle size={16} />} isLoading={isCreating}>
                    Create task
                  </Button>
                </div>
              </form>
            </Card>
          )}
        </div>
      </main>

      <Footer />
    </div>
  );
}
