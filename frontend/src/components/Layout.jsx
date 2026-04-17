import { Outlet, NavLink, useNavigate } from 'react-router-dom';
import { LayoutDashboard, Key, BarChart3, ScrollText, Shield, Bell, FlaskConical, LogOut, Zap } from 'lucide-react';

const navItems = [
  { to: '/', icon: LayoutDashboard, label: 'Dashboard' },
  { to: '/keys', icon: Key, label: 'API Keys' },
  { to: '/analytics', icon: BarChart3, label: 'Analytics' },
  { to: '/logs', icon: ScrollText, label: 'Request Logs' },
  { to: '/ip-rules', icon: Shield, label: 'IP Rules' },
  { to: '/alerts', icon: Bell, label: 'Alerts' },
  { to: '/test', icon: FlaskConical, label: 'Rate Limit Test' },
];

export default function Layout() {
  const navigate = useNavigate();

  const logout = () => {
    localStorage.removeItem('token');
    navigate('/login');
  };

  return (
    <div className="flex h-screen overflow-hidden">
      <aside className="w-64 bg-dark-950 border-r border-dark-800 flex flex-col shrink-0">
        <div className="p-5 border-b border-dark-800">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 bg-accent/20 rounded-lg flex items-center justify-center">
              <Zap size={20} className="text-accent" />
            </div>
            <div>
              <h1 className="text-base font-bold text-white tracking-tight">RateLimiter</h1>
              <p className="text-[11px] text-dark-500 font-medium">API Gateway</p>
            </div>
          </div>
        </div>

        <nav className="flex-1 p-3 space-y-0.5 overflow-y-auto">
          {navItems.map(({ to, icon: Icon, label }) => (
            <NavLink
              key={to}
              to={to}
              end={to === '/'}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-all duration-150 ${
                  isActive
                    ? 'bg-accent/15 text-accent border border-accent/20'
                    : 'text-dark-400 hover:text-dark-200 hover:bg-dark-900'
                }`
              }
            >
              <Icon size={18} />
              {label}
            </NavLink>
          ))}
        </nav>

        <div className="p-3 border-t border-dark-800">
          <button onClick={logout}
            className="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium text-dark-500 hover:text-red-400 hover:bg-dark-900 transition-all w-full">
            <LogOut size={18} />
            Logout
          </button>
        </div>
      </aside>

      <main className="flex-1 overflow-y-auto bg-dark-950 p-6">
        <Outlet />
      </main>
    </div>
  );
}
