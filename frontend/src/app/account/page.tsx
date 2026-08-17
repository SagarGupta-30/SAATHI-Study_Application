'use client';

import React, { useEffect } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth/AuthContext';
import { BookOpen, User, Mail, Building, Globe, Shield, Calendar, LogOut, Loader2, CheckCircle2 } from 'lucide-react';

export default function AccountPage() {
  const { user, isLoading, logout } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (!isLoading && !user) {
      router.push('/login');
    }
  }, [user, isLoading, router]);

  if (isLoading || !user) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#0b0f17] text-gray-400 text-sm">
        <div className="flex items-center space-x-2">
          <Loader2 className="w-5 h-5 animate-spin text-indigo-500" />
          <span>Verifying authentication status...</span>
        </div>
      </div>
    );
  }

  const handleLogout = async () => {
    await logout();
    router.push('/login');
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#0b0f17] text-gray-100 selection:bg-indigo-600 selection:text-white">
      {/* Header */}
      <header className="border-b border-gray-800/80 bg-[#0f172a]/60 backdrop-blur-md sticky top-0 z-50">
        <div className="max-w-5xl mx-auto px-6 h-16 flex items-center justify-between">
          <Link href="/" className="flex items-center space-x-3">
            <div className="w-9 h-9 rounded-lg bg-gradient-to-tr from-indigo-600 to-sky-500 flex items-center justify-center shadow-lg shadow-indigo-500/20">
              <BookOpen className="w-5 h-5 text-white" />
            </div>
            <div>
              <span className="text-xl font-bold tracking-tight text-white">Saathi</span>
              <span className="ml-2 text-xs font-medium text-indigo-400 bg-indigo-950/60 border border-indigo-800/50 px-2 py-0.5 rounded-full">
                Account Verification
              </span>
            </div>
          </Link>

          <button
            onClick={handleLogout}
            className="inline-flex items-center space-x-2 bg-slate-800 hover:bg-slate-700 text-gray-200 text-xs font-semibold px-4 py-2 rounded-lg transition-colors cursor-pointer border border-slate-700"
          >
            <LogOut className="w-4 h-4 text-gray-400" />
            <span>Sign Out</span>
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-4xl w-full mx-auto px-6 py-12 space-y-8">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-slate-800 pb-6">
          <div className="flex items-center space-x-4">
            <div className="w-14 h-14 rounded-2xl bg-indigo-950/80 border border-indigo-800/80 flex items-center justify-center text-indigo-400 font-bold text-xl">
              {user.firstName[0]}{user.lastName[0]}
            </div>
            <div>
              <h1 className="text-2xl font-bold text-white tracking-tight">{user.firstName} {user.lastName}</h1>
              <p className="text-xs text-gray-400">@{user.displayName} • Authenticated Account</p>
            </div>
          </div>

          <div className="flex items-center space-x-2 bg-emerald-950/60 border border-emerald-800/60 px-3 py-1.5 rounded-full text-xs text-emerald-300 w-fit">
            <CheckCircle2 className="w-4 h-4 text-emerald-400" />
            <span>{user.status}</span>
          </div>
        </div>

        {/* Profile Attributes Grid */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
          <div className="bg-slate-900/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
            <div className="flex items-center space-x-2 text-xs font-medium text-gray-400">
              <Mail className="w-4 h-4 text-indigo-400" />
              <span>Email Address</span>
            </div>
            <p className="text-sm font-semibold text-white">{user.email}</p>
          </div>

          <div className="bg-slate-900/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
            <div className="flex items-center space-x-2 text-xs font-medium text-gray-400">
              <Building className="w-4 h-4 text-indigo-400" />
              <span>Institution</span>
            </div>
            <p className="text-sm font-semibold text-white">{user.institution || 'Not specified'}</p>
          </div>

          <div className="bg-slate-900/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
            <div className="flex items-center space-x-2 text-xs font-medium text-gray-400">
              <Globe className="w-4 h-4 text-indigo-400" />
              <span>Timezone</span>
            </div>
            <p className="text-sm font-semibold text-white">{user.timezone}</p>
          </div>

          <div className="bg-slate-900/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
            <div className="flex items-center space-x-2 text-xs font-medium text-gray-400">
              <Shield className="w-4 h-4 text-indigo-400" />
              <span>Assigned Role</span>
            </div>
            <p className="text-sm font-semibold text-white">{user.role}</p>
          </div>

          <div className="bg-slate-900/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
            <div className="flex items-center space-x-2 text-xs font-medium text-gray-400">
              <User className="w-4 h-4 text-indigo-400" />
              <span>User ID (UUID)</span>
            </div>
            <p className="text-xs font-mono text-indigo-300 break-all">{user.id}</p>
          </div>

          <div className="bg-slate-900/60 border border-slate-800/80 p-5 rounded-xl space-y-2">
            <div className="flex items-center space-x-2 text-xs font-medium text-gray-400">
              <Calendar className="w-4 h-4 text-indigo-400" />
              <span>Member Since</span>
            </div>
            <p className="text-sm font-semibold text-white">
              {new Date(user.createdAt).toLocaleDateString(undefined, {
                year: 'numeric',
                month: 'long',
                day: 'numeric',
              })}
            </p>
          </div>
        </div>

        {/* Informational Callout */}
        <div className="bg-indigo-950/40 border border-indigo-800/50 rounded-xl p-5 text-xs text-indigo-200 space-y-1">
          <p className="font-semibold text-indigo-300">Step 3 Authentication Verification Complete</p>
          <p className="text-gray-400">
            This account page confirms that Spring Security JWT authentication, HTTP-only refresh tokens, and frontend session state management are working seamlessly.
          </p>
        </div>
      </main>
    </div>
  );
}
