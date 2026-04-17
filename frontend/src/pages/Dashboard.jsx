import { useState, useEffect } from 'react';
import { Activity, Key, AlertTriangle, Clock, ShieldX, Bell, TrendingUp, Zap } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, PieChart, Pie, Cell } from 'recharts';
import api from '../utils/api';

const COLORS = ['#10b981', '#3b82f6', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899'];

function StatCard({ icon: Icon, label, value, sub, color }) {
  return (
    <div className="card-hover">
      <div className="flex items-start justify-between">
        <div>
          <p className="text-dark-500 text-xs font-medium uppercase tracking-wider">{label}</p>
          <p className="text-2xl font-bold text-white mt-1">{value}</p>
          {sub && <p className="text-dark-500 text-xs mt-1">{sub}</p>}
        </div>
        <div className={`w-10 h-10 rounded-lg flex items-center justify-center ${color}`}>
          <Icon size={20} />
        </div>
      </div>
    </div>
  );
}

export default function Dashboard() {
  const [stats, setStats] = useState(null);
  const [topConsumers, setTopConsumers] = useState([]);
  const [statusCodes, setStatusCodes] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchData = async () => {
    try {
      const [dashRes, fullRes] = await Promise.all([
        api.get('/analytics/dashboard'),
        api.get('/analytics/full'),
      ]);
      setStats(dashRes.data.data);
      setTopConsumers(fullRes.data.data.topConsumers || []);
      setStatusCodes(fullRes.data.data.statusCodes || []);
    } catch (err) {
      console.error('Dashboard fetch error', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
    const interval = setInterval(fetchData, 5000);
    return () => clearInterval(interval);
  }, []);

  if (loading) {
    return <div className="flex items-center justify-center h-64">
      <div className="w-8 h-8 border-2 border-accent border-t-transparent rounded-full animate-spin" />
    </div>;
  }

  const statusData = statusCodes.map(s => ({
    name: `${s.statusCode}`,
    value: s.count
  }));

  return (
    <div>
      <div className="mb-6">
        <h2 className="text-xl font-bold text-white">Dashboard</h2>
        <p className="text-dark-500 text-sm mt-0.5">Real-time gateway monitoring</p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
        <StatCard icon={Activity} label="Requests Today" value={stats?.totalRequestsToday || 0}
          sub={`${stats?.totalRequestsHour || 0} in last hour`} color="bg-accent/20 text-accent" />
        <StatCard icon={Key} label="Active API Keys" value={stats?.activeApiKeys || 0}
          color="bg-blue-500/20 text-blue-400" />
        <StatCard icon={AlertTriangle} label="Error Rate" value={`${stats?.errorRate || 0}%`}
          sub={`${stats?.blockedRequests || 0} blocked`}
          color={stats?.errorRate > 10 ? 'bg-red-500/20 text-red-400' : 'bg-amber-500/20 text-amber-400'} />
        <StatCard icon={Clock} label="Avg Response" value={`${stats?.avgResponseTimeMs || 0}ms`}
          sub={`${stats?.unresolvedAlerts || 0} unresolved alerts`} color="bg-purple-500/20 text-purple-400" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="card">
          <h3 className="text-sm font-semibold text-dark-300 mb-4">Top API Key Consumers</h3>
          {topConsumers.length > 0 ? (
            <ResponsiveContainer width="100%" height={250}>
              <BarChart data={topConsumers.slice(0, 5)}>
                <XAxis dataKey="apiKeyValue" tick={{ fill: '#8e8ea0', fontSize: 10 }}
                  tickFormatter={(v) => v ? v.slice(0, 12) + '...' : ''} />
                <YAxis tick={{ fill: '#8e8ea0', fontSize: 11 }} />
                <Tooltip contentStyle={{ background: '#343541', border: '1px solid #565869', borderRadius: 8, fontSize: 12 }}
                  labelStyle={{ color: '#ececf1' }} itemStyle={{ color: '#10b981' }} />
                <Bar dataKey="requestCount" fill="#10b981" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          ) : (
            <div className="flex items-center justify-center h-[250px] text-dark-600 text-sm">No data yet — send requests through the gateway</div>
          )}
        </div>

        <div className="card">
          <h3 className="text-sm font-semibold text-dark-300 mb-4">Status Code Distribution</h3>
          {statusData.length > 0 ? (
            <div className="flex items-center gap-6">
              <ResponsiveContainer width="50%" height={250}>
                <PieChart>
                  <Pie data={statusData} dataKey="value" nameKey="name" cx="50%" cy="50%"
                    innerRadius={55} outerRadius={85} paddingAngle={3}>
                    {statusData.map((_, i) => <Cell key={i} fill={COLORS[i % COLORS.length]} />)}
                  </Pie>
                  <Tooltip contentStyle={{ background: '#343541', border: '1px solid #565869', borderRadius: 8, fontSize: 12 }} />
                </PieChart>
              </ResponsiveContainer>
              <div className="space-y-2">
                {statusData.map((s, i) => (
                  <div key={s.name} className="flex items-center gap-2 text-sm">
                    <div className="w-3 h-3 rounded-full" style={{ backgroundColor: COLORS[i % COLORS.length] }} />
                    <span className="text-dark-400 mono">{s.name}</span>
                    <span className="text-dark-300 font-medium">{s.value}</span>
                  </div>
                ))}
              </div>
            </div>
          ) : (
            <div className="flex items-center justify-center h-[250px] text-dark-600 text-sm">No data yet</div>
          )}
        </div>
      </div>
    </div>
  );
}
