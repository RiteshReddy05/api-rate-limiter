import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Zap, Loader2 } from 'lucide-react';
import api from '../utils/api';

export default function Login() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const doLogin = async (user, pass) => {
    setLoading(true);
    setError('');
    try {
      const res = await api.post('/auth/login', { username: user, password: pass });
      localStorage.setItem('token', res.data.data.token);
      localStorage.setItem('username', res.data.data.username);
      localStorage.setItem('role', res.data.data.role);
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  const handleLogin = (e) => {
    e.preventDefault();
    doLogin(username, password);
  };

  const handleGuest = () => doLogin('guest', 'guest1234');

  return (
    <div className="min-h-screen bg-dark-950 flex items-center justify-center p-4">
      <div className="w-full max-w-sm">
        <div className="text-center mb-8">
          <div className="w-14 h-14 bg-accent/20 rounded-2xl flex items-center justify-center mx-auto mb-4">
            <Zap size={28} className="text-accent" />
          </div>
          <h1 className="text-2xl font-bold text-white">API Rate Limiter</h1>
          <p className="text-dark-500 text-sm mt-1">Sign in to your dashboard</p>
        </div>

        <form onSubmit={handleLogin} className="card space-y-4">
          {error && (
            <div className="bg-red-900/30 border border-red-800 text-red-400 text-sm px-4 py-3 rounded-lg">
              {error}
            </div>
          )}

          <div>
            <label className="block text-sm font-medium text-dark-400 mb-1.5">Username</label>
            <input type="text" value={username} onChange={(e) => setUsername(e.target.value)}
              className="input-field w-full" placeholder="admin" required />
          </div>

          <div>
            <label className="block text-sm font-medium text-dark-400 mb-1.5">Password</label>
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
              className="input-field w-full" placeholder="••••••••" required />
          </div>

          <button type="submit" disabled={loading}
            className="btn-primary w-full flex items-center justify-center gap-2 py-2.5">
            {loading ? <Loader2 size={18} className="animate-spin" /> : null}
            {loading ? 'Signing in...' : 'Sign In'}
          </button>

          <div className="flex items-center gap-3">
            <div className="flex-1 h-px bg-dark-800" />
            <span className="text-xs text-dark-600">or</span>
            <div className="flex-1 h-px bg-dark-800" />
          </div>

          <button type="button" onClick={handleGuest} disabled={loading}
            className="w-full py-2.5 text-sm text-dark-400 border border-dark-700 rounded-lg hover:text-white hover:border-dark-600 transition-colors disabled:opacity-50">
            Explore as Guest →
          </button>

          <p className="text-center text-xs text-dark-600">
            Guest access is read-only
          </p>
        </form>
      </div>
    </div>
  );
}