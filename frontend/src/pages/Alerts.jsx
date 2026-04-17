import { useState, useEffect } from 'react';
import { CheckCircle, AlertTriangle, AlertOctagon, Info } from 'lucide-react';
import api from '../utils/api';

export default function Alerts() {
  const [alerts, setAlerts] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchAlerts = async () => {
    try {
      const res = await api.get('/alerts?page=0&size=50');
      setAlerts(res.data.data.content || []);
    } catch (err) { console.error(err); }
    finally { setLoading(false); }
  };

  useEffect(() => { fetchAlerts(); }, []);

  const resolveAlert = async (id) => {
    await api.post(`/alerts/${id}/resolve`);
    fetchAlerts();
  };

  const severityIcon = (sev) => {
    if (sev === 'CRITICAL') return <AlertOctagon size={18} className="text-red-400" />;
    if (sev === 'WARNING') return <AlertTriangle size={18} className="text-amber-400" />;
    return <Info size={18} className="text-blue-400" />;
  };

  const severityBg = (sev) => {
    if (sev === 'CRITICAL') return 'border-l-red-500 bg-red-950/20';
    if (sev === 'WARNING') return 'border-l-amber-500 bg-amber-950/20';
    return 'border-l-blue-500 bg-blue-950/20';
  };

  if (loading) return <div className="flex items-center justify-center h-64">
    <div className="w-8 h-8 border-2 border-accent border-t-transparent rounded-full animate-spin" />
  </div>;

  return (
    <div>
      <div className="mb-6">
        <h2 className="text-xl font-bold text-white">Alerts</h2>
        <p className="text-dark-500 text-sm mt-0.5">System alerts and notifications</p>
      </div>

      <div className="space-y-3">
        {alerts.map((a) => (
          <div key={a.id} className={`card border-l-4 ${severityBg(a.severity)} ${a.resolved ? 'opacity-50' : ''}`}>
            <div className="flex items-start justify-between gap-4">
              <div className="flex gap-3">
                <div className="mt-0.5">{severityIcon(a.severity)}</div>
                <div>
                  <div className="flex items-center gap-2 mb-1">
                    <span className="text-white font-medium text-sm">{a.alertType.replace(/_/g, ' ')}</span>
                    {a.resolved ? <span className="badge-green">Resolved</span> : <span className="badge-red">Active</span>}
                  </div>
                  <p className="text-dark-400 text-sm">{a.message}</p>
                  <div className="flex gap-3 mt-2 text-xs text-dark-500">
                    {a.apiKeyValue && <span>Key: {a.apiKeyValue.slice(0, 12)}...</span>}
                    {a.ipAddress && <span>IP: {a.ipAddress}</span>}
                    <span>{new Date(a.createdAt).toLocaleString()}</span>
                  </div>
                </div>
              </div>
              {!a.resolved && (
                <button onClick={() => resolveAlert(a.id)} className="btn-outline flex items-center gap-1.5 text-xs shrink-0">
                  <CheckCircle size={14} /> Resolve
                </button>
              )}
            </div>
          </div>
        ))}
        {alerts.length === 0 && <div className="card text-center py-12 text-dark-500">No alerts. Everything looks good.</div>}
      </div>
    </div>
  );
}
