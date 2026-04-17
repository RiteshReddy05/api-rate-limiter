import { useState, useEffect } from 'react';
import { Plus, RotateCcw, Ban, Trash2, Copy, Check, X } from 'lucide-react';
import api from '../utils/api';

function CreateKeyModal({ plans, onClose, onCreated }) {
  const [name, setName] = useState('');
  const [planId, setPlanId] = useState('');
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async () => {
    setLoading(true);
    try {
      await api.post('/keys', { name, planId: Number(planId), ownerEmail: email || null });
      onCreated();
      onClose();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create key');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/60 flex items-center justify-center z-50 p-4">
      <div className="card w-full max-w-md">
        <div className="flex justify-between items-center mb-4">
          <h3 className="text-lg font-bold text-white">Create API Key</h3>
          <button onClick={onClose} className="text-dark-500 hover:text-white"><X size={20} /></button>
        </div>
        <div className="space-y-3">
          <div>
            <label className="block text-sm text-dark-400 mb-1">Name</label>
            <input value={name} onChange={(e) => setName(e.target.value)} className="input-field w-full" placeholder="my-app" />
          </div>
          <div>
            <label className="block text-sm text-dark-400 mb-1">Plan</label>
            <select value={planId} onChange={(e) => setPlanId(e.target.value)} className="input-field w-full">
              <option value="">Select plan</option>
              {plans.map(p => <option key={p.id} value={p.id}>{p.name} ({p.requestsPerHour}/hr)</option>)}
            </select>
          </div>
          <div>
            <label className="block text-sm text-dark-400 mb-1">Owner Email (optional)</label>
            <input value={email} onChange={(e) => setEmail(e.target.value)} className="input-field w-full" placeholder="you@example.com" />
          </div>
          <button onClick={handleSubmit} disabled={!name || !planId || loading} className="btn-primary w-full mt-2">
            {loading ? 'Creating...' : 'Create Key'}
          </button>
        </div>
      </div>
    </div>
  );
}

export default function ApiKeys() {
  const [keys, setKeys] = useState([]);
  const [plans, setPlans] = useState([]);
  const [showCreate, setShowCreate] = useState(false);
  const [copied, setCopied] = useState(null);
  const [loading, setLoading] = useState(true);

  const fetchData = async () => {
    try {
      const [keysRes, plansRes] = await Promise.all([api.get('/keys'), api.get('/ratelimit/plans')]);
      setKeys(keysRes.data.data);
      setPlans(plansRes.data.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { fetchData(); }, []);

  const copyKey = (keyValue) => {
    navigator.clipboard.writeText(keyValue);
    setCopied(keyValue);
    setTimeout(() => setCopied(null), 2000);
  };

  const revokeKey = async (id) => {
    if (!confirm('Revoke this API key?')) return;
    await api.post(`/keys/${id}/revoke`);
    fetchData();
  };

  const regenerateKey = async (id) => {
    if (!confirm('Regenerate this API key? The old key will stop working.')) return;
    await api.post(`/keys/${id}/regenerate`);
    fetchData();
  };

  const deleteKey = async (id) => {
    if (!confirm('Permanently delete this API key?')) return;
    await api.delete(`/keys/${id}`);
    fetchData();
  };

  const statusBadge = (status) => {
    if (status === 'ACTIVE') return <span className="badge-green">Active</span>;
    if (status === 'REVOKED') return <span className="badge-red">Revoked</span>;
    return <span className="badge-yellow">{status}</span>;
  };

  if (loading) return <div className="flex items-center justify-center h-64">
    <div className="w-8 h-8 border-2 border-accent border-t-transparent rounded-full animate-spin" />
  </div>;

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <div>
          <h2 className="text-xl font-bold text-white">API Keys</h2>
          <p className="text-dark-500 text-sm mt-0.5">Manage API keys and access control</p>
        </div>
        <button onClick={() => setShowCreate(true)} className="btn-primary flex items-center gap-2">
          <Plus size={16} /> Create Key
        </button>
      </div>

      {showCreate && <CreateKeyModal plans={plans} onClose={() => setShowCreate(false)} onCreated={fetchData} />}

      <div className="space-y-3">
        {keys.map((k) => (
          <div key={k.id} className="card-hover">
            <div className="flex items-start justify-between gap-4">
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-2 mb-1">
                  <h3 className="text-white font-semibold">{k.name}</h3>
                  {statusBadge(k.status)}
                  <span className="badge-blue">{k.planName}</span>
                </div>
                <div className="flex items-center gap-2 mt-2">
                  <code className="text-xs text-dark-400 bg-dark-800 px-2 py-1 rounded font-mono">
                    {k.keyValue.slice(0, 20)}...{k.keyValue.slice(-8)}
                  </code>
                  <button onClick={() => copyKey(k.keyValue)}
                    className="text-dark-500 hover:text-accent transition-colors">
                    {copied === k.keyValue ? <Check size={14} className="text-accent" /> : <Copy size={14} />}
                  </button>
                </div>
                <div className="flex gap-4 mt-2 text-xs text-dark-500">
                  <span>{k.requestsPerHour} req/hr</span>
                  <span>{k.usageToday} used today</span>
                  {k.ownerEmail && <span>{k.ownerEmail}</span>}
                </div>
              </div>
              <div className="flex gap-1.5 shrink-0">
                {k.status === 'ACTIVE' && (
                  <>
                    <button onClick={() => regenerateKey(k.id)} className="btn-outline p-2" title="Regenerate">
                      <RotateCcw size={14} />
                    </button>
                    <button onClick={() => revokeKey(k.id)} className="btn-outline p-2 hover:border-red-500 hover:text-red-400" title="Revoke">
                      <Ban size={14} />
                    </button>
                  </>
                )}
                <button onClick={() => deleteKey(k.id)} className="btn-outline p-2 hover:border-red-500 hover:text-red-400" title="Delete">
                  <Trash2 size={14} />
                </button>
              </div>
            </div>
          </div>
        ))}
        {keys.length === 0 && (
          <div className="card text-center py-12 text-dark-500">No API keys yet. Create one to get started.</div>
        )}
      </div>
    </div>
  );
}
