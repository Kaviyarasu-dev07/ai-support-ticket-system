import { useEffect, useState } from "react";
import axiosClient, { getErrorMessage } from "../api/axiosClient";

/**
 * Admin-only dashboard showing ticket counts by status and priority,
 * plus overall user and team counts.
 */
export default function AdminDashboardPage() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    axiosClient
      .get("/api/admin/stats")
      .then(({ data }) => setStats(data))
      .catch((err) => setError(getErrorMessage(err, "Failed to load dashboard stats.")))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="card empty-state">Loading dashboard stats...</div>;
  }

  if (error) {
    return <div className="alert alert-error">{error}</div>;
  }

  return (
    <div>
      <div className="page-header">
        <h1>Admin Dashboard</h1>
      </div>

      <h2 className="section-title">Overview</h2>
      <div className="stats-grid">
        <StatCard label="Total Tickets" value={stats.totalTickets} />
        <StatCard label="Unassigned" value={stats.unassignedTickets} />
        <StatCard label="Total Users" value={stats.totalUsers} />
        <StatCard label="Agents" value={stats.totalAgents} />
        <StatCard label="Admins" value={stats.totalAdmins} />
      </div>

      <h2 className="section-title">Tickets by Status</h2>
      <div className="stats-grid">
        <StatCard label="OPEN" value={stats.openTickets} />
        <StatCard label="IN_PROGRESS" value={stats.inProgressTickets} />
        <StatCard label="RESOLVED" value={stats.resolvedTickets} />
        <StatCard label="CLOSED" value={stats.closedTickets} />
      </div>

      <h2 className="section-title">Tickets by Priority</h2>
      <div className="stats-grid">
        <StatCard label="LOW" value={stats.lowPriorityTickets} />
        <StatCard label="MEDIUM" value={stats.mediumPriorityTickets} />
        <StatCard label="HIGH" value={stats.highPriorityTickets} />
      </div>
    </div>
  );
}

function StatCard({ label, value }) {
  return (
    <div className="stat-card">
      <div className="stat-value">{value}</div>
      <div className="stat-label">{label}</div>
    </div>
  );
}
