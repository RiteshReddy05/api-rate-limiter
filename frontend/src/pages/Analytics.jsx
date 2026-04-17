import { useState, useEffect } from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, PieChart, Pie, Cell } from 'recharts';
import api from '../utils/api';

const COLORS = ['#10b981', '#3b82f6', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899'];

export default function Analytics() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get('/analytics/full').then(res => {
      setData(res.data.data);
      setLoading(false);
    }).catch(() => setLoading(false));
  }, []);

  if (loading) return <div className="flex items-center justify-center h-64">
    <div className="w-8 h-8 border-2 border-accent border-t-transparent rounded-full animate-spin" />
  </div>;

  const statusData = (data?.statusCodes || []).map(s => ({ name: `${s.statusCode}`, value: s.count }));
  const topIps = data?.topIps || [];
  const topConsumers = data?.topConsumers || [];

  return (
    <div>
      <div className="mb-6">
        <h2 className="text-xl font-bold text-white">Analytics</h2>
        <p className="text-dark-500 text-sm mt-0.5">Traffic analysis and usage patterns</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4 mb-4">
        <div className="card">
          <h3 className="text-sm font-semibold text-dark-300 mb-4">Top API Consumers (Today)</h3>
          {topConsumers.length > 0 ? (
            <ResponsiveContainer width="100%" height={280}>
              <BarChart data={topConsumers.slice(0, 8)} layout="vertical">
                <XAxis type="number" tick={{ fill: '#8e8ea0', fontSize: 11 }} />
                <YAxis type="category" dataKey="apiKeyValue" width={120}
                  tick={{ fill: '#8e8ea0', fontSize: 10 }}
                  tickFormatter={(v) => v ? v.slice(0, 16) + '...' : ''} />
                <Tooltip contentStyle={{ background: '#343541', border: '1px solid #565869', borderRadius: 8, fontSize: 12 }} />
                <Bar dataKey="requestCount" fill="#10b981" radius={[0, 4, 4, 0]} />
              </BarChart>
            </ResponsiveContainer>
          ) : <div className="h-[280px] flex items-center justify-center text-dark-600 text-sm">No data</div>}
        </div>

        <div className="card">
          <h3 className="text-sm font-semibold text-dark-300 mb-4">Status Code Distribution</h3>
          {statusData.length > 0 ? (
            <div className="flex items-center">
              <ResponsiveContainer width="55%" height={280}>
                <PieChart>
                  <Pie data={statusData} dataKey="value" nameKey="name" cx="50%" cy="50%"
                    innerRadius={60} outerRadius={95} paddingAngle={3}>
                    {statusData.map((_, i) => <Cell key={i} fill={COLORS[i % COLORS.length]} />)}
                  </Pie>
                  <Tooltip contentStyle={{ background: '#343541', border: '1px solid #565869', borderRadius: 8 }} />
                </PieChart>
              </ResponsiveContainer>
              <div className="space-y-3">
                {statusData.map((s, i) => (
                  <div key={s.name} className="flex items-center gap-2.5">
                    <div className="w-3 h-3 rounded-full shrink-0" style={{ backgroundColor: COLORS[i % COLORS.length] }} />
                    <span className="mono text-dark-400 text-sm">{s.name}</span>
                    <span className="text-white font-semibold text-sm">{s.value}</span>
                  </div>
                ))}
              </div>
            </div>
          ) : <div className="h-[280px] flex items-center justify-center text-dark-600 text-sm">No data</div>}
        </div>
      </div>

      <div className="card">
        <h3 className="text-sm font-semibold text-dark-300 mb-4">Top IP Addresses (Today)</h3>
        {topIps.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-dark-500 text-xs uppercase border-b border-dark-700">
                  <th className="text-left py-2 px-3">IP Address</th>
                  <th className="text-right py-2 px-3">Requests</th>
                  <th className="text-right py-2 px-3">Share</th>
                </tr>
              </thead>
              <tbody>
                {topIps.map((ip, i) => {
                  const total = topIps.reduce((sum, x) => sum + x.requestCount, 0);
                  const pct = ((ip.requestCount / total) * 100).toFixed(1);
                  return (
                    <tr key={i} className="border-b border-dark-800">
                      <td className="py-2.5 px-3 mono text-dark-300">{ip.ipAddress}</td>
                      <td className="py-2.5 px-3 text-right text-white font-medium">{ip.requestCount}</td>
                      <td className="py-2.5 px-3 text-right">
                        <div className="flex items-center justify-end gap-2">
                          <div className="w-16 h-1.5 bg-dark-800 rounded-full overflow-hidden">
                            <div className="h-full bg-accent rounded-full" style={{ width: `${pct}%` }} />
                          </div>
                          <span className="text-dark-500 text-xs w-10 text-right">{pct}%</span>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        ) : <div className="py-12 text-center text-dark-600 text-sm">No data</div>}
      </div>
    </div>
  );
}
