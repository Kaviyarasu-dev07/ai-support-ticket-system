import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

/**
 * Top navigation bar. Shows Admin link only to ADMIN users.
 */
export default function Navbar() {
  const { isAuthenticated, user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <Link to={isAuthenticated ? "/tickets" : "/login"} className="brand">
          Support Tickets
        </Link>

        <nav className="nav-links">
          {isAuthenticated ? (
            <>
              <Link to="/tickets">Tickets</Link>
              <Link to="/tickets/new">New Ticket</Link>

              {/* Hide Admin dashboard link from USER and AGENT */}
              {user.role === "ADMIN" && <Link to="/admin">Admin Dashboard</Link>}

              <span className="nav-user">
                {user.name} ({user.role})
              </span>

              <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout}>
                Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login">Login</Link>
              <Link to="/register">Register</Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
