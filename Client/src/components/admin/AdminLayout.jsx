import { NavLink } from 'react-router-dom';
import { BadgeCheck, CalendarDays, TableProperties, Users } from 'lucide-react';
import Navbar from '../layout/Navbar';
import Footer from '../layout/Footer';
import './AdminLayout.css';

const SECTIONS = [
  { path: 'lookups', label: 'Lookup tables', icon: TableProperties },
  { path: 'beneficiaries', label: 'Beneficiaries', icon: BadgeCheck },
  { path: 'users', label: 'Users', icon: Users },
  { path: 'events', label: 'Events', icon: CalendarDays },
];

const tabClass = ({ isActive }) => `tk-admin-tab ${isActive ? 'tk-admin-tab--active' : ''}`;

/** Page frame shared by every admin section. actions: buttons next to the title. */
export default function AdminLayout({ user, subtitle, actions, children }) {
  return (
    <div className="tk-admin-page">
      <Navbar user={user} />

      <main className="tk-admin-main">
        <header className="tk-admin-header">
          <div>
            <h1 className="tk-admin-title">Control panel</h1>
            <p className="tk-admin-subtitle">{subtitle}</p>
          </div>
          {actions && <div className="tk-admin-header__actions">{actions}</div>}
        </header>

        <nav className="tk-admin-tabs" aria-label="Admin sections">
          {SECTIONS.map(({ path, label, icon: Icon }) => (
            <NavLink key={path} to={`/admin/${path}`} className={tabClass}>
              <Icon size={17} aria-hidden="true" /> {label}
            </NavLink>
          ))}
        </nav>

        {children}
      </main>

      <Footer />
    </div>
  );
}
