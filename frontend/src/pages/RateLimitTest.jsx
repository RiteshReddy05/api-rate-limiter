import { useState } from 'react';
import { Play, Zap, RotateCcw } from 'lucide-react';
import api from '../utils/api';

export default function RateLimitTest() {
  const [algorithm, setAlgorithm] = useState('SLIDING_WINDOW');
  const [maxRequests, setMaxRequests] = useState(5);
  const [windowSeconds, setWindowSeconds] = useState(60);
  const [results, setResults] = useState([]);
  const [running, setRunning] = useState(false);

  const runSingle = async () => {
    try {
      const res = await api.get(`/ratelimit/test?algorithm=${algorithm}&maxRequests=${maxRequests}&windowSeconds=${windowSeconds}`);
      const d = res.data.data;
      setResults(prev => [...prev, {
        id: Date.now(),
        allowed: d.allowed,
        remaining: d.remaining,
        limit: d.limit,
        retryAfter: d.retryAfterSeconds,
        time: new Date().toLocaleTimeString()
      }]);
    } catch (err) {
      console.error(err);
    }
  };

  const runBurst = async () => {
    setRunning(true);
    const count = maxRequests + 3;
    for (let i = 0; i < count; i++) {
      await runSingle();
      await new Promise(r => setTimeout(r, 100));
    }
    setRunning(false);
  };

  const clear = () => setResults([]);

  const allowed = results.filter(r => r.allowed).length;
  const blocked = results.filter(r => !r.allowed).length;

  return (
    <div>
      <div className="mb-6">
        <h2 className="text-xl font-bold text-white">Rate Limit Tester</h2>
        <p className="text-dark-500 text-sm mt-0.5">Test algorithms in real-time</p>
      </div>

      <div className="card mb-4">
        <div className="flex gap-4 items-end flex-wrap">
          <div>
            <label className="block text-xs text-dark-500 mb-1">Algorithm</label>
            <select value={algorithm} onChange={(e) => setAlgorithm(e.target.value)} className="input-field text-sm">
              <option value="SLIDING_WINDOW">Sliding Window</option>
              <option value="TOKEN_BUCKET">Token Bucket</option>
              <option value="FIXED_WINDOW">Fixed Window</option>
            </select>
          </div>
          <div>
            <label className="block text-xs text-dark-500 mb-1">Max Requests</label>
            <input type="number" value={maxRequests} onChange={(e) => setMaxRequests(Number(e.target.value))}
              className="input-field text-sm w-24" min={1} max={100} />
          </div>
          <div>
            <label className="block text-xs text-dark-500 mb-1">Window (sec)</label>
            <input type="number" value={windowSeconds} onChange={(e) => setWindowSeconds(Number(e.target.value))}
              className="input-field text-sm w-24" min={1} max={3600} />
          </div>
          <button onClick={runSingle} className="btn-outline flex items-center gap-1.5 text-sm">
            <Play size={14} /> Single
          </button>
          <button onClick={runBurst} disabled={running} className="btn-primary flex items-center gap-1.5 text-sm">
            <Zap size={14} /> {running ? 'Running...' : 'Burst Test'}
          </button>
          <button onClick={clear} className="btn-outline flex items-center gap-1.5 text-sm">
            <RotateCcw size={14} /> Clear
          </button>
        </div>
      </div>

      {results.length > 0 && (
        <div className="grid grid-cols-3 gap-4 mb-4">
          <div className="card text-center">
            <p className="text-dark-500 text-xs uppercase">Total</p>
            <p className="text-2xl font-bold text-white">{results.length}</p>
          </div>
          <div className="card text-center">
            <p className="text-dark-500 text-xs uppercase">Allowed</p>
            <p className="text-2xl font-bold text-emerald-400">{allowed}</p>
          </div>
          <div className="card text-center">
            <p className="text-dark-500 text-xs uppercase">Blocked</p>
            <p className="text-2xl font-bold text-red-400">{blocked}</p>
          </div>
        </div>
      )}

      <div className="card">
        <h3 className="text-sm font-semibold text-dark-300 mb-3">Results</h3>
        <div className="space-y-1.5 max-h-[400px] overflow-y-auto">
          {results.map((r, i) => (
            <div key={r.id} className={`flex items-center justify-between py-2 px-3 rounded-lg text-sm ${
              r.allowed ? 'bg-emerald-950/20 border border-emerald-900/30' : 'bg-red-950/20 border border-red-900/30'
            }`}>
              <div className="flex items-center gap-3">
                <span className="text-dark-500 mono text-xs w-6">#{i + 1}</span>
                <span className={`font-semibold ${r.allowed ? 'text-emerald-400' : 'text-red-400'}`}>
                  {r.allowed ? 'ALLOWED' : 'BLOCKED'}
                </span>
              </div>
              <div className="flex items-center gap-4 text-xs text-dark-400">
                <span>Remaining: <span className="text-white font-medium">{r.remaining}</span></span>
                {r.retryAfter > 0 && <span>Retry: <span className="text-amber-400">{r.retryAfter}s</span></span>}
                <span className="mono">{r.time}</span>
              </div>
            </div>
          ))}
          {results.length === 0 && (
            <div className="text-center py-8 text-dark-600">Click "Single" or "Burst Test" to start testing</div>
          )}
        </div>
      </div>
    </div>
  );
}
