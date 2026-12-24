import { Navigate, useLocation } from 'react-router-dom';
import AuthPage from '../../pages/AuthPage';

/** Where each kind of account starts working. */
const homePathFor = (user) => {
  if (user.admin) return '/admin';
  return user.donor ? '/giving-hub' : '/account'; // volunteers and beneficiaries set up their role there
};

/** A page for signed-in users (or admins only). After signing in, the visitor comes back to it. */
export function RequireUser({ user, adminOnly = false, children }) {
  const location = useLocation();
  if (!user) return <Navigate to="/auth" replace state={{ from: location }} />;
  if (adminOnly && !user.admin) return <Navigate to="/" replace />;
  return children;
}

/** The sign-in page. It leaves by itself as soon as there is a user. */
export function SignInRoute({ user, onAuthSuccess }) {
  const from = useLocation().state?.from;
  if (!user) return <AuthPage onAuthSuccess={onAuthSuccess} />;
  return <Navigate to={from ?? homePathFor(user)} state={from?.state} replace />;
}
