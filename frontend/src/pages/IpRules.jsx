import { useState, useEffect } from 'react';
import { Plus, Trash2, ShieldCheck, ShieldX, X } from 'lucide-react';
import api from '../utils/api';

function AddRuleModal({ onClose, onCreated }) {
  const [ip, setIp] = useState('');
  const [type, setType] = useState('BLACKLIST');
  const [reason, setReason] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async () => {
    setLoading(true);
    try {
      await api.post('/ip-rules', { ipAddress: ip, ruleType: type, reason });
      onCreated();
      onClose();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/60 flex items-center justify-center z-50 p-4">
      <div className="card w-full max-w-md">
        <div className="flex justify-between items-center mb-4">
          <h3 className="text-lg font-bold text-white">Add IP Rule</h3>
          <button onClick={onClose} className="text-dark-500 hover:text-white"><X size={20} /></button>
        </div>
        <div className="space-y-3">
          <div>
            <label className="block text-sm text-dark-400 mb-1">IP Address</label>
            <input value={ip} onChange={(e) => setIp(e.target.value)} className="input-field w-full" placeholder="192.168.1.100" />
          </div>
          <div>
            <label className="block text-sm text-dark-400 mb-1">Rule Type</label>
            <select value={type} onChange={(e) => setType(e.target.value)} className="input-field w-full">
              <option value="BLACKLIST">Blacklist (Block)</option>
              <option value="WHITELIST">Whitelist (Allow)</option>
            </select>
          </div>
          <div>
            <label className="block text-sm text-dark-400 mb-1">Reason</label>
            <input value={reason} onChange={(e) => setReason(e.target.value)} className="input-field w-full" placeholder="Suspicious activity" />
          </div>
          <button onClick={handleSubmit} disabled={!ip || loading} className="btn-primary w-full">
            {loading ? 'Adding...' : 'Add Rule'}
          </button>
        </div>
      </div>
    </div>
  );
}

export default function IpRules() {
  const [rules, setRules] = useState([]);
  const [showAdd, setShowAdd] = useState(false);
  const [loading, setLoading] = useState(true);

  const fetchRules = async () => {
    try {
      const res = await api.get('/ip-rules');
      setRules(res.data.data);
    } catch (err) { console.error(err); }
    finally { setLoading(false); }
  };

  useEffect(() => { fetchRules(); }, []);

  const deleteRule = async (id) => {
    if (!confirm('Remove this IP rule?')) return;
    await api.delete(`/ip-rules/${id}`);
    fetchRules();
  };

  if (loading) return <div className="flex items-center justify-center h-64">
    <div className="w-8 h-8 border-2 border-accent border-t-transparent rounded-full animate-spin" />
  </div>;

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <div>
          <h2 className="text-xl font-bold text-white">IP Rules</h2>
          <p className="text-dark-500 text-sm mt-0.5">Whitelist and blacklist management</p>
        </div>
        <button onClick={() => setShowAdd(true)} className="btn-primary flex items-center gap-2">
          <Plus size={16} /> Add Rule
        </button>
      </div>

      {showAdd && <AddRuleModal onClose={() => setShowAdd(false)} onCreated={fetchRules} />}

      <div className="space-y-3">
        {rules.map((r) => (
          <div key={r.id} className="card-hover flex items-center justify-between">
            <div className="flex items-center gap-3">
              {r.ruleType === 'WHITELIST' ?
                <div className="w-9 h-9 bg-emerald-900/40 rounded-lg flex items-center justify-center">
                  <ShieldCheck size={18} className="text-emerald-400" />
                </div> :
                <div className="w-9 h-9 bg-red-900/40 rounded-lg flex items-center justify-center">
                  <ShieldX size={18} className="text-red-400" />
                </div>
              }
              <div>
                <div className="flex items-center gap-2">
                  <span className="mono text-white font-medium">{r.ipAddress}</span>
                  {r.ruleType === 'WHITELIST' ? <span className="badge-green">Whitelist</span> : <span className="badge-red">Blacklist</span>}
                  {r.autoBlocked && <span className="badge-yellow">Auto</span>}
                </div>
                <p className="text-dark-500 text-xs mt-0.5">{r.reason || 'No reason specified'}</p>
              </div>
            </div>
            <button onClick={() => deleteRule(r.id)} className="btn-outline p-2 hover:border-red-500 hover:text-red-400">
              <Trash2 size={14} />
            </button>
          </div>
        ))}
        {rules.length === 0 && <div className="card text-center py-12 text-dark-500">No IP rules configured</div>}
      </div>
    </div>
  );
}
