import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import axiosClient, { getErrorMessage } from "../api/axiosClient";

const PAGE_SIZE = 5;
const CATEGORIES = ["GENERAL", "BILLING", "TECHNICAL", "ACCOUNT", "OTHER"];

/**
 * Ticket list page with keyword search, status/priority/category filters,
 * simple client-side pagination, loading state, and empty state.
 */
export default function TicketListPage() {
  const [tickets, setTickets] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  // Filter inputs
  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState("");
  const [priority, setPriority] = useState("");
  const [category, setCategory] = useState("");

  // Pagination state
  const [currentPage, setCurrentPage] = useState(1);

  const fetchTickets = async (filters) => {
    setLoading(true);
    setError("");

    // Send only non-empty filters as query parameters to GET /api/tickets
    const params = {};
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim();
    if (filters.status) params.status = filters.status;
    if (filters.priority) params.priority = filters.priority;
    if (filters.category) params.category = filters.category;

    try {
      const { data } = await axiosClient.get("/api/tickets", { params });
      setTickets(data);
      setCurrentPage(1); // Reset to page 1 whenever filters change
    } catch (err) {
      setError(getErrorMessage(err, "Failed to load tickets."));
    } finally {
      setLoading(false);
    }
  };

  // Load tickets once when the page opens
  useEffect(() => {
    fetchTickets({ keyword: "", status: "", priority: "", category: "" });
  }, []);

  const handleApplyFilters = (e) => {
    e.preventDefault();
    fetchTickets({ keyword, status, priority, category });
  };

  const handleReset = () => {
    setKeyword("");
    setStatus("");
    setPriority("");
    setCategory("");
    fetchTickets({ keyword: "", status: "", priority: "", category: "" });
  };

  // Client-side pagination slice
  const totalPages = Math.max(1, Math.ceil(tickets.length / PAGE_SIZE));
  const startIndex = (currentPage - 1) * PAGE_SIZE;
  const visibleTickets = tickets.slice(startIndex, startIndex + PAGE_SIZE);

  return (
    <div>
      <div className="page-header">
        <h1>Tickets</h1>
        <Link to="/tickets/new" className="btn">
          + New Ticket
        </Link>
      </div>

      {/* Search & Filter form */}
      <form className="card" onSubmit={handleApplyFilters}>
        <div className="filters-grid">
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label htmlFor="keyword">Search</label>
            <input
              id="keyword"
              type="text"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Keyword in title or description..."
            />
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label htmlFor="status">Status</label>
            <select id="status" value={status} onChange={(e) => setStatus(e.target.value)}>
              <option value="">All</option>
              <option value="OPEN">OPEN</option>
              <option value="IN_PROGRESS">IN_PROGRESS</option>
              <option value="RESOLVED">RESOLVED</option>
              <option value="CLOSED">CLOSED</option>
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label htmlFor="priority">Priority</label>
            <select id="priority" value={priority} onChange={(e) => setPriority(e.target.value)}>
              <option value="">All</option>
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label htmlFor="category">Category</label>
            <select id="category" value={category} onChange={(e) => setCategory(e.target.value)}>
              <option value="">All</option>
              {CATEGORIES.map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>
          </div>

          <div style={{ display: "flex", gap: "0.4rem" }}>
            <button type="submit" className="btn">
              Filter
            </button>
            <button type="button" className="btn btn-secondary" onClick={handleReset}>
              Clear
            </button>
          </div>
        </div>
      </form>

      {error && <div className="alert alert-error">{error}</div>}

      {/* Loading, empty, or ticket list */}
      {loading ? (
        <div className="card empty-state">Loading tickets...</div>
      ) : visibleTickets.length === 0 ? (
        <div className="card empty-state">
          No tickets found. Try changing your filters or create a new ticket.
        </div>
      ) : (
        <>
          {visibleTickets.map((ticket) => (
            <Link key={ticket.id} to={`/tickets/${ticket.id}`} className="ticket-item">
              <div className="ticket-title">{ticket.title}</div>
              <div className="ticket-desc">
                {ticket.description.length > 140
                  ? ticket.description.slice(0, 140) + "..."
                  : ticket.description}
              </div>
              <div className="ticket-meta">
                <span className={`badge badge-${ticket.status}`}>{ticket.status}</span>
                <span className={`badge badge-${ticket.priority}`}>{ticket.priority}</span>
                <span className="badge">{ticket.category}</span>
                <span>#{ticket.id}</span>
                <span>By {ticket.createdByName}</span>
                {ticket.assignedToName && <span>Assigned to {ticket.assignedToName}</span>}
              </div>
            </Link>
          ))}

          {/* Pagination controls */}
          {totalPages > 1 && (
            <div className="pagination">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={currentPage === 1}
                onClick={() => setCurrentPage((p) => p - 1)}
              >
                Previous
              </button>
              <span className="hint">
                Page {currentPage} of {totalPages} ({tickets.length} tickets)
              </span>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={currentPage === totalPages}
                onClick={() => setCurrentPage((p) => p + 1)}
              >
                Next
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
