'use client';

import React, { createContext, useContext, useState, useEffect } from 'react';
import { apiFetch, setAccessToken, UserDto, AuthResponse } from '../api/client';

interface AuthContextType {
  user: UserDto | null;
  accessToken: string | null;
  isLoading: boolean;
  login: (email: String, password: String) => Promise<void>;
  register: (data: Record<string, string>) => Promise<void>;
  logout: () => Promise<void>;
  refreshAuth: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserDto | null>(null);
  const [accessToken, setToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const updateToken = (token: string | null) => {
    setToken(token);
    setAccessToken(token);
  };

  const refreshAuth = async () => {
    try {
      const res = await apiFetch<AuthResponse>('/auth/refresh', { method: 'POST' });
      updateToken(res.data.accessToken);
      setUser(res.data.user);
    } catch {
      updateToken(null);
      setUser(null);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    refreshAuth();
  }, []);

  const login = async (email: String, password: String) => {
    const res = await apiFetch<AuthResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    updateToken(res.data.accessToken);
    setUser(res.data.user);
  };

  const register = async (data: Record<string, string>) => {
    await apiFetch<UserDto>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(data),
    });
    // Auto-login after registration
    await login(data.email, data.password);
  };

  const logout = async () => {
    try {
      await apiFetch<void>('/auth/logout', { method: 'POST' });
    } catch {
      // Ignore logout backend errors
    } finally {
      updateToken(null);
      setUser(null);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        accessToken,
        isLoading,
        login,
        register,
        logout,
        refreshAuth,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
