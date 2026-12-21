import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import axiosClient, { getErrorMessage } from "../api/axiosClient";
import { useAuth } from "../context/AuthContext";

/**
 * Ticket detail page: shows ticket info, comment thread, and add-comment form.
 * AGENT and ADMIN users can also update ticket status and assign it.
 */
export default function TicketDetailPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const isStaff = user.role === "AGENT" || user.role === "ADMIN";
  const isAdmin = user.role === "ADMIN";

  const [ticket, setTicket] = useState(null);
  const [comments, setComments] = useState([]);
  const [agents, setAgents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [actionMessage, setActionMessage] = useState("");

  // Form states
  const [commentText, setCommentText] = useState("");
  const [newStatus, setNewStatus] = useState("OPEN");
  const [assigneeId, setAssigneeId] = useState("");
  const [saving, setSaving] = useState(false);

  const loadTicketData = async () => {
    setLoading(true);
    setError("");
    try {
      const [ticketRes, commentsRes] = await Promise.all([
        axiosClient.get(`/api/tickets/${id}`),
        axiosClient.get(`/api/tickets/${id}/comments`),
      ]);
      setTicket(ticketRes.data);
      setNewStatus(ticketRes.data.status);
      setAssigneeId(ticketRes.data.assignedToId ? String(ticketRes.data.assignedToId) : "");
      setComments(commentsRes.data);
    } catch (err) {
      setError(getErrorMessage(err, "Failed to load ticket."));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTicketData();
  }, [id]);

  // Only ADMIN can call /api/admin/users to populate the agent dropdown
  useEffect(() => {
    if (!isAdmin) return;
    axiosClient
      .get("/api/admin/users")
      .then(({ data }) => {
        setAgents(data.filter((u) => u.role === "AGENT" || u.role === "ADMIN"));
      })
      .catch(() => {
        setAgents([]);
      });
  }, [isAdmin]);

  const handleAddComment = async (e) => {
    e.preventDefault();
    if (!commentText.trim()) return;
    setError("");
    setActionMessage("");
    setSaving(true);

    try {
      const { data } = await axiosClient.post(`/api/tickets/${id}/comments`, {
        message: commentText.trim(),
      });
      setComments((prev) => [...prev, data]);
      setCommentText("");
    } catch (err) {
      setError(getErrorMessage(err, "Could not add comment."));
    } finally {
      setSaving(false);
    }
  };

  const handleStatusUpdate = async () => {
    setError("");
    setActionMessage("");
    setSaving(true);

    try {
      const { data } = await axiosClient.patch(`/api/tickets/${id}/status`, {
        status: newStatus,
      });
      setTicket(data);
      setActionMessage("Ticket status updated.");
    } catch (err) {
      setError(getErrorMessage(err, "Could not update status."));
    } finally {
      setSaving(false);
    }
  };

  const handleAssign = async () => {
    if (!assigneeId) return;
    setError("");
    setActionMessage("");
    setSaving(true);

    try {
      const { data } = await axiosClient.patch(`/api/tickets/${id}/assign`, {
        agentId: Number(assigneeId),
      });
      setTicket(data);
      setActionMessage("Ticket assigned successfully.");
    } catch (err) {
      setError(getErrorMessage(err, "Could not assign ticket."));
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <div className="card empty-state">Loading ticket details...</div>;
  }

  if (!ticket) {
    return (
      <div className="card empty-state">
        <div className="alert alert-error">{error || "Ticket not found."}</div>
        <Link to="/tickets" className="btn btn-secondary">
          Back to Tickets
        </Link>
      </div>
    );
  }

  return (
    <div>
      <div className="page-header">
        <h1>
          #{ticket.id} — {ticket.title}
        </h1>
        <Link to="/tickets" className="btn btn-secondary">
          Back to Tickets
        </Link>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {actionMessage && <div className="alert alert-success">{actionMessage}</div>}

      {/* Ticket details card */}
      <div className="card">
        <div className="ticket-meta" style={{ marginBottom: "0.75rem" }}>
          <span className={`badge badge-${ticket.status}`}>{ticket.status}</span>
          <span className={`badge badge-${ticket.priority}`}>{ticket.priority}</span>
          <span className="badge">{ticket.category}</span>
        </div>

        <p style={{ whiteSpace: "pre-wrap" }}>{ticket.description}</p>

        <div className="info-grid">
          <div>
            <div className="info-label">Created By</div>
            <div>{ticket.createdByName}</div>
          </div>
          <div>
            <div className="info-label">Assigned To</div>
            <div>{ticket.assignedToName || "Unassigned"}</div>
          </div>
          <div>
            <div className="info-label">Created At</div>
            <div>{new Date(ticket.createdAt).toLocaleString()}</div>
          </div>
          <div>
            <div className="info-label">Updated At</div>
            <div>{new Date(ticket.updatedAt).toLocaleString()}</div>
          </div>
        </div>
      </div>

      {/* Staff controls: visible to AGENT and ADMIN only */}
      {isStaff && (
        <div className="card">
          <h2 style={{ fontSize: "1.05rem", marginBottom: "0.75rem" }}>Manage Ticket</h2>

          <div className="form-row">
            <div className="inline-controls">
              <div className="form-group">
                <label htmlFor="statusSelect">Status</label>
                <select
                  id="statusSelect"
                  value={newStatus}
                  onChange={(e) => setNewStatus(e.target.value)}
                >
                  <option value="OPEN">OPEN</option>
                  <option value="IN_PROGRESS">IN_PROGRESS</option>
                  <option value="RESOLVED">RESOLVED</option>
                  <option value="CLOSED">CLOSED</option>
                </select>
              </div>
              <button
                type="button"
                className="btn"
                disabled={saving}
                onClick={handleStatusUpdate}
              >
                Update Status
              </button>
            </div>

            <div className="inline-controls">
              <div className="form-group">
                <label htmlFor="assigneeInput">Assign To</label>
                {isAdmin && agents.length > 0 ? (
                  <select
                    id="assigneeInput"
                    value={assigneeId}
                    onChange={(e) => setAssigneeId(e.target.value)}
                  >
                    <option value="">Select agent...</option>
                    {agents.map((agent) => (
                      <option key={agent.id} value={agent.id}>
                        {agent.name} ({agent.role})
                      </option>
                    ))}
                  </select>
                ) : (
                  <input
                    id="assigneeInput"
                    type="number"
                    min="1"
                    value={assigneeId}
                    onChange={(e) => setAssigneeId(e.target.value)}
                    placeholder="Enter Agent/Admin user ID"
                  />
                )}
              </div>
              <button
                type="button"
                className="btn"
                disabled={saving || !assigneeId}
                onClick={handleAssign}
              >
                Assign
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Comments thread */}
      <div className="card">
        <h2 style={{ fontSize: "1.05rem", marginBottom: "0.75rem" }}>
          Comments ({comments.length})
        </h2>

        {comments.length === 0 ? (
          <p className="hint" style={{ marginBottom: "1rem" }}>
            No comments yet. Start the conversation below.
          </p>
        ) : (
          <div style={{ marginBottom: "1rem" }}>
            {comments.map((comment) => (
              <div key={comment.id} className="comment-item">
                <div className="comment-header">
                  <strong>{comment.userName}</strong>
                  <span className="badge">{comment.userRole}</span>
                  <span className="hint">
                    {new Date(comment.createdAt).toLocaleString()}
                  </span>
                </div>
                <p style={{ whiteSpace: "pre-wrap" }}>{comment.message}</p>
              </div>
            ))}
          </div>
        )}

        <form onSubmit={handleAddComment}>
          <div className="form-group">
            <label htmlFor="commentText">Add a Comment</label>
            <textarea
              id="commentText"
              value={commentText}
              onChange={(e) => setCommentText(e.target.value)}
              placeholder="Write a reply..."
              maxLength={2000}
              required
            />
          </div>
          <button type="submit" className="btn" disabled={saving}>
            {saving ? "Posting..." : "Post Comment"}
          </button>
        </form>
      </div>
    </div>
  );
}
