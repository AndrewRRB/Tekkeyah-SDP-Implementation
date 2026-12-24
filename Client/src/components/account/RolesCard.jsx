import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { HandHeart, HeartHandshake, Plus, ShieldCheck, UserCog } from 'lucide-react';
import Badge from '../common/Badge';
import Button from '../common/Button';
import { useLookupOptions } from '../../hooks/useLookupOptions';
import { userService } from '../../services/userService';
import { formatMoney } from '../../utils/event';
import './RolesCard.css';

/** Mirrors the server's Skill enum. */
const SKILLS = [
  { value: 'COOKING', title: 'Cooking' },
  { value: 'DRIVING', title: 'Driving' },
  { value: 'FIRST_AID', title: 'First aid' },
  { value: 'TEACHING', title: 'Teaching' },
];

const ROLES = [
  { key: 'donor', icon: HandHeart, title: 'Donor', invite: 'Give money, meals or supplies.' },
  { key: 'volunteer', icon: HeartHandshake, title: 'Volunteer', invite: 'Offer your time and skills.' },
  { key: 'beneficiary', icon: ShieldCheck, title: 'Beneficiary', invite: 'Ask for support and list what you need.' },
];

/** The role profiles of one user: join a role, choose volunteer skills, list what you need. */
export default function RolesCard({ user, onRoleAdded }) {
  const [profile, setProfile] = useState(null); // the full user record, null while loading
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(null); // the action that is running
  const askedRole = useLocation().state?.role?.toLowerCase(); // set by the landing page buttons

  useEffect(() => {
    userService
      .getUser(user.id)
      .then(setProfile)
      .catch((err) => setError(err.message));
  }, [user.id]);

  /** Runs one change and shows the new profile. Resolves to true when it worked. */
  const run = async (name, action) => {
    setBusy(name);
    setError(null);
    try {
      setProfile(await action());
      return true;
    } catch (err) {
      setError(err.message);
      return false;
    } finally {
      setBusy(null);
    }
  };

  const join = async (role) => {
    if (await run(role, () => userService.addRole(user.id, role))) onRoleAdded();
  };

  return (
    <section className="tk-settings-card" aria-labelledby="roles-heading">
      <div className="tk-settings-card__head">
        <div>
          <h2 id="roles-heading" className="tk-settings-card__title">
            Your Roles
          </h2>
          <p className="tk-settings-card__desc">One account can have more than one role.</p>
        </div>
        <UserCog size={20} className="tk-settings-card__corner-icon" aria-hidden="true" />
      </div>

      {error && (
        <p className="tk-settings-status tk-settings-status--error" role="alert">
          {error}
        </p>
      )}
      {!profile && !error && <p className="tk-settings-card__desc">Loading your roles...</p>}

      {profile && (
        <ul className="tk-settings-roles">
          {ROLES.map(({ key, icon: Icon, title, invite }) => (
            <li key={key} className={`tk-role ${askedRole === key && !profile[key] ? 'tk-role--asked' : ''}`}>
              <div className="tk-role__head">
                <span className="tk-settings-role__icon" aria-hidden="true">
                  <Icon size={17} />
                </span>
                <span className="tk-settings-role__text">
                  <span className="tk-settings-role__title">{title}</span>
                  {!profile[key] && <span className="tk-settings-role__detail">{invite}</span>}
                </span>
                {profile[key] ? (
                  <Badge size="sm" variant="success">
                    Active
                  </Badge>
                ) : (
                  <Button
                    size="sm"
                    variant="outline"
                    isLoading={busy === key}
                    disabled={Boolean(busy)}
                    aria-label={`Add the ${title.toLowerCase()} role`}
                    onClick={() => join(key)}
                  >
                    Add role
                  </Button>
                )}
              </div>

              {profile[key] && key === 'donor' && (
                <p className="tk-role__body">
                  You have given {formatMoney(profile.totalDonated)} so far. <Link to="/giving-hub">Open the Giving Hub</Link>
                </p>
              )}
              {profile[key] && key === 'volunteer' && (
                <SkillsForm
                  profile={profile}
                  isBusy={busy === 'skills'}
                  onSave={(skills) => run('skills', () => userService.updateSkills(user.id, skills))}
                />
              )}
              {profile[key] && key === 'beneficiary' && (
                <NeedsForm
                  profile={profile}
                  isBusy={busy === 'need'}
                  onAdd={(need) => run('need', () => userService.addNeed(user.id, need))}
                />
              )}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function SkillsForm({ profile, isBusy, onSave }) {
  const offered = useLookupOptions('SKILL', SKILLS);
  const [chosen, setChosen] = useState(profile.skills);
  const [isSaved, setIsSaved] = useState(false);

  // A skill the volunteer already has stays visible after an admin retires it
  const retired = SKILLS.filter((s) => profile.skills.includes(s.value) && !offered.some((o) => o.value === s.value));
  const isChanged = chosen.length !== profile.skills.length || chosen.some((s) => !profile.skills.includes(s));

  const toggle = (skill) => {
    setIsSaved(false);
    setChosen((prev) => (prev.includes(skill) ? prev.filter((s) => s !== skill) : [...prev, skill]));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setIsSaved(await onSave(chosen));
  };

  return (
    <form className="tk-role__body" onSubmit={handleSubmit}>
      <p>{profile.totalHours} volunteer hours logged.</p>
      <fieldset className="tk-role__skills">
        <legend>Your skills</legend>
        {[...offered, ...retired].map(({ value, name, title }) => (
          <label key={value} className="tk-role__skill">
            <input type="checkbox" checked={chosen.includes(value)} onChange={() => toggle(value)} />
            {name ?? title}
          </label>
        ))}
      </fieldset>
      <div className="tk-role__actions">
        <Button type="submit" size="sm" isLoading={isBusy} disabled={!isChanged}>
          Save skills
        </Button>
        {isSaved && !isChanged && <span role="status">Skills saved.</span>}
      </div>
    </form>
  );
}

function NeedsForm({ profile, isBusy, onAdd }) {
  const [need, setNeed] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (await onAdd(need.trim())) setNeed('');
  };

  return (
    <form className="tk-role__body" onSubmit={handleSubmit}>
      <p>
        {profile.verified
          ? 'You are verified, so donors can choose to help you.'
          : 'Waiting for an admin to verify you. Donors can choose to help you after that.'}
      </p>
      {profile.needs.length > 0 && (
        <ul className="tk-role__needs" aria-label="What you need">
          {profile.needs.map((item, i) => (
            <li key={`${item}-${i}`}>{item}</li>
          ))}
        </ul>
      )}
      <label className="tk-settings-label" htmlFor="role-need">
        Add something you need
      </label>
      <div className="tk-role__add">
        <input
          id="role-need"
          className="tk-settings-input tk-settings-input--plain"
          placeholder="e.g. winter clothes"
          maxLength={255}
          value={need}
          onChange={(e) => setNeed(e.target.value)}
        />
        <Button type="submit" variant="outline" iconLeft={<Plus size={16} />} isLoading={isBusy} disabled={!need.trim()}>
          Add
        </Button>
      </div>
    </form>
  );
}
