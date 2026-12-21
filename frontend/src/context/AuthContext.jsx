import { createContext, useContext, useState } from "react";
import axiosClient from "../api/axiosClient";

const AuthContext = createContext(null);

// Reads saved user object from localStorage safely
function loadSavedUser() {
  try {
    const raw = localStorage.getItem("user");
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

/**
 * Provides login state, user info, and auth actions (login, register, logout)
 * to every component in the React app.
 */
export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem("token"));
  const [user, setUser] = useState(loadSavedUser);

  const saveSession = (authData) => {
    const userInfo = {
      id: authData.userId,
      name: authData.name,
      email: authData.email,
      role: authData.role,
    };
    localStorage.setItem("token", authData.token);
    localStorage.setItem("user", JSON.stringify(userInfo));
    setToken(authData.token);
    setUser(userInfo);
  };

  const login = async (email, password) => {
    const { data } = await axiosClient.post("/api/auth/login", { email, password });
    saveSession(data);
    return data;
  };

  const register = async (name, email, password) => {
    const { data } = await axiosClient.post("/api/auth/register", { name, email, password });
    saveSession(data);
    return data;
  };

  const logout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    setToken(null);
    setUser(null);
  };

  const value = {
    token,
    user,
    isAuthenticated: Boolean(token && user),
    login,
    register,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

// Custom hook so components can simply call: const { user, logout } = useAuth();
export function useAuth() {
  return useContext(AuthContext);
}
