import { useState, useEffect } from 'react';
import { Search, ChevronLeft, ChevronRight } from 'lucide-react';
import api from '../utils/api';

export default function Logs() {
  const [logs, setLogs] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [apiKeyFilter, setApiKeyFilter] = useState('');
  const [ipFilter, setIpFilter] = useState('');
  const [loading, setLoading] = useState(true);

  const fetchLogs = async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams({ page, size: 15 });
      if (apiKeyFilter) params.append('apiKeyValue', apiKeyFilter);
      if (ipFilter) params.append('ipAddress', ipFilter);
      const res = await api.get(`/analytics/logs?${params}`);
      setLogs(res.data.data.content || []);
      setTotalPages(res.data.data.totalPages || 0);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { fetchLogs(); }, [page]);

  const statusColor = (code) => {
    if (code < 300) return 'text-emerald-400';
    if (code < 400) return 'text-blue-400';
    if (code < 500) return 'text-amber-400';
    return 'text-red-400';
  };

  return (
    <div>
      <div className="mb-6">
        <h2 className="text-xl font-bold text-white">Request Logs</h2>
        <p className="text-dark-500 text-sm mt-0.5">Search and inspect gateway traffic</p>
      </div>

      <div className="card mb-4">
        <div className="flex gap-3 items-end flex-wrap">
          <div>
            <label className="block text-xs text-dark-500 mb-1">API Key</label>
            <input value={apiKeyFilter} onChange={(e) => setApiKeyFilter(e.target.value)}
              className="input-field text-sm w-48" placeholder="rl_..." />
          </div>
          <div>
            <label className="block text-xs text-dark-500 mb-1">IP Address</label>
            <input value={ipFilter} onChange={(e) => setIpFilter(e.target.value)}
              className="input-field text-sm w-40" placeholder="127.0.0.1" />
          </div>
          <button onClick={() => { setPage(0); fetchLogs(); }} className="btn-primary flex items-center gap-1.5 text-sm">
            <Search size={14} /> Search
          </button>
        </div>
      </div>

      <div className="card overflow-x-auto">
        <table className="w-full text-sm">
          <thead>
            <tr className="text-dark-500 text-xs uppercase border-b border-dark-700">
              <th className="text-left py-2 px-3">Time</th>
              <th className="text-left py-2 px-3">Method</th>
              <th className="text-left py-2 px-3">Endpoint</th>
              <th className="text-left py-2 px-3">Status</th>
              <th className="text-left py-2 px-3">IP</th>
              <th className="text-left py-2 px-3">API Key</th>
              <th className="text-right py-2 px-3">Latency</th>
              <th className="text-left py-2 px-3">Blocked</th>
            </tr>
          </thead>
          <tbody>
            {logs.map((log) => (
              <tr key={log.id} className="border-b border-dark-800 hover:bg-dark-900/50">
                <td className="py-2 px-3 text-dark-400 mono text-xs whitespace-nowrap">
                  {log.timestamp ? new Date(log.timestamp).toLocaleTimeString() : '-'}
                </td>
                <td className="py-2 px-3">
                  <span className="badge-blue mono text-xs">{log.method}</span>
                </td>
                <td className="py-2 px-3 text-dark-300 mono text-xs max-w-[200px] truncate">{log.endpoint}</td>
                <td className={`py-2 px-3 font-semibold mono ${statusColor(log.statusCode)}`}>{log.statusCode}</td>
                <td className="py-2 px-3 text-dark-400 mono text-xs">{log.ipAddress}</td>
                <td className="py-2 px-3 text-dark-500 mono text-xs max-w-[100px] truncate">
                  {log.apiKeyValue ? log.apiKeyValue.slice(0, 12) + '...' : '-'}
                </td>
                <td className="py-2 px-3 text-right text-dark-300 mono text-xs">{log.responseTimeMs}ms</td>
                <td className="py-2 px-3 text-xs">
                  {log.blockedReason ? <span className="badge-red text-xs">{log.blockedReason}</span> : '-'}
                </td>
              </tr>
            ))}
            {logs.length === 0 && (
              <tr><td colSpan={8} className="py-12 text-center text-dark-600">No logs found</td></tr>
            )}
          </tbody>
        </table>

        {totalPages > 1 && (
          <div className="flex items-center justify-between mt-4 pt-3 border-t border-dark-800">
            <span className="text-dark-500 text-xs">Page {page + 1} of {totalPages}</span>
            <div className="flex gap-2">
              <button onClick={() => setPage(p => Math.max(0, p - 1))} disabled={page === 0}
                className="btn-outline p-1.5 disabled:opacity-30"><ChevronLeft size={16} /></button>
              <button onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))} disabled={page >= totalPages - 1}
                className="btn-outline p-1.5 disabled:opacity-30"><ChevronRight size={16} /></button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
