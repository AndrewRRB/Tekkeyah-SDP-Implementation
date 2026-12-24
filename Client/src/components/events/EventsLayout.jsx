import Navbar from '../layout/Navbar';
import Footer from '../layout/Footer';
import './EventsLayout.css';

/** Page frame shared by the event list, event page and manage events page. */
export default function EventsLayout({ user, children }) {
  return (
    <div className="tk-events-page">
      <Navbar user={user} />
      <main className="tk-events-main">
        <div className="tk-events-container">{children}</div>
      </main>
      <Footer />
    </div>
  );
}
