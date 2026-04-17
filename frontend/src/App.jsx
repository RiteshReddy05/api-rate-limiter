import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { useState, useEffect } from 'react';
import Layout from './components/Layout';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import ApiKeys from './pages/ApiKeys';
import Analytics from './pages/Analytics';
import Logs from './pages/Logs';
import IpRules from './pages/IpRules';
import Alerts from './pages/Alerts';
import RateLimitTest from './pages/RateLimitTest';

function ProtectedRoute({ children }) {
  const token = localStorage.getItem('token');
  return token ? children : <Navigate to="/login" />;
}

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/" element={<ProtectedRoute><Layout /></ProtectedRoute>}>
          <Route index element={<Dashboard />} />
          <Route path="keys" element={<ApiKeys />} />
          <Route path="analytics" element={<Analytics />} />
          <Route path="logs" element={<Logs />} />
          <Route path="ip-rules" element={<IpRules />} />
          <Route path="alerts" element={<Alerts />} />
          <Route path="test" element={<RateLimitTest />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
