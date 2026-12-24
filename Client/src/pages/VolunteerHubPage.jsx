import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { UserRound, Compass, CalendarClock, MapPin, Users, LogOut, Save, WifiOff, HeartHandshake } from 'lucide-react';
import Navbar from '../components/layout/Navbar';
import Footer from '../components/layout/Footer';
import Card from '../components/common/Card';
import Badge from '../components/common/Badge';
import Button from '../components/common/Button';
import PaymentBadge from '../components/common/PaymentBadge';
import EmptyState from '../components/common/EmptyState';
import Modal from '../components/common/Modal';
import HubHeader from '../components/volunteer/HubHeader';
import RoleCard from '../components/volunteer/RoleCard';
import { volunteerService } from '../services/volunteerService';
import { useVolunteerLookups, withChosen } from '../hooks/useVolunteerLookups';
import {
  skillLabel,
  formatDateTime,
  formatLocation,
} from '../data/volunteerPresets';
import '../components/volunteer/VolunteerShared.css';
import './VolunteerHubPage.css';

const EMPTY_LOCATION = { address: '', city: '', latitude: '', longitude: '' };

const toggle = (list, value) => (list.includes(value) ? list.filter((v) => v !== value) : [...list, value]);
const sameSet = (a, b) => a.length === b.length && a.every((v) => b.includes(v));
const toNumberOrNull = (v) => (v === '' || v === null || v === undefined ? null : Number(v));

const shiftStatus = ({ hoursLogged, cancelled }) => {
  if (hoursLogged) return { label: 'Logged', variant: 'success' };
  if (cancelled) return { label: 'Cancelled', variant: 'critical' };
  return { label: 'Upcoming', variant: 'warning' };
};

export default function VolunteerHubPage({ user }) {
  const [activeTab, setActiveTab] = useState('PROFILE'); // 'PROFILE' | 'OPPORTUNITIES' | 'SHIFTS'
  const userId = user.id; // the signed-in user: volunteers see and change only their own profile
  const { skills: skillOptions, eventTypes: eventTypeOptions } = useVolunteerLookups();
  const [volunteer, setVolunteer] = useState(null);
  const [notVolunteer, setNotVolunteer] = useState(false); // the account has no volunteer role yet
  const [opportunities, setOpportunities] = useState([]);
  const [shifts, setShifts] = useState([]);
  const [maxKm, setMaxKm] = useState('');
  const [refreshKey, setRefreshKey] = useState(0);
  const [offline, setOffline] = useState(false);
  const [message, setMessage] = useState(null); // { type: 'success' | 'error', text }

  // Profile form draft
  const [draftSkills, setDraftSkills] = useState([]);
  const [draftAvailable, setDraftAvailable] = useState(true);
  const [draftPrefs, setDraftPrefs] = useState([]);
  const [draftLocation, setDraftLocation] = useState(EMPTY_LOCATION);
  const [isSaving, setIsSaving] = useState(false);

  // Sign-up modal
  const [signUpTask, setSignUpTask] = useState(null);
  const [shiftStart, setShiftStart] = useState('');
  const [shiftEnd, setShiftEnd] = useState('');
  const [isSigningUp, setIsSigningUp] = useState(false);

  // Load this user's volunteer profile, then the tasks they can take and their shifts
  useEffect(() => {
    let active = true;
    volunteerService.getVolunteer(userId)
      .then(async (profile) => {
        const [tasks, shiftList] = await Promise.all([
          volunteerService.getOpportunities(userId, toNumberOrNull(maxKm)),
          volunteerService.getShifts(userId),
        ]);
        if (!active) return;
        setVolunteer(profile);
        setNotVolunteer(false);
        setOpportunities(tasks);
        setShifts(shiftList);
        setOffline(volunteerService.isOffline());
        setDraftSkills(profile.skills || []);
        setDraftAvailable(profile.available);
        setDraftPrefs(profile.preferredEventTypes || []);
        setDraftLocation({ ...EMPTY_LOCATION, ...(profile.location || {}) });
      })
      .catch((err) => {
        if (!active) return;
        if (/is not a volunteer/.test(err.message)) setNotVolunteer(true);
        else setMessage({ type: 'error', text: err.message });
      });
    return () => {
      active = false;
    };
  }, [userId, maxKm, refreshKey]);

  const handleSaveProfile = async () => {
    if (!volunteer) return;
    setIsSaving(true);
    setMessage(null);
    try {
      const notes = [];
      if (!sameSet(draftSkills, volunteer.skills || [])) {
        const result = await volunteerService.updateSkills(volunteer.userId, draftSkills);
        if (result.droppedTaskIds?.length) {
          notes.push(`You were removed from ${result.droppedTaskIds.length} task(s) that need a skill you no longer have.`);
        }
      }
      if (draftAvailable !== volunteer.available) {
        await volunteerService.setAvailability(volunteer.userId, draftAvailable);
      }
      if (!sameSet(draftPrefs, volunteer.preferredEventTypes || [])) {
        await volunteerService.updatePreferences(volunteer.userId, draftPrefs);
      }
      await volunteerService.setLocation(volunteer.userId, {
        address: draftLocation.address || null,
        city: draftLocation.city || null,
        latitude: toNumberOrNull(draftLocation.latitude),
        longitude: toNumberOrNull(draftLocation.longitude),
      });
      setMessage({ type: 'success', text: ['Profile saved.', ...notes].join(' ') });
      setRefreshKey((k) => k + 1);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    } finally {
      setIsSaving(false);
    }
  };

  const openSignUp = (task) => {
    setSignUpTask(task);
    setShiftStart('');
    setShiftEnd('');
  };

  const handleSignUp = async () => {
    if (!signUpTask || !volunteer) return;
    setIsSigningUp(true);
    try {
      await volunteerService.signUp(signUpTask.id, volunteer.userId, shiftStart, shiftEnd);
      setMessage({ type: 'success', text: `You signed up for "${signUpTask.title}".` });
      setSignUpTask(null);
      setRefreshKey((k) => k + 1);
      setActiveTab('SHIFTS');
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
      setSignUpTask(null);
    } finally {
      setIsSigningUp(false);
    }
  };

  const handleLeave = async (shift) => {
    try {
      await volunteerService.leaveTask(shift.taskId, volunteer.userId);
      setMessage({ type: 'success', text: `You left "${shift.taskTitle}".` });
      setRefreshKey((k) => k + 1);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  };

  const tabs = [
    { id: 'PROFILE', label: 'My Profile', icon: UserRound },
    { id: 'OPPORTUNITIES', label: 'Opportunities', icon: Compass, count: opportunities.length },
    { id: 'SHIFTS', label: 'My Shifts', icon: CalendarClock, count: shifts.length },
  ];

  return (
    <div className="tk-vol-page">
      <Navbar user={user} />

      <main className="tk-vol-main">
        <div className="tk-vol-container">
          <HubHeader
            user={user}
            title="My Volunteering"
            subtitle="Keep your skills and availability up to date, find tasks near you and track your shifts."
            tabs={volunteer ? tabs : []}
            activeTab={activeTab}
            onTabChange={setActiveTab}
          />

          {offline && (
            <div className="tk-vol-toolbar">
              <Badge variant="warning" icon={<WifiOff size={12} />}>Server offline: showing demo data</Badge>
            </div>
          )}

          {message && (
            <div className={`tk-vol-alert tk-vol-alert--${message.type} tk-volunteer-hub__message`}>{message.text}</div>
          )}

          {notVolunteer && (
            <Card padding="lg">
              <EmptyState
                icon={HeartHandshake}
                title="You are not a volunteer yet"
                description={user.admin
                  ? 'Admins run tasks from the Task Board. To volunteer yourself, add the Volunteer role to your account.'
                  : 'Add the Volunteer role to your account and choose your skills, then come back to find tasks.'}
                action={
                  <Link to="/account" state={{ role: 'VOLUNTEER' }}>
                    <Button variant="outline">Become a volunteer</Button>
                  </Link>
                }
              />
            </Card>
          )}

          {/* Tab 1: profile */}
          {volunteer && activeTab === 'PROFILE' && (
            <div className="tk-vol-grid tk-vol-fade">
              <RoleCard volunteer={volunteer} />

              <Card elevation="sm" padding="lg">
                <h3 className="tk-vol-card__title">Profile</h3>
                <p className="tk-vol-card__subtitle">
                  Changes are saved when you press Save. Your skills are the same ones shown on your{' '}
                  <Link to="/account">account page</Link>.
                </p>

                <div className="tk-vol-section">
                  <span className="tk-vol-section__label">Skills</span>
                  <div className="tk-vol-chips">
                    {withChosen(skillOptions, volunteer.skills || [], skillLabel).map((s) => (
                      <button
                        key={s.value}
                        type="button"
                        className={`tk-vol-chip ${draftSkills.includes(s.value) ? 'tk-vol-chip--active' : ''}`}
                        onClick={() => setDraftSkills((prev) => toggle(prev, s.value))}
                      >
                        {s.name}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="tk-vol-section">
                  <div className="tk-vol-section__row">
                    <span className="tk-vol-section__label">Availability</span>
                    <div className="tk-vol-toggle">
                      <button
                        type="button"
                        className={`tk-vol-toggle__btn ${draftAvailable ? 'tk-vol-toggle__btn--active' : ''}`}
                        onClick={() => setDraftAvailable(true)}
                      >
                        Available
                      </button>
                      <button
                        type="button"
                        className={`tk-vol-toggle__btn ${!draftAvailable ? 'tk-vol-toggle__btn--active' : ''}`}
                        onClick={() => setDraftAvailable(false)}
                      >
                        Away
                      </button>
                    </div>
                  </div>
                </div>

                <div className="tk-vol-section">
                  <span className="tk-vol-section__label">Event types I prefer</span>
                  <div className="tk-vol-chips">
                    {withChosen(eventTypeOptions, volunteer.preferredEventTypes || []).map((type) => (
                      <button
                        key={type.value}
                        type="button"
                        className={`tk-vol-chip ${draftPrefs.includes(type.value) ? 'tk-vol-chip--active' : ''}`}
                        onClick={() => setDraftPrefs((prev) => toggle(prev, type.value))}
                      >
                        {type.name}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="tk-vol-section">
                  <span className="tk-vol-section__label">Location</span>
                  <div className="tk-vol-fields">
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">Address</span>
                      <input
                        className="tk-vol-input"
                        value={draftLocation.address || ''}
                        onChange={(e) => setDraftLocation((l) => ({ ...l, address: e.target.value }))}
                      />
                    </label>
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">City</span>
                      <input
                        className="tk-vol-input"
                        value={draftLocation.city || ''}
                        onChange={(e) => setDraftLocation((l) => ({ ...l, city: e.target.value }))}
                      />
                    </label>
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">Latitude</span>
                      <input
                        className="tk-vol-input"
                        type="number"
                        step="any"
                        value={draftLocation.latitude ?? ''}
                        onChange={(e) => setDraftLocation((l) => ({ ...l, latitude: e.target.value }))}
                      />
                    </label>
                    <label className="tk-vol-field">
                      <span className="tk-vol-field__label">Longitude</span>
                      <input
                        className="tk-vol-input"
                        type="number"
                        step="any"
                        value={draftLocation.longitude ?? ''}
                        onChange={(e) => setDraftLocation((l) => ({ ...l, longitude: e.target.value }))}
                      />
                    </label>
                  </div>
                </div>

                <div className="tk-vol-actions">
                  <Button iconLeft={<Save size={16} />} isLoading={isSaving} onClick={handleSaveProfile}>
                    Save profile
                  </Button>
                </div>
              </Card>
            </div>
          )}

          {/* Tab 2: open tasks this volunteer can take */}
          {volunteer && activeTab === 'OPPORTUNITIES' && (
            <div className="tk-vol-stack tk-vol-fade">
              <div className="tk-vol-toolbar tk-volunteer-hub__filters">
                <span className="tk-vol-card__subtitle tk-volunteer-hub__note">
                  Open tasks that match your skills, nearest first.
                </span>
                <label className="tk-vol-toolbar__picker">
                  Within
                  <input
                    className="tk-vol-input tk-volunteer-hub__km"
                    type="number"
                    min="1"
                    placeholder="50"
                    value={maxKm}
                    onChange={(e) => setMaxKm(e.target.value)}
                  />
                  km
                </label>
              </div>

              {opportunities.length === 0 ? (
                <Card padding="lg">
                  <EmptyState
                    icon={Compass}
                    title="No open tasks for you right now"
                    description={volunteer.available
                      ? 'Try a larger distance, or add skills to your profile.'
                      : 'You are marked as away. Set yourself as available to see tasks.'}
                  />
                </Card>
              ) : (
                <div className="tk-volunteer-hub__task-grid">
                  {opportunities.map((task) => (
                    <Card key={task.id} elevation="sm" padding="lg" hover className="tk-volunteer-hub__task">
                      <div className="tk-vol-item__meta">
                        {task.eventType && <Badge variant="info" size="sm">{task.eventType}</Badge>}
                        {(task.requiredSkills || []).map((s) => (
                          <Badge key={s} variant="outline" size="sm">{skillLabel(s)}</Badge>
                        ))}
                      </div>
                      <h3 className="tk-vol-card__title">{task.title}</h3>
                      {task.eventTitle && <p className="tk-vol-table__muted">{task.eventTitle}</p>}
                      <div className="tk-vol-item__meta">
                        <MapPin size={14} />
                        <span>{formatLocation(task.location)}</span>
                      </div>
                      <div className="tk-vol-item__meta">
                        <Users size={14} />
                        <span>{task.assigneeUserIds.length} of {task.slots} spots taken</span>
                      </div>
                      <div className="tk-vol-actions">
                        <Button size="sm" onClick={() => openSignUp(task)}>Sign up</Button>
                      </div>
                    </Card>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* Tab 3: shifts */}
          {volunteer && activeTab === 'SHIFTS' && (
            <Card elevation="sm" padding="none" className="tk-vol-fade">
              <div className="tk-vol-table-card__header">
                <div>
                  <h3 className="tk-vol-card__title">My shifts</h3>
                  <p className="tk-vol-table__muted">Hours are added to your total when the task is completed.</p>
                </div>
              </div>
              {shifts.length === 0 ? (
                <div className="tk-vol-empty-wrap">
                  <EmptyState
                    icon={CalendarClock}
                    title="No shifts yet"
                    description="Sign up for a task to get your first shift."
                    action={<Button variant="outline" onClick={() => setActiveTab('OPPORTUNITIES')}>Find tasks</Button>}
                  />
                </div>
              ) : (
                <div className="tk-vol-table-container">
                  <table className="tk-vol-table">
                    <thead>
                      <tr>
                        <th>Task</th>
                        <th>Start</th>
                        <th>End</th>
                        <th>Hours</th>
                        <th>Status</th>
                        <th aria-label="Actions" />
                      </tr>
                    </thead>
                    <tbody>
                      {shifts.map((s) => (
                        <tr key={s.id}>
                          <td className="tk-vol-table__strong">{s.taskTitle}</td>
                          <td>{formatDateTime(s.start)}</td>
                          <td>{formatDateTime(s.end)}</td>
                          <td>{s.hours}</td>
                          <td>
                            <div className="tk-vol-item__meta">
                              <Badge variant={shiftStatus(s).variant} size="sm">{shiftStatus(s).label}</Badge>
                              {s.cancelled && <PaymentBadge status={s.paymentStatus} />}
                            </div>
                          </td>
                          <td>
                            {!s.hoursLogged && (
                              <Button size="sm" variant="ghost" iconLeft={<LogOut size={14} />} onClick={() => handleLeave(s)}>
                                Leave
                              </Button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
              <div className="tk-vol-table-card__footer">
                Total hours served: {Number(volunteer.totalHours || 0).toLocaleString('en-US', { maximumFractionDigits: 1 })}
              </div>
            </Card>
          )}
        </div>
      </main>

      <Modal
        isOpen={signUpTask !== null}
        onClose={() => setSignUpTask(null)}
        title="Sign up for this task"
        subtitle={signUpTask?.title}
      >
        <div className="tk-vol-stack">
          <p className="tk-vol-table__muted">
            Leave the times empty to use the event&apos;s own start and end time.
          </p>
          <div className="tk-vol-fields">
            <label className="tk-vol-field">
              <span className="tk-vol-field__label">Shift start</span>
              <input
                className="tk-vol-input"
                type="datetime-local"
                value={shiftStart}
                onChange={(e) => setShiftStart(e.target.value)}
              />
            </label>
            <label className="tk-vol-field">
              <span className="tk-vol-field__label">Shift end</span>
              <input
                className="tk-vol-input"
                type="datetime-local"
                value={shiftEnd}
                onChange={(e) => setShiftEnd(e.target.value)}
              />
            </label>
          </div>
          <div className="tk-vol-actions">
            <Button variant="ghost" onClick={() => setSignUpTask(null)}>Cancel</Button>
            <Button isLoading={isSigningUp} onClick={handleSignUp}>Confirm sign-up</Button>
          </div>
        </div>
      </Modal>

      <Footer />
    </div>
  );
}
