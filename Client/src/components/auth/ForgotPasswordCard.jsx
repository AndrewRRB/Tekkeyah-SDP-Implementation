import { useState } from 'react';
import { ArrowRight, Eye, EyeOff, KeyRound, Lock, Mail } from 'lucide-react';
import { authService } from '../../services/authService';
import Button from '../common/Button';
import './AuthCard.css';

/**
 * "Forgot password?" in two steps: ask for a code, then enter it with a new password.
 * onDone(email) runs after the password was changed.
 */
export default function ForgotPasswordCard({ initialEmail = '', onDone, onCancel }) {
  const [codeRequested, setCodeRequested] = useState(false);
  const [email, setEmail] = useState(initialEmail);
  const [code, setCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMessage(null);
    setIsLoading(true);
    try {
      if (codeRequested) {
        await authService.resetPassword({ email: email.trim(), code, newPassword });
        onDone(email.trim());
      } else {
        await authService.forgotPassword(email.trim());
        setCodeRequested(true);
      }
    } catch (err) {
      setErrorMessage(err.message || 'Something went wrong. Please try again.');
    } finally {
      setIsLoading(false);
    }
  };

  const askForNewCode = () => {
    setCodeRequested(false);
    setCode('');
    setErrorMessage(null);
  };

  return (
    <div className="tk-auth-card">
      <div className="tk-auth-card__top">
        <div className="tk-auth-card__titles">
          <h2 className="tk-auth-card__title">Reset your password</h2>
          <p className="tk-auth-card__subtitle" role="status">
            {codeRequested
              ? `If ${email.trim()} has an account, we sent it a 6-digit code. It works for 10 minutes. You can ask for 3 codes an hour.`
              : 'Enter your email and we will send you a code the way you chose to be notified.'}
          </p>
        </div>
      </div>

      {errorMessage && (
        <div className="tk-auth-card__alert" role="alert">
          {errorMessage}
        </div>
      )}

      <form onSubmit={handleSubmit} className="tk-auth-card__form">
        {!codeRequested && (
          <div className="tk-auth-card__field">
            <label className="tk-auth-card__label" htmlFor="reset-email">
              Email
            </label>
            <div className="tk-auth-card__input-wrap">
              <Mail size={18} className="tk-auth-card__input-icon" />
              <input
                id="reset-email"
                type="email"
                required
                autoComplete="email"
                placeholder="name@tekkeyah.org"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="tk-auth-card__input"
              />
            </div>
          </div>
        )}

        {codeRequested && (
          <>
            <div className="tk-auth-card__field">
              <div className="tk-auth-card__label-row">
                <label className="tk-auth-card__label" htmlFor="reset-code">
                  6-digit code
                </label>
                <button type="button" className="tk-auth-card__link" onClick={askForNewCode}>
                  Send a new code
                </button>
              </div>
              <div className="tk-auth-card__input-wrap">
                <KeyRound size={18} className="tk-auth-card__input-icon" />
                <input
                  id="reset-code"
                  type="text"
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  required
                  pattern="[0-9]{6}"
                  maxLength={6}
                  title="The 6 digits we sent you"
                  placeholder="123456"
                  value={code}
                  onChange={(e) => setCode(e.target.value.replace(/[^0-9]/g, ''))}
                  className="tk-auth-card__input"
                />
              </div>
            </div>

            <div className="tk-auth-card__field">
              <label className="tk-auth-card__label" htmlFor="reset-password">
                New password
              </label>
              <div className="tk-auth-card__input-wrap">
                <Lock size={18} className="tk-auth-card__input-icon" />
                <input
                  id="reset-password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="new-password"
                  required
                  minLength={8}
                  placeholder="At least 8 characters"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  className="tk-auth-card__input"
                />
                <button
                  type="button"
                  className="tk-auth-card__eye-btn"
                  onClick={() => setShowPassword(!showPassword)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            </div>
          </>
        )}

        <Button
          type="submit"
          variant="primary"
          size="lg"
          fullWidth
          isLoading={isLoading}
          iconRight={<ArrowRight size={18} />}
        >
          {codeRequested ? 'Change Password' : 'Send Code'}
        </Button>
        <button type="button" className="tk-auth-card__link" onClick={onCancel}>
          Back to sign in
        </button>
      </form>
    </div>
  );
}
