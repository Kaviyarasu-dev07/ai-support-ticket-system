import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import axiosClient, { getErrorMessage } from "../api/axiosClient";

const CATEGORIES = ["GENERAL", "BILLING", "TECHNICAL", "ACCOUNT", "OTHER"];

/**
 * Create ticket page.
 * Only title and description are required. If category or priority is left blank,
 * the backend asks Gemini AI to suggest them (falling back to GENERAL / MEDIUM).
 */
export default function CreateTicketPage() {
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [category, setCategory] = useState("");
  const [priority, setPriority] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setSubmitting(true);

    // Build payload cleanly: omit empty optional fields so backend doesn't try to parse "" as an enum
    const payload = {
      title: title.trim(),
      description: description.trim(),
    };
    if (category) payload.category = category;
    if (priority) payload.priority = priority;

    try {
      const { data } = await axiosClient.post("/api/tickets", payload);
      navigate(`/tickets/${data.id}`);
    } catch (err) {
      setError(getErrorMessage(err, "Could not create ticket."));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Create Ticket</h1>
        <Link to="/tickets" className="btn btn-secondary">
          Back to Tickets
        </Link>
      </div>

      <div className="card">
        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label htmlFor="title">Title *</label>
            <input
              id="title"
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Short summary of your issue"
              minLength={3}
              maxLength={150}
              required
            />
          </div>

          <div className="form-group">
            <label htmlFor="description">Description *</label>
            <textarea
              id="description"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Describe what happened..."
              minLength={5}
              maxLength={5000}
              required
            />
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="category">
                Category <span className="hint">(optional — AI suggests if empty)</span>
              </label>
              <select
                id="category"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
              >
                <option value="">Auto-detect with AI</option>
                {CATEGORIES.map((cat) => (
                  <option key={cat} value={cat}>
                    {cat}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="priority">
                Priority <span className="hint">(optional — AI suggests if empty)</span>
              </label>
              <select
                id="priority"
                value={priority}
                onChange={(e) => setPriority(e.target.value)}
              >
                <option value="">Auto-detect with AI</option>
                <option value="LOW">LOW</option>
                <option value="MEDIUM">MEDIUM</option>
                <option value="HIGH">HIGH</option>
              </select>
            </div>
          </div>

          <button type="submit" className="btn" disabled={submitting}>
            {submitting ? "Submitting..." : "Submit Ticket"}
          </button>
        </form>
      </div>
    </div>
  );
}
