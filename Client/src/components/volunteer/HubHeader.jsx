import { NavLink } from 'react-router-dom';
import './HubHeader.css';

/**
 * Page header shared by the Volunteer Hub pages: title, subtitle, a pill tab
 * switcher (same look as the Giving Hub) and links between the three pages.
 * The Task Board and Programs pages are for admins, so only admins see their links.
 */
export default function HubHeader({ user, title, subtitle, tabs = [], activeTab, onTabChange }) {
  return (
    <div className="tk-hub-header">
      <nav className="tk-hub-header__pages" aria-label="Volunteer Hub pages">
        <NavLink end to="/volunteer-hub" className={({ isActive }) => `tk-hub-header__page ${isActive ? 'tk-hub-header__page--active' : ''}`}>
          My Volunteering
        </NavLink>
        {user?.admin && (
          <>
            <NavLink to="/volunteer-hub/tasks" className={({ isActive }) => `tk-hub-header__page ${isActive ? 'tk-hub-header__page--active' : ''}`}>
              Task Board
            </NavLink>
            <NavLink to="/volunteer-hub/programs" className={({ isActive }) => `tk-hub-header__page ${isActive ? 'tk-hub-header__page--active' : ''}`}>
              Programs & Distributions
            </NavLink>
          </>
        )}
      </nav>

      <div className="tk-hub-header__row">
        <div className="tk-hub-header__titles">
          <h1 className="tk-hub-header__title">{title}</h1>
          <p className="tk-hub-header__subtitle">{subtitle}</p>
        </div>

        {tabs.length > 0 && (
          <div className="tk-hub-header__tabs" role="tablist">
            {tabs.map(({ id, label, icon: Icon, count }) => (
              <button
                key={id}
                type="button"
                role="tab"
                aria-selected={activeTab === id}
                className={`tk-hub-header__tab ${activeTab === id ? 'tk-hub-header__tab--active' : ''}`}
                onClick={() => onTabChange(id)}
              >
                {Icon && <Icon size={16} />}
                <span>{label}</span>
                {count > 0 && <span className="tk-hub-header__count-badge">{count}</span>}
              </button>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
