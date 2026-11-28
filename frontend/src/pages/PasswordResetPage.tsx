import { useState, type FormEvent } from 'react';
import { ArrowLeft, ArrowRight, CheckCircle2, Film, ShieldCheck } from 'lucide-react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';

export function PasswordResetPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { logout } = useAuth();
  const [email, setEmail] = useState('');
  const [token, setToken] = useState(searchParams.get('token') || '');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const isReset = Boolean(searchParams.get('token'));

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError('');
    setMessage('');
    setBusy(true);
    try {
      if (!isReset) {
        const result = await api<{ message: string }>('/auth/password/forgot', {
          method: 'POST', body: JSON.stringify({ email })
        }, false);
        setMessage(result.message);
      } else {
        if (password !== confirmPassword) {
          setError('The passwords do not match.');
          return;
        }
        await api<void>('/auth/password/reset', {
          method: 'POST', body: JSON.stringify({ token, password })
        }, false);
        await logout().catch(() => undefined);
        setMessage('Your password has been updated. Sign in with your new password.');
        navigate('/reset-password', { replace: true });
      }
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : 'Unable to complete the request. Please retry.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-art">
        <div className="auth-art-inner">
          <Link className="back-link" to="/"><ArrowLeft size={15} /> Back to discovery</Link>
          <div className="auth-quote">
            <span className="eyebrow">CINEBOOK ACCOUNT SECURITY</span>
            <h1>Your account,<br />back in <em>your hands.</em></h1>
            <p>Reset access securely with a short-lived, one-time email link.</p>
          </div>
          <div className="auth-stamp"><Film size={17} /> Secure account recovery</div>
        </div>
      </section>
      <section className="auth-panel">
        <div className="auth-card">
          <span className="eyebrow">PASSWORD RECOVERY</span>
          <h2>{isReset ? 'Choose a new password.' : 'Forgot your password?'}</h2>
          <p className="muted">{isReset
            ? 'Use at least 12 characters. Your other active refresh sessions will be signed out.'
            : 'Enter your account email. When an eligible account exists, we will send a one-time reset link.'}</p>
          {!message && <form onSubmit={submit} className="auth-form">
            {isReset ? <>
              <label>Reset token<input value={token} onChange={event => setToken(event.target.value)} required maxLength={120} autoComplete="one-time-code" /></label>
              <label>New password<input type="password" value={password} onChange={event => setPassword(event.target.value)} required minLength={12} maxLength={72} autoComplete="new-password" placeholder="At least 12 characters" /></label>
              <label>Confirm new password<input type="password" value={confirmPassword} onChange={event => setConfirmPassword(event.target.value)} required minLength={12} maxLength={72} autoComplete="new-password" placeholder="Enter it again" /></label>
            </> : <label>Email address<input type="email" value={email} onChange={event => setEmail(event.target.value)} required maxLength={190} autoComplete="email" placeholder="you@example.com" /></label>}
            {error && <div className="alert alert-error" role="alert">{error}</div>}
            <button className="button button-gold button-wide" type="submit" disabled={busy || (isReset && !token.trim())}>
              {busy ? 'Please wait…' : isReset ? 'Update password' : 'Send reset link'} <ArrowRight size={16} />
            </button>
          </form>}
          {message && <div className="alert alert-success recovery-result" role="status"><CheckCircle2 size={17} /> {message}</div>}
          <p className="auth-toggle"><Link to="/login">Return to sign in</Link></p>
          <p className="security-note"><ShieldCheck size={14} /> Reset links expire after 30 minutes and can only be used once.</p>
        </div>
      </section>
    </main>
  );
}
