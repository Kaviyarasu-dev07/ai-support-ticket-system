import { Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

/**
 * Guards routes based on login status and (optionally) allowed roles.
 * Example: <ProtectedRoute allowedRoles={["ADMIN"]}>...</ProtectedRoute>
 */
export default function ProtectedRoute({ children, allowedRoles }) {
  const { isAuthenticated, user } = useAuth();

  // Not logged in -> send to Login page
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  // Logged in, but role is not allowed -> send back to ticket list
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to="/tickets" replace />;
  }

  return children;
}
